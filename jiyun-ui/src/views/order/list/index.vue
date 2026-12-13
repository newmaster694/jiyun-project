<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import {
  ElMessage,
  ElMessageBox,
  type FormInstance,
  type FormRules,
  type UploadFile,
  type UploadInstance,
} from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  ORDER_STATUS,
  ORDER_STATUS_OPTIONS,
  auditOrder,
  cancelOrder,
  createOrder,
  deleteOrders,
  downloadOrderTemplate,
  getOrderDetails,
  getOrderPage,
  importOrders,
  orderStatusOption,
  parcelStatusOption,
  updateOrder,
  type AuditOrderForm,
  type ImportResultVO,
  type OrderDTO,
  type OrderDetailsVO,
  type OrderVO,
  type ParcelVO,
  type QueryOrderDTO,
} from '@/api/order'
import { TRACK_NODE_OPTIONS, dictLabel, getTrackByParcel, type TrackVO } from '@/api/logistics'
import { getWarehouseEnabledList, type Warehouse } from '@/api/wms'
import { getUserBrief, getUserOptions, type UserOption } from '@/api/system'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<OrderVO, QueryOrderDTO>(getOrderPage, {
  orderNo: undefined,
  customerId: undefined,
  status: undefined,
  warehouseId: undefined,
  beginTime: undefined,
  endTime: undefined,
})

const dateRange = ref<[string, string] | null>(null)
watch(dateRange, (value) => {
  query.beginTime = value?.[0]
  query.endTime = value?.[1]
})

/**
 * 订单表只存 customerId 主键，姓名要回 jiyun-system 库查。
 * 按当前页出现过的 id 批量取一次并缓存，避免逐行请求。
 */
const userCache = reactive<Record<string, UserOption>>({})
const warehouseList = ref<Warehouse[]>([])

onMounted(async () => {
  warehouseList.value = await getWarehouseEnabledList().catch(() => [])
})

async function resolveUsers(ids: Array<string | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in userCache))
  if (pending.length === 0) {
    return
  }
  
  const list = await getUserBrief(pending).catch(() => [])
  list.forEach((user) => {
    userCache[user.id] = user
  })
  // 查不到的（账号已注销）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    userCache[id] ??= { id, username: '' }
  })
}

watch(
  records,
  (rows) => resolveUsers(rows.map((row) => row.customerId)),
  { immediate: true },
)

function userName(id?: string) {
  if (!id) {
    return '-'
  }
  const user = userCache[id]
  return (user && (user.realName || user.username)) || id
}

function warehouseName(id?: string) {
  if (!id) {
    return '-'
  }
  return warehouseList.value.find((item) => item.id === id)?.warehouseName ?? id
}

/** 客户可能上千，选择器走远程搜索而不是把名册全拉下来 */
const customerOptions = ref<UserOption[]>([])
const customerLoading = ref(false)

function searchCustomers(keyword: string) {
  customerLoading.value = true
  getUserOptions(R.CUSTOMER, keyword || undefined)
    .then((list) => {
      customerOptions.value = list
    })
    .catch(() => {
      customerOptions.value = []
    })
    .finally(() => {
      customerLoading.value = false
    })
}

/** 已选中但不在搜索结果里的客户要补进选项，否则选择器只显示主键 */
function customerOptionsFor(selectedId?: string) {
  const cached = selectedId ? userCache[selectedId] : undefined
  if (!cached || !cached.username || customerOptions.value.some((item) => item.id === cached.id)) {
    return customerOptions.value
  }
  return [cached, ...customerOptions.value]
}

const selection = ref<OrderVO[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<OrderDTO>({
  id: undefined,
  customerId: '',
  warehouseId: '',
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  receiverLng: undefined,
  receiverLat: undefined,
  declaredWeight: undefined,
  totalAmount: undefined,
  remark: '',
  items: [],
})

const rules: FormRules<OrderDTO> = {
  customerId: [{ required: true, message: '请选择客户', trigger: 'change' }],
  receiverName: [
    { required: true, message: '请输入收货人', trigger: 'blur' },
    { max: 50, message: '收货人最大支持50个字符', trigger: 'blur' },
  ],
  receiverPhone: [
    { required: true, message: '请输入收货电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '收货电话格式不正确', trigger: 'blur' },
  ],
  receiverAddress: [
    { required: true, message: '请输入收货地址', trigger: 'blur' },
    { max: 255, message: '收货地址最大支持255个字符', trigger: 'blur' },
  ],
}

const auditVisible = ref(false)
const auditSubmitting = ref(false)
const auditFormRef = ref<FormInstance>()
const auditForm = reactive<AuditOrderForm>({ orderId: '', pass: true, remark: '' })
const auditRules: FormRules<AuditOrderForm> = {
  remark: [{ max: 255, message: '备注最大支持255个字符', trigger: 'blur' }],
}

const uploadRef = ref<UploadInstance>()
const importVisible = ref(false)
const importing = ref(false)
const importFile = ref<File>()
const importResult = ref<ImportResultVO>()
const importResultVisible = ref(false)

const detailsVisible = ref(false)
const detailsLoading = ref(false)
const details = ref<OrderDetailsVO>()

const trackVisible = ref(false)
const trackLoading = ref(false)
const trackList = ref<TrackVO[]>([])
const trackParcel = ref<ParcelVO>()

function handleSelectionChange(rows: OrderVO[]) {
  selection.value = rows
}

function handleReset() {
  dateRange.value = null
  reset()
}

function openCreate() {
  dialogTitle.value = '创建订单'
  Object.assign(form, {
    id: undefined,
    customerId: '',
    warehouseId: '',
    receiverName: '',
    receiverPhone: '',
    receiverAddress: '',
    receiverLng: undefined,
    receiverLat: undefined,
    declaredWeight: undefined,
    totalAmount: undefined,
    remark: '',
    items: [],
  })
  searchCustomers('')
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: OrderVO) {
  dialogTitle.value = '编辑订单'
  Object.assign(form, {
    id: row.id,
    customerId: row.customerId,
    warehouseId: row.warehouseId ?? '',
    receiverName: row.receiverName,
    receiverPhone: row.receiverPhone,
    receiverAddress: row.receiverAddress,
    receiverLng: row.receiverLng,
    receiverLat: row.receiverLat,
    declaredWeight: row.declaredWeight,
    totalAmount: row.totalAmount,
    remark: row.remark ?? '',
    items: [],
  })
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function addItem() {
  form.items = [...(form.items ?? []), { goodsName: '', category: '', declaredWeight: undefined, rfidTag: '' }]
}

function removeItem(index: number) {
  const items = [...(form.items ?? [])]
  items.splice(index, 1)
  form.items = items
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload: OrderDTO = {
      ...form,
      warehouseId: form.warehouseId || undefined,
      remark: form.remark || undefined,
      items: (form.items ?? []).filter((item) => item.goodsName || item.declaredWeight !== undefined),
    }
    if (payload.id) {
      await updateOrder(payload)
      ElMessage.success('更新成功')
    } else {
      await createOrder(payload)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

function openAudit(row: OrderVO) {
  Object.assign(auditForm, { orderId: row.id, pass: true, remark: '' })
  auditVisible.value = true
  auditFormRef.value?.clearValidate()
}

async function submitAudit() {
  const valid = await auditFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  auditSubmitting.value = true
  try {
    await auditOrder({
      orderId: auditForm.orderId,
      pass: auditForm.pass === true,
      remark: auditForm.remark || undefined,
    })
    ElMessage.success('审核完成')
    auditVisible.value = false
    load()
  } finally {
    auditSubmitting.value = false
  }
}

async function handleCancel(row: OrderVO) {
  const { value } = await ElMessageBox.prompt(`确认取消订单【${row.orderNo}】吗？`, '取消订单', {
    inputPlaceholder: '请输入取消原因（可空）',
    inputType: 'textarea',
    type: 'warning',
  })
  await cancelOrder(row.id, value || undefined)
  ElMessage.success('取消成功')
  load()
}

async function removeOne(row: OrderVO) {
  await ElMessageBox.confirm(`确认删除订单【${row.orderNo}】吗？将级联删除包裹。`, '提示', { type: 'warning' })
  await deleteOrders([row.id])
  ElMessage.success('删除成功')
  load()
}

async function removeBatch() {
  if (selection.value.length === 0) {
    ElMessage.warning('请先选择要删除的订单')
    return
  }
  const invalid = selection.value.filter((item) => item.status !== ORDER_STATUS.CANCELED)
  if (invalid.length > 0) {
    ElMessage.warning('仅已取消的订单允许删除')
    return
  }
  await ElMessageBox.confirm(`确认删除选中的 ${selection.value.length} 条订单吗？`, '提示', { type: 'warning' })
  await deleteOrders(selection.value.map((item) => item.id))
  ElMessage.success('删除成功')
  load()
}

function handleFileChange(file: UploadFile) {
  importFile.value = file.raw
}

function handleFileRemove() {
  importFile.value = undefined
}

async function submitImport() {
  if (!importFile.value) {
    ElMessage.warning('请先选择要导入的 Excel 文件')
    return
  }
  importing.value = true
  try {
    importResult.value = await importOrders(importFile.value)
    ElMessage.success('导入完成')
    uploadRef.value?.clearFiles()
    importFile.value = undefined
    importVisible.value = false
    importResultVisible.value = true
    load()
  } finally {
    importing.value = false
  }
}

async function openDetails(row: OrderVO) {
  detailsVisible.value = true
  detailsLoading.value = true
  details.value = undefined
  try {
    details.value = await getOrderDetails(row.id)
  } finally {
    detailsLoading.value = false
  }
}

async function openTrack(parcel: ParcelVO) {
  trackParcel.value = parcel
  trackVisible.value = true
  trackLoading.value = true
  trackList.value = []
  try {
    trackList.value = await getTrackByParcel(parcel.id)
  } finally {
    trackLoading.value = false
  }
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form :model="query" inline @submit.prevent>
        <el-form-item label="订单号">
          <el-input v-model="query.orderNo" placeholder="请输入订单号" clearable style="width: 170px" />
        </el-form-item>
        <el-form-item label="客户">
          <el-select
            v-model="query.customerId"
            placeholder="搜索用户名或姓名"
            filterable
            remote
            clearable
            :remote-method="searchCustomers"
            :loading="customerLoading"
            style="width: 200px"
          >
            <el-option
              v-for="item in customerOptionsFor(query.customerId)"
              :key="item.id"
              :label="`${item.realName || item.username}（${item.username}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="发货仓库">
          <el-select v-model="query.warehouseId" placeholder="全部" filterable clearable style="width: 200px">
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="`${item.warehouseName}（${item.warehouseCode}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="订单状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="item in ORDER_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建时间">
          <el-date-picker
            v-model="dateRange"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 360px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">订单列表</span>
        <div>
          <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER]" type="primary" @click="openCreate">
            <el-icon><Plus /></el-icon>创建订单
          </el-button>
          <el-button @click="importVisible = true">
            <el-icon><Upload /></el-icon>Excel 导入
          </el-button>
          <el-button @click="downloadOrderTemplate()">
            <el-icon><Download /></el-icon>下载模板
          </el-button>
          <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER]" type="danger" plain @click="removeBatch">
            <el-icon><Delete /></el-icon>批量删除
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="45" />
        <el-table-column prop="orderNo" label="订单号" min-width="180" />
        <el-table-column label="客户" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ userName(row.customerId) }}</template>
        </el-table-column>
        <el-table-column prop="receiverName" label="收货人" width="100" />
        <el-table-column prop="receiverPhone" label="收货电话" width="130" />
        <el-table-column prop="receiverAddress" label="收货地址" min-width="200" show-overflow-tooltip />
        <el-table-column prop="declaredWeight" label="申报总重(kg)" width="120" />
        <el-table-column prop="totalAmount" label="订单金额" width="100" />
        <el-table-column prop="parcelCount" label="包裹数" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="orderStatusOption(row.status).tag">{{ orderStatusOption(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetails(row)">详情</el-button>
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER]" v-if="row.status === ORDER_STATUS.PENDING_AUDIT" link type="primary" @click="openEdit(row)">
              编辑
            </el-button>
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" v-if="row.status === ORDER_STATUS.PENDING_AUDIT" link type="primary" @click="openAudit(row)">
              审核
            </el-button>
            <el-button
              v-if="row.status === ORDER_STATUS.PENDING_AUDIT || row.status === ORDER_STATUS.AUDITED"
              link
              type="primary"
              @click="handleCancel(row)"
            >
              取消
            </el-button>
            <el-button v-if="row.status === ORDER_STATUS.CANCELED" link type="primary" @click="removeOne(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="900px" top="6vh">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="客户" prop="customerId">
              <el-select
                v-model="form.customerId"
                placeholder="搜索用户名或姓名"
                filterable
                remote
                :remote-method="searchCustomers"
                :loading="customerLoading"
                :disabled="!!form.id"
                style="width: 100%"
              >
                <el-option
                  v-for="item in customerOptionsFor(form.customerId)"
                  :key="item.id"
                  :label="`${item.realName || item.username}（${item.username}）`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发货仓库" prop="warehouseId">
              <el-select v-model="form.warehouseId" placeholder="暂不指派" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in warehouseList"
                  :key="item.id"
                  :label="`${item.warehouseName}（${item.warehouseCode}）`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="收货人" prop="receiverName">
              <el-input v-model="form.receiverName" placeholder="请输入收货人" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="收货电话" prop="receiverPhone">
              <el-input v-model="form.receiverPhone" placeholder="请输入收货电话" maxlength="11" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="收货地址" prop="receiverAddress">
              <el-input v-model="form.receiverAddress" placeholder="请输入收货地址" maxlength="255" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="收货地经度" prop="receiverLng">
              <el-input-number
                v-model="form.receiverLng"
                :min="-180"
                :max="180"
                :precision="6"
                :controls="false"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="收货地纬度" prop="receiverLat">
              <el-input-number
                v-model="form.receiverLat"
                :min="-90"
                :max="90"
                :precision="6"
                :controls="false"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="申报总重(kg)" prop="declaredWeight">
              <el-input-number
                v-model="form.declaredWeight"
                :min="0"
                :precision="2"
                :controls="false"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="订单金额" prop="totalAmount">
              <el-input-number
                v-model="form.totalAmount"
                :min="0"
                :precision="2"
                :controls="false"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="255" show-word-limit />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item v-if="!form.id" label="包裹明细">
          <div style="width: 100%">
            <el-button size="small" @click="addItem">
              <el-icon><Plus /></el-icon>添加明细
            </el-button>
            <el-table :data="form.items" size="small" border style="margin-top: 8px">
              <el-table-column label="货品名称" min-width="160">
                <template #default="{ row }">
                  <el-input v-model="row.goodsName" placeholder="货品名称" maxlength="100" />
                </template>
              </el-table-column>
              <el-table-column label="品类" width="140">
                <template #default="{ row }">
                  <el-input v-model="row.category" placeholder="品类" maxlength="50" />
                </template>
              </el-table-column>
              <el-table-column label="申报重量(kg)" width="160">
                <template #default="{ row }">
                  <el-input-number v-model="row.declaredWeight" :min="0" :precision="2" :controls="false" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column label="RFID标签" width="170">
                <template #default="{ row }">
                  <el-input v-model="row.rfidTag" placeholder="可后补绑定" maxlength="64" />
                </template>
              </el-table-column>
              <el-table-column label="操作" width="70">
                <template #default="{ $index }">
                  <el-button link type="primary" @click="removeItem($index)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER]" type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="auditVisible" title="订单审核" width="480px">
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="90px">
        <el-form-item label="审核结论" prop="pass">
          <el-radio-group v-model="auditForm.pass">
            <el-radio :value="true">通过</el-radio>
            <el-radio :value="false">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见" prop="remark">
          <el-input v-model="auditForm.remark" type="textarea" :rows="3" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" type="primary" :loading="auditSubmitting" @click="submitAudit">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importVisible" title="Excel 批量导入订单" width="520px">
      <el-upload
        ref="uploadRef"
        drag
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
      >
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">将文件拖到此处，或<em>点击选择</em></div>
        <template #tip>
          <div class="el-upload__tip">一行 = 一个订单 + 单包裹明细，请先下载模板按格式填写</div>
        </template>
      </el-upload>
      <template #footer>
        <el-button @click="downloadOrderTemplate()">下载模板</el-button>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" @click="submitImport">开始导入</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importResultVisible" title="导入结果" width="560px">
      <el-descriptions v-if="importResult" :column="3" border>
        <el-descriptions-item label="总行数">{{ importResult.total }}</el-descriptions-item>
        <el-descriptions-item label="成功">{{ importResult.successCount }}</el-descriptions-item>
        <el-descriptions-item label="失败">{{ importResult.failCount }}</el-descriptions-item>
      </el-descriptions>
      <div v-if="importResult && importResult.errors?.length" style="margin-top: 12px">
        <div style="font-weight: 600; margin-bottom: 6px">失败明细</div>
        <ul style="max-height: 240px; overflow: auto; padding-left: 20px">
          <li v-for="(item, index) in importResult.errors" :key="index">{{ item }}</li>
        </ul>
      </div>
      <template #footer>
        <el-button type="primary" @click="importResultVisible = false">知道了</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailsVisible" title="订单详情" size="720px">
      <div v-loading="detailsLoading">
        <el-descriptions v-if="details" :column="2" border>
          <el-descriptions-item label="订单号">{{ details.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="orderStatusOption(details.status).tag">
              {{ orderStatusOption(details.status).label }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="客户">{{ userName(details.customerId) }}</el-descriptions-item>
          <el-descriptions-item label="发货仓库">{{ warehouseName(details.warehouseId) }}</el-descriptions-item>
          <el-descriptions-item label="收货人">{{ details.receiverName }}</el-descriptions-item>
          <el-descriptions-item label="收货电话">{{ details.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="收货地址" :span="2">{{ details.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="收货地经纬度">
            {{ details.receiverLng ?? '-' }} , {{ details.receiverLat ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="申报总重(kg)">{{ details.declaredWeight ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="订单金额">{{ details.totalAmount ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="包裹数量">{{ details.parcelCount }}</el-descriptions-item>
          <el-descriptions-item label="审核时间">{{ details.auditTime ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="签收时间">{{ details.signTime ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ details.createTime }}</el-descriptions-item>
          <el-descriptions-item label="备注">{{ details.remark ?? '-' }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="details" style="margin-top: 16px; font-weight: 600">包裹明细</div>
        <el-table :data="details?.parcels ?? []" size="small" border style="margin-top: 8px">
          <el-table-column prop="parcelNo" label="包裹编号" min-width="160" />
          <el-table-column prop="rfidTag" label="RFID标签" width="130" />
          <el-table-column prop="goodsName" label="货品名称" min-width="120" />
          <el-table-column prop="category" label="品类" width="90" />
          <el-table-column prop="declaredWeight" label="申报(kg)" width="90" />
          <el-table-column prop="actualWeight" label="实测(kg)" width="90" />
          <el-table-column label="重量异常" width="90">
            <template #default="{ row }">
              <el-tag v-if="row.weightAbnormal" type="danger">异常</el-tag>
              <el-tag v-else type="success">正常</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="parcelStatusOption(row.status).tag">{{ parcelStatusOption(row.status).label }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openTrack(row)">查看轨迹</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>

    <el-dialog v-model="trackVisible" title="包裹物流轨迹" width="620px">
      <div v-loading="trackLoading">
        <div style="margin-bottom: 12px">
          包裹编号：{{ trackParcel?.parcelNo ?? '-' }}　货品：{{ trackParcel?.goodsName ?? '-' }}
        </div>
        <el-empty v-if="!trackLoading && trackList.length === 0" description="暂无轨迹数据" />
        <el-timeline v-else>
          <el-timeline-item
            v-for="item in trackList"
            :key="item.id"
            :timestamp="item.trackTime"
            placement="top"
            type="primary"
          >
            <div style="font-weight: 600">{{ dictLabel(TRACK_NODE_OPTIONS, item.node) }}</div>
            <div>{{ item.nodeDesc || '-' }}</div>
            <div style="color: #909399; font-size: 12px">
              操作人：{{ item.operatorName || '系统自动' }}　地点：{{ item.locationDesc || '-' }}
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-dialog>
  </div>
</template>
