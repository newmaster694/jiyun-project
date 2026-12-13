<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  OLED_PUSH_STATUS_OPTIONS,
  confirmWaybillOled,
  createWaybill,
  getWaybillPage,
  getWaybillPrintData,
  listWaybillVerifyRecords,
  oledPushStatusOption,
  printWaybill,
  pushWaybillToOled,
  verifyResultOption,
  type QueryWaybillDTO,
  type WaybillCreateDTO,
  type WaybillPrintVO,
  type WaybillVO,
  type WaybillVerifyVO,
} from '@/api/logistics'
import {
  getOrderBrief,
  getOrderDetails,
  getOrderPage,
  getParcelBrief,
  getParcelPage,
  type OrderBrief,
  type OrderDetailsVO,
  type ParcelBrief,
} from '@/api/order'
import { getDevicePage, type IotDevice } from '@/api/iot'
import { getWarehouseEnabledList, type Warehouse } from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<WaybillVO, QueryWaybillDTO>(getWaybillPage, {
  waybillNo: undefined,
  parcelId: undefined,
  orderId: undefined,
  oledPushStatus: undefined,
})

/**
 * 面单表只存 orderId / parcelId 主键，订单号、包裹编号要回订单库批量查。
 * 按当前页出现过的 id 各取一次并缓存，避免逐行请求；查不到的回退显示原主键。
 */
const orderCache = reactive<Record<string, OrderBrief>>({})
const parcelCache = reactive<Record<string, ParcelBrief>>({})

async function resolveOrders(ids: Array<string | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in orderCache))
  if (pending.length === 0) {
    return
  }
  const list = await getOrderBrief(pending).catch(() => [])
  list.forEach((order) => {
    orderCache[order.id] = order
  })
  // 查不到的（越权或已删除）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    orderCache[id] ??= { id, orderNo: '' }
  })
}

async function resolveParcels(ids: Array<string | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in parcelCache))
  if (pending.length === 0) {
    return
  }
  const list = await getParcelBrief(pending).catch(() => [])
  list.forEach((parcel) => {
    parcelCache[parcel.id] = parcel
  })
  pending.forEach((id) => {
    parcelCache[id] ??= { id, parcelNo: '' }
  })
}

watch(
  records,
  (rows) => {
    resolveOrders(rows.map((row) => row.orderId))
    resolveParcels(rows.map((row) => row.parcelId))
  },
  { immediate: true },
)

function orderNo(id?: string) {
  if (!id) {
    return '-'
  }
  return orderCache[id]?.orderNo || id
}

function parcelNo(id?: string) {
  if (!id) {
    return '-'
  }
  return parcelCache[id]?.parcelNo || id
}

/** 订单、包裹都可能上千，选择器走远程搜索而不是把名册全拉下来 */
const orderOptions = ref<OrderBrief[]>([])
const orderLoading = ref(false)

function searchOrders(keyword: string) {
  orderLoading.value = true
  getOrderPage({ number: 1, limit: 20, orderNo: keyword || undefined })
    .then((res) => {
      orderOptions.value = res.records.map((item) => ({ id: item.id, orderNo: item.orderNo }))
    })
    .catch(() => {
      orderOptions.value = []
    })
    .finally(() => {
      orderLoading.value = false
    })
}

/** 已选中但不在搜索结果里的订单要补进选项，否则选择器只显示主键 */
function orderOptionsFor(selectedId?: string) {
  const cached = selectedId ? orderCache[selectedId] : undefined
  if (!cached || !cached.orderNo || orderOptions.value.some((item) => item.id === cached.id)) {
    return orderOptions.value
  }
  return [cached, ...orderOptions.value]
}

const parcelOptions = ref<ParcelBrief[]>([])
const parcelLoading = ref(false)

function searchParcels(keyword: string) {
  parcelLoading.value = true
  getParcelPage({ number: 1, limit: 20, parcelNo: keyword || undefined })
    .then((res) => {
      parcelOptions.value = res.records.map((item) => ({ id: item.id, parcelNo: item.parcelNo }))
    })
    .catch(() => {
      parcelOptions.value = []
    })
    .finally(() => {
      parcelLoading.value = false
    })
}

function parcelOptionsFor(selectedId?: string) {
  const cached = selectedId ? parcelCache[selectedId] : undefined
  if (!cached || !cached.parcelNo || parcelOptions.value.some((item) => item.id === cached.id)) {
    return parcelOptions.value
  }
  return [cached, ...parcelOptions.value]
}

/** OLED 面单设备（类型 6）数量可控，取一次本地翻名，兼顾设备列展示与推送选择 */
const deviceList = ref<IotDevice[]>([])
const warehouseList = ref<Warehouse[]>([])

function deviceLabel(id?: string) {
  if (!id) {
    return '-'
  }
  const device = deviceList.value.find((item) => item.id === id)
  return device ? `${device.deviceName}（${device.deviceCode}）` : id
}

function warehouseName(id?: string) {
  if (!id) {
    return '-'
  }
  return warehouseList.value.find((item) => item.id === id)?.warehouseName ?? id
}

onMounted(async () => {
  warehouseList.value = await getWarehouseEnabledList().catch(() => [])
  const res = await getDevicePage({ deviceType: 6, number: 1, limit: 100 }).catch(() => undefined)
  deviceList.value = res?.records ?? []
})

const createVisible = ref(false)
const createSubmitting = ref(false)
const createFormRef = ref<FormInstance>()
const createForm = reactive<WaybillCreateDTO>({ parcelId: '', orderId: '' })
const createRules: FormRules<WaybillCreateDTO> = {
  parcelId: [{ required: true, message: '请选择包裹', trigger: 'change' }],
  orderId: [{ required: true, message: '请选择订单', trigger: 'change' }],
}

const printVisible = ref(false)
const printLoading = ref(false)
const printData = ref<WaybillPrintVO>()
const printOrder = ref<OrderDetailsVO>()

const oledVisible = ref(false)
const oledSubmitting = ref(false)
const oledFormRef = ref<FormInstance>()
const oledForm = reactive({ waybillId: '', waybillNo: '', oledDeviceId: '' })
const oledRules: FormRules<typeof oledForm> = {
  oledDeviceId: [{ required: true, message: '请选择OLED设备', trigger: 'change' }],
}

const verifyVisible = ref(false)
const verifyLoading = ref(false)
const verifyRecords = ref<WaybillVerifyVO[]>([])
const verifyWaybill = ref<WaybillVO>()

function openCreate() {
  Object.assign(createForm, { parcelId: '', orderId: '' })
  searchOrders('')
  searchParcels('')
  createVisible.value = true
  createFormRef.value?.clearValidate()
}

async function submitCreate() {
  const valid = await createFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  createSubmitting.value = true
  try {
    await createWaybill({ parcelId: createForm.parcelId, orderId: createForm.orderId })
    ElMessage.success('生成成功')
    createVisible.value = false
    load()
  } finally {
    createSubmitting.value = false
  }
}

async function openPrint(row: WaybillVO) {
  printVisible.value = true
  printLoading.value = true
  printData.value = undefined
  printOrder.value = undefined
  try {
    printData.value = await getWaybillPrintData(row.id)
    printOrder.value = await getOrderDetails(row.orderId).catch(() => undefined)
  } finally {
    printLoading.value = false
  }
}

async function handlePrint() {
  if (!printData.value) {
    return
  }
  await printWaybill(printData.value.id)
  ElMessage.success('已记录打印')
  printData.value = await getWaybillPrintData(printData.value.id)
  window.print()
  load()
}

function openOled(row: WaybillVO) {
  Object.assign(oledForm, {
    waybillId: row.id,
    waybillNo: row.waybillNo,
    oledDeviceId: row.oledDeviceId ?? '',
  })
  oledVisible.value = true
  oledFormRef.value?.clearValidate()
}

async function submitOled() {
  const valid = await oledFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  oledSubmitting.value = true
  try {
    await pushWaybillToOled({ waybillId: oledForm.waybillId, oledDeviceId: oledForm.oledDeviceId })
    ElMessage.success('推送成功')
    oledVisible.value = false
    load()
  } finally {
    oledSubmitting.value = false
  }
}

async function handleConfirmOled(row: WaybillVO) {
  await ElMessageBox.confirm(`确认面单【${row.waybillNo}】已在 OLED 设备正常显示吗？`, '提示', { type: 'warning' })
  await confirmWaybillOled(row.id)
  ElMessage.success('确认成功')
  load()
}

async function openVerify(row: WaybillVO) {
  verifyWaybill.value = row
  verifyVisible.value = true
  verifyLoading.value = true
  verifyRecords.value = []
  try {
    verifyRecords.value = await listWaybillVerifyRecords(row.id)
  } finally {
    verifyLoading.value = false
  }
}

function verifyUrl(row?: WaybillPrintVO): string {
  if (!row) {
    return ''
  }
  return `${window.location.origin}/logistics/waybill/verify?code=${row.qrContent ?? row.antiFakeCode ?? ''}`
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form :model="query" inline @submit.prevent>
        <el-form-item label="面单号">
          <el-input v-model="query.waybillNo" placeholder="请输入面单号" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item label="包裹">
          <el-select
            v-model="query.parcelId"
            placeholder="搜索包裹编号"
            filterable
            remote
            clearable
            :remote-method="searchParcels"
            :loading="parcelLoading"
            style="width: 180px"
          >
            <el-option
              v-for="item in parcelOptionsFor(query.parcelId)"
              :key="item.id"
              :label="item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="订单">
          <el-select
            v-model="query.orderId"
            placeholder="搜索订单号"
            filterable
            remote
            clearable
            :remote-method="searchOrders"
            :loading="orderLoading"
            style="width: 180px"
          >
            <el-option
              v-for="item in orderOptionsFor(query.orderId)"
              :key="item.id"
              :label="item.orderNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="下发状态">
          <el-select v-model="query.oledPushStatus" placeholder="全部" clearable style="width: 130px">
            <el-option
              v-for="item in OLED_PUSH_STATUS_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">电子面单列表</span>
        <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER]" type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>生成面单
        </el-button>
      </div>

      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="waybillNo" label="面单号" min-width="180" />
        <el-table-column label="订单" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ orderNo(row.orderId) }}</template>
        </el-table-column>
        <el-table-column label="包裹" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ parcelNo(row.parcelId) }}</template>
        </el-table-column>
        <el-table-column prop="antiFakeCode" label="防伪码" min-width="160" show-overflow-tooltip />
        <el-table-column label="OLED设备" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceLabel(row.oledDeviceId) }}</template>
        </el-table-column>
        <el-table-column label="下发状态" width="100">
          <template #default="{ row }">
            <el-tag :type="oledPushStatusOption(row.oledPushStatus).tag">
              {{ oledPushStatusOption(row.oledPushStatus).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="printCount" label="打印次数" width="90" />
        <el-table-column prop="expireTime" label="防伪码有效期" width="170" />
        <el-table-column prop="createTime" label="生成时间" width="170" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openPrint(row)">预览</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openOled(row)">OLED推送</el-button>
            <el-button v-if="row.oledPushStatus === 1" link type="primary" @click="handleConfirmOled(row)">
              推送确认
            </el-button>
            <el-button link type="primary" @click="openVerify(row)">验证记录</el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="createVisible" title="生成电子面单" width="480px">
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="100px">
        <el-form-item label="订单" prop="orderId">
          <el-select
            v-model="createForm.orderId"
            placeholder="搜索订单号"
            filterable
            remote
            clearable
            :remote-method="searchOrders"
            :loading="orderLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in orderOptionsFor(createForm.orderId)"
              :key="item.id"
              :label="item.orderNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="包裹" prop="parcelId">
          <el-select
            v-model="createForm.parcelId"
            placeholder="搜索包裹编号"
            filterable
            remote
            clearable
            :remote-method="searchParcels"
            :loading="parcelLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in parcelOptionsFor(createForm.parcelId)"
              :key="item.id"
              :label="item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER]" type="primary" :loading="createSubmitting" @click="submitCreate">生成</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="printVisible" title="面单预览" width="620px">
      <div v-loading="printLoading" class="waybill-sheet">
        <template v-if="printData">
          <div class="waybill-header">
            <div class="brand">极运智能物流 JIYUN EXPRESS</div>
            <div class="sheet-title">电子面单</div>
          </div>
          <div class="waybill-row">
            <span class="label">面单号</span>
            <span class="value strong">{{ printData.waybillNo }}</span>
          </div>
          <div class="waybill-row">
            <span class="label">发件方</span>
            <span class="value">极运智能物流 {{ printOrder?.warehouseId ? warehouseName(printOrder.warehouseId) : '分拨中心' }}</span>
          </div>
          <div class="waybill-row">
            <span class="label">收件人</span>
            <span class="value">
              {{ printOrder?.receiverName ?? '-' }}　{{ printOrder?.receiverPhone ?? '-' }}
            </span>
          </div>
          <div class="waybill-row">
            <span class="label">收件地址</span>
            <span class="value">{{ printOrder?.receiverAddress ?? '-' }}</span>
          </div>
          <div class="waybill-row">
            <span class="label">货品信息</span>
            <span class="value">
              {{ (printOrder?.parcels ?? []).map((item) => item.goodsName).filter(Boolean).join('、') || '-' }}
            </span>
          </div>
          <div class="waybill-code">
            <div class="code-label">防伪码（扫码/输入验证）</div>
            <div class="code-text">{{ printData.antiFakeCode ?? '-' }}</div>
            <div class="code-url">{{ verifyUrl(printData) }}</div>
            <div class="code-expire">有效期至：{{ printData.expireTime ?? '-' }}　已打印 {{ printData.printCount ?? 0 }} 次</div>
          </div>
        </template>
      </div>
      <template #footer>
        <el-button @click="printVisible = false">关闭</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :disabled="!printData" @click="handlePrint">打印</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="oledVisible" title="推送面单到 OLED 设备" width="480px">
      <el-form ref="oledFormRef" :model="oledForm" :rules="oledRules" label-width="110px">
        <el-form-item label="面单号">
          <span>{{ oledForm.waybillNo }}</span>
        </el-form-item>
        <el-form-item label="OLED设备" prop="oledDeviceId">
          <el-select v-model="oledForm.oledDeviceId" placeholder="请选择 IoT 平台的 OLED 面单设备" filterable style="width: 100%">
            <el-option
              v-for="item in deviceList"
              :key="item.id"
              :label="`${item.deviceName}（${item.deviceCode}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="oledVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="oledSubmitting" @click="submitOled">推送</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="verifyVisible" title="防伪验证记录" width="760px">
      <div style="margin-bottom: 8px">面单号：{{ verifyWaybill?.waybillNo ?? '-' }}</div>
      <el-table v-loading="verifyLoading" :data="verifyRecords" size="small" border>
        <el-table-column prop="createTime" label="验证时间" width="170" />
        <el-table-column prop="verifyIp" label="来源IP" width="140" />
        <el-table-column prop="verifySource" label="来源渠道" width="100" />
        <el-table-column label="验证结论" width="180">
          <template #default="{ row }">
            <el-tag :type="verifyResultOption(row.verifyResult).tag">
              {{ verifyResultOption(row.verifyResult).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="verifyCode" label="扫码内容" min-width="180" show-overflow-tooltip />
      </el-table>
      <el-empty v-if="!verifyLoading && verifyRecords.length === 0" description="暂无验证记录" />
    </el-dialog>
  </div>
</template>

<style scoped>
.waybill-sheet {
  border: 2px solid #303133;
  padding: 12px;
  font-family: 'Courier New', monospace;
}

.waybill-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 2px dashed #303133;
  padding-bottom: 8px;
  margin-bottom: 8px;
}

.waybill-header .brand {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 1px;
}

.waybill-header .sheet-title {
  font-size: 14px;
  color: #606266;
}

.waybill-row {
  display: flex;
  padding: 4px 0;
  font-size: 13px;
}

.waybill-row .label {
  width: 80px;
  color: #909399;
}

.waybill-row .value {
  flex: 1;
  color: #303133;
}

.waybill-row .value.strong {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 1px;
}

.waybill-code {
  margin-top: 10px;
  border-top: 2px dashed #303133;
  padding-top: 10px;
  text-align: center;
}

.waybill-code .code-label {
  font-size: 12px;
  color: #909399;
}

.waybill-code .code-text {
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 4px;
  margin: 6px 0;
}

.waybill-code .code-url {
  font-size: 12px;
  color: #606266;
  word-break: break-all;
}

.waybill-code .code-expire {
  font-size: 12px;
  color: #909399;
  margin-top: 6px;
}
</style>
