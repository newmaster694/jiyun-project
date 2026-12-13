<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  getInboundDetails,
  getInboundPage,
  INBOUND_MATCH_STATUS,
  INBOUND_MATCH_STATUS_LABELS,
  INBOUND_MATCH_STATUS_TAG_TYPES,
  matchInbound,
  type InboundMatchStatus,
  type InboundRecordVO,
  type QueryInboundDTO,
} from '@/api/wms'
import { getDevice, getDevicePage, type IotDevice } from '@/api/iot'
import {
  getOrderBrief,
  getOrderPage,
  getParcelBrief,
  getParcelPage,
  type OrderBrief,
  type OrderVO,
  type ParcelBrief,
  type ParcelVO,
} from '@/api/order'
import { ROLE_CODES as R } from '@/utils/roles'
/** iot_device.device_type：2 = 称重RFID，入库质检读的就是这类设备 */
const WEIGH_DEVICE_TYPE = 2
/** 选择器只用到 id 与业务编号，补选项时无需构造完整 VO */
type ParcelOption = Pick<ParcelVO, 'id' | 'parcelNo'>
type OrderOption = Pick<OrderVO, 'id' | 'orderNo'>

const { loading, records, total, query, load, search, reset } = usePage<InboundRecordVO, QueryInboundDTO>(
  getInboundPage,
  {
    rfidTag: '',
    matchStatus: undefined,
    deviceId: undefined,
    parcelId: undefined,
    beginTime: undefined,
    endTime: undefined,
  },
)

/** 称重设备一次拉 100 条，页面只让选不让填主键 */
const weighDevices = ref<IotDevice[]>([])
/** 不在这 100 条里的设备 id 单独补查后缓存，null 表示设备已经不存在了 */
const deviceCache = reactive<Record<string, IotDevice | null>>({})

onMounted(async () => {
  weighDevices.value = await getDevicePage({ deviceType: WEIGH_DEVICE_TYPE, number: 1, limit: 100 }).then(
    (res) => res.records,
    () => [],
  )
})

function deviceLabel(id?: string | null) {
  if (!id) {
    return '-'
  }
  const device = weighDevices.value.find((item) => item.id === id) ?? deviceCache[id] ?? undefined
  return device ? `${device.deviceName}（${device.deviceCode}）` : id
}

/** 已选中但没加载到列表里的设备要补进选项，否则选择器只显示主键 */
function deviceOptionsFor(selectedId?: string) {
  const options = weighDevices.value.map((item) => ({
    id: item.id,
    label: `${item.deviceName}（${item.deviceCode}）`,
  }))
  if (selectedId && !options.some((item) => item.id === selectedId)) {
    options.unshift({ id: selectedId, label: deviceLabel(selectedId) })
  }
  return options
}

/** 按当前页出现过的 id 批量补查设备名并缓存，避免逐行请求 */
async function resolveDevices(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter(
    (id) => !(id in deviceCache) && !weighDevices.value.some((item) => item.id === id),
  )
  await Promise.all(
    pending.map((id) =>
      getDevice(id).then(
        (device) => {
          deviceCache[id] = device
        },
        () => {
          deviceCache[id] = null
        },
      ),
    ),
  )
}

/**
 * 入库记录只存 parcelId / orderId 主键，包裹编号与订单号要回订单库批量取。
 * 按当前页出现过的 id 解析一次并缓存，避免逐行请求。
 */
const parcelCache = reactive<Record<string, ParcelBrief>>({})
const orderCache = reactive<Record<string, OrderBrief>>({})

async function resolveParcels(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in parcelCache))
  if (pending.length === 0) {
    return
  }

  const list = await getParcelBrief(pending).catch(() => [])
  list.forEach((parcel) => {
    parcelCache[parcel.id] = parcel
  })
  // 查不到的（越权或已删）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    parcelCache[id] ??= { id, parcelNo: '' }
  })
}

async function resolveOrders(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in orderCache))
  if (pending.length === 0) {
    return
  }

  const list = await getOrderBrief(pending).catch(() => [])
  list.forEach((order) => {
    orderCache[order.id] = order
  })
  // 查不到的（越权或已删）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    orderCache[id] ??= { id, orderNo: '' }
  })
}

function parcelNo(id?: string | null) {
  if (!id) {
    return '-'
  }
  return parcelCache[id]?.parcelNo || id
}

function orderNo(id?: string | null) {
  if (!id) {
    return '-'
  }
  return orderCache[id]?.orderNo || id
}

/** 包裹与订单都可能上千，两个选择器都走编号远程搜索而不是把名册全拉下来 */
const parcelOptions = ref<ParcelOption[]>([])
const parcelLoading = ref(false)
const orderOptions = ref<OrderOption[]>([])
const orderLoading = ref(false)

function searchParcels(keyword: string) {
  parcelLoading.value = true
  getParcelPage({ number: 1, limit: 50, parcelNo: keyword || undefined })
    .then((page) => {
      parcelOptions.value = page.records
    })
    .catch(() => {
      parcelOptions.value = []
    })
    .finally(() => {
      parcelLoading.value = false
    })
}

function searchOrders(keyword: string) {
  orderLoading.value = true
  getOrderPage({ number: 1, limit: 50, orderNo: keyword || undefined })
    .then((page) => {
      orderOptions.value = page.records
    })
    .catch(() => {
      orderOptions.value = []
    })
    .finally(() => {
      orderLoading.value = false
    })
}

/** 已选中但不在搜索结果里的包裹要补进选项，否则选择器只显示主键 */
function parcelOptionsFor(selectedId?: string | null) {
  const cached = selectedId ? parcelCache[selectedId] : undefined
  if (!cached || !cached.parcelNo || parcelOptions.value.some((item) => item.id === cached.id)) {
    return parcelOptions.value
  }
  return [{ id: cached.id, parcelNo: cached.parcelNo }, ...parcelOptions.value]
}

/** 已选中但不在搜索结果里的订单要补进选项，否则选择器只显示主键 */
function orderOptionsFor(selectedId?: string | null) {
  const cached = selectedId ? orderCache[selectedId] : undefined
  if (!cached || !cached.orderNo || orderOptions.value.some((item) => item.id === cached.id)) {
    return orderOptions.value
  }
  return [{ id: cached.id, orderNo: cached.orderNo }, ...orderOptions.value]
}

/** 当前页出现过的设备、包裹、订单 id 批量补查并缓存，避免逐行请求 */
watch(
  records,
  (rows) => {
    resolveDevices(rows.map((row) => row.deviceId))
    resolveParcels(rows.map((row) => row.parcelId))
    resolveOrders(rows.map((row) => row.orderId))
  },
  { immediate: true },
)
watch(() => query.deviceId, (id) => resolveDevices([id]))

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<InboundRecordVO>()

async function openDetail(row: InboundRecordVO) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getInboundDetails(row.id)
  } finally {
    detailLoading.value = false
  }
}

const matchVisible = ref(false)
const matchSubmitting = ref(false)
const matchCurrent = ref<InboundRecordVO>()

const matchForm = reactive({
  parcelId: '',
  orderId: '',
  declaredWeight: undefined as number | undefined,
})

function openMatch(row: InboundRecordVO) {
  matchCurrent.value = row
  Object.assign(matchForm, { parcelId: '', orderId: '', declaredWeight: undefined })
  searchParcels('')
  searchOrders('')
  matchVisible.value = true
}

async function handleMatchSubmit() {
  if (!matchCurrent.value) {
    return
  }
  matchSubmitting.value = true
  try {
    await matchInbound(matchCurrent.value.id, {
      parcelId: matchForm.parcelId || undefined,
      orderId: matchForm.orderId || undefined,
      declaredWeight: matchForm.declaredWeight,
    })
    ElMessage.success('匹配成功')
    matchVisible.value = false
    load()
  } finally {
    matchSubmitting.value = false
  }
}

/** 详情与人工匹配表单里的 id 不在当前页时单独补查，保证选择器不显示裸主键 */
watch(
  detail,
  (value) => {
    resolveParcels([value?.parcelId])
    resolveOrders([value?.orderId])
  },
)
watch(
  [() => query.parcelId, () => matchForm.parcelId],
  ([queryId, formId]) => resolveParcels([queryId, formId]),
)
watch(() => matchForm.orderId, (id) => resolveOrders([id]))
</script>

<template>
  <div class="page-container">
    <el-card class="search-card">
      <el-form inline @submit.prevent>
        <el-form-item label="RFID标签">
          <el-input v-model="query.rfidTag" placeholder="请输入RFID标签" clearable @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="匹配状态">
          <el-select v-model="query.matchStatus" placeholder="全部" clearable style="width: 130px">
            <el-option
              v-for="(label, value) in INBOUND_MATCH_STATUS_LABELS"
              :key="value"
              :label="label"
              :value="Number(value)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="称重设备">
          <el-select v-model="query.deviceId" placeholder="全部" filterable clearable style="width: 220px">
            <el-option v-for="item in deviceOptionsFor(query.deviceId)" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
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
            style="width: 200px"
          >
            <el-option
              v-for="item in parcelOptionsFor(query.parcelId)"
              :key="item.id"
              :label="item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="query.beginTime"
            type="datetime"
            placeholder="开始时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 190px"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="query.endTime"
            type="datetime"
            placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 190px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search()">查询</el-button>
          <el-button icon="Refresh" @click="reset()">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <div class="table-toolbar">
        <span class="title">入库质检记录</span>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="id" label="记录ID" width="90" />
        <el-table-column prop="rfidTag" label="RFID标签" min-width="150" show-overflow-tooltip />
        <el-table-column label="称重设备" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceLabel(row.deviceId) }}</template>
        </el-table-column>
        <el-table-column prop="weight" label="实测重量(kg)" width="120" />
        <el-table-column label="重量偏差" width="100">
          <template #default="{ row }">
            <span v-if="row.weightDeviation != null">{{ row.weightDeviation }}%</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="包裹" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ parcelNo(row.parcelId) }}</template>
        </el-table-column>
        <el-table-column label="订单" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ orderNo(row.orderId) }}</template>
        </el-table-column>
        <el-table-column label="匹配状态" width="100">
          <template #default="{ row }">
            <el-tag :type="INBOUND_MATCH_STATUS_TAG_TYPES[row.matchStatus as InboundMatchStatus]">
              {{ INBOUND_MATCH_STATUS_LABELS[row.matchStatus as InboundMatchStatus] ?? row.matchStatusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="deviceTime" label="设备采集时间" width="170" />
        <el-table-column prop="createTime" label="入库时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button
              v-if="row.matchStatus === INBOUND_MATCH_STATUS.UNMATCHED"
              link
              type="primary"
              @click="openMatch(row)"
            >
              人工匹配
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="detailVisible" title="入库质检详情" width="640px" destroy-on-close>
      <el-descriptions v-loading="detailLoading" :column="2" border>
        <el-descriptions-item label="记录ID">{{ detail?.id }}</el-descriptions-item>
        <el-descriptions-item label="RFID标签">{{ detail?.rfidTag }}</el-descriptions-item>
        <el-descriptions-item label="称重设备">{{ deviceLabel(detail?.deviceId) }}</el-descriptions-item>
        <el-descriptions-item label="实测重量(kg)">{{ detail?.weight ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="重量偏差">
          {{ detail?.weightDeviation != null ? detail.weightDeviation + '%' : '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="匹配状态">
          <el-tag v-if="detail" :type="INBOUND_MATCH_STATUS_TAG_TYPES[detail.matchStatus as InboundMatchStatus]">
            {{ detail.matchStatusDesc ?? INBOUND_MATCH_STATUS_LABELS[detail.matchStatus as InboundMatchStatus] }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="包裹">{{ parcelNo(detail?.parcelId) }}</el-descriptions-item>
        <el-descriptions-item label="订单">{{ orderNo(detail?.orderId) }}</el-descriptions-item>
        <el-descriptions-item label="设备采集时间">{{ detail?.deviceTime ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="入库时间">{{ detail?.createTime ?? '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="matchVisible" title="人工匹配" width="480px" destroy-on-close>
      <el-descriptions v-if="matchCurrent" :column="1" border class="match-desc">
        <el-descriptions-item label="RFID标签">{{ matchCurrent.rfidTag }}</el-descriptions-item>
        <el-descriptions-item label="实测重量(kg)">{{ matchCurrent.weight ?? '-' }}</el-descriptions-item>
      </el-descriptions>
      <el-alert
        type="info"
        :closable="false"
        title="包裹留空并提交，表示确认无此标签"
        class="match-tip"
      />
      <el-form :model="matchForm" label-width="110px">
        <el-form-item label="包裹" prop="parcelId">
          <el-select
            v-model="matchForm.parcelId"
            placeholder="搜索包裹编号"
            filterable
            remote
            clearable
            :remote-method="searchParcels"
            :loading="parcelLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in parcelOptionsFor(matchForm.parcelId)"
              :key="item.id"
              :label="item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="订单" prop="orderId">
          <el-select
            v-model="matchForm.orderId"
            placeholder="选填，搜索订单号"
            filterable
            remote
            clearable
            :remote-method="searchOrders"
            :loading="orderLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in orderOptionsFor(matchForm.orderId)"
              :key="item.id"
              :label="item.orderNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="申报重量(kg)" prop="declaredWeight">
          <el-input-number
            v-model="matchForm.declaredWeight"
            :min="0"
            :precision="3"
            :controls="false"
            style="width: 100%"
            placeholder="选填，用于计算重量偏差"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="matchVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="matchSubmitting" @click="handleMatchSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.match-desc {
  margin-bottom: 12px;
}

.match-tip {
  margin-bottom: 12px;
}
</style>
