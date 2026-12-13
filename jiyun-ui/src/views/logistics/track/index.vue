<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import { TRACK_NODE_OPTIONS, dictLabel, getTrackByOrder, getTrackByParcel, getTrackPage, type QueryTrackDTO, type TrackVO } from '@/api/logistics'
import {
  getOrderBrief,
  getOrderPage,
  getParcelBrief,
  getParcelPage,
  type OrderBrief,
  type ParcelBrief,
} from '@/api/order'
import { getWarehouseEnabledList, type Warehouse } from '@/api/wms'

const { loading, records, total, query, load, search, reset } = usePage<TrackVO, QueryTrackDTO>(getTrackPage, {
  parcelId: undefined,
  orderId: undefined,
  node: undefined,
  beginTime: undefined,
  endTime: undefined,
})

/** 仓库列表不分页，取一次本地翻名，避免逐行请求 */
const warehouseList = ref<Warehouse[]>([])

onMounted(async () => {
  warehouseList.value = await getWarehouseEnabledList().catch(() => [])
})

function warehouseName(id?: string) {
  if (!id) {
    return '-'
  }
  return warehouseList.value.find((item) => item.id === id)?.warehouseName ?? id
}

/**
 * 轨迹表只存 parcelId / orderId 主键，包裹编号、订单号要回订单库批量查。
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

/** 订单、包裹都可能上千，查询框走远程搜索而不是把名册全拉下来 */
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

const dateRange = ref<[string, string] | null>(null)
watch(dateRange, (value) => {
  query.beginTime = value?.[0]
  query.endTime = value?.[1]
})

const queryType = ref<'order' | 'parcel'>('order')
const queryId = ref('')
const timelineLoading = ref(false)
const timelineList = ref<TrackVO[]>([])
const timelineLoaded = ref(false)

/** 时间线里的包裹标签同样按出现的 id 批量翻名 */
watch(
  timelineList,
  (rows) => resolveParcels(rows.map((row) => row.parcelId)),
)

function handleReset() {
  dateRange.value = null
  reset()
}

function handleQueryTypeChange() {
  queryId.value = ''
  timelineList.value = []
  timelineLoaded.value = false
}

async function loadTimeline() {
  const id = queryId.value.trim()
  if (!id) {
    timelineList.value = []
    timelineLoaded.value = false
    return
  }
  timelineLoading.value = true
  try {
    if (queryType.value === 'order') {
      await resolveOrders([id])
      timelineList.value = await getTrackByOrder(id)
    } else {
      await resolveParcels([id])
      timelineList.value = await getTrackByParcel(id)
    }
    timelineLoaded.value = true
  } finally {
    timelineLoading.value = false
  }
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent>
        <el-form-item label="查询方式">
          <el-select v-model="queryType" style="width: 140px" @change="handleQueryTypeChange">
            <el-option label="按订单" value="order" />
            <el-option label="按包裹" value="parcel" />
          </el-select>
        </el-form-item>
        <el-form-item :label="queryType === 'order' ? '订单' : '包裹'">
          <el-select
            v-if="queryType === 'order'"
            v-model="queryId"
            placeholder="搜索订单号"
            filterable
            remote
            clearable
            :remote-method="searchOrders"
            :loading="orderLoading"
            style="width: 220px"
          >
            <el-option
              v-for="item in orderOptionsFor(queryId)"
              :key="item.id"
              :label="item.orderNo"
              :value="item.id"
            />
          </el-select>
          <el-select
            v-else
            v-model="queryId"
            placeholder="搜索包裹编号"
            filterable
            remote
            clearable
            :remote-method="searchParcels"
            :loading="parcelLoading"
            style="width: 220px"
          >
            <el-option
              v-for="item in parcelOptionsFor(queryId)"
              :key="item.id"
              :label="item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadTimeline">查询轨迹</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="search-card" shadow="never">
      <div class="table-toolbar">
        <span class="title">
          {{ queryType === 'order' ? '订单' : '包裹' }}轨迹（{{ queryId ? (queryType === 'order' ? orderNo(queryId) : parcelNo(queryId)) : '未查询' }}）
        </span>
      </div>
      <div v-loading="timelineLoading">
        <el-empty v-if="!timelineLoaded" description="请选择订单或包裹后查询轨迹" />
        <el-empty v-else-if="timelineList.length === 0" description="暂无轨迹数据" />
        <el-timeline v-else>
          <el-timeline-item
            v-for="item in timelineList"
            :key="item.id"
            :timestamp="item.trackTime"
            placement="top"
            :type="item.node === 'SIGN' ? 'success' : 'primary'"
          >
            <div style="font-weight: 600">
              {{ dictLabel(TRACK_NODE_OPTIONS, item.node) }}
              <el-tag size="small" style="margin-left: 6px">包裹 {{ parcelNo(item.parcelId) }}</el-tag>
            </div>
            <div>{{ item.nodeDesc || '-' }}</div>
            <div style="color: #909399; font-size: 12px">
              操作人：{{ item.operatorName || '系统自动' }}　地点：{{ item.locationDesc || '-' }}　仓库：{{
                warehouseName(item.warehouseId)
              }}
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-form :model="query" inline style="margin-bottom: 4px" @submit.prevent>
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
        <el-form-item label="轨迹节点">
          <el-select v-model="query.node" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="item in TRACK_NODE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="发生时间">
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

      <div class="table-toolbar">
        <span class="title">全量轨迹记录</span>
      </div>

      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="id" label="轨迹ID" width="90" />
        <el-table-column label="包裹" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ parcelNo(row.parcelId) }}</template>
        </el-table-column>
        <el-table-column label="订单" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ orderNo(row.orderId) }}</template>
        </el-table-column>
        <el-table-column label="节点" width="110">
          <template #default="{ row }">{{ dictLabel(TRACK_NODE_OPTIONS, row.node) }}</template>
        </el-table-column>
        <el-table-column prop="nodeDesc" label="节点描述" min-width="180" show-overflow-tooltip />
        <el-table-column label="仓库" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="110">
          <template #default="{ row }">{{ row.operatorName || '系统自动' }}</template>
        </el-table-column>
        <el-table-column prop="locationDesc" label="地点" min-width="150" show-overflow-tooltip />
        <el-table-column prop="trackTime" label="发生时间" width="170" />
      </el-table>

      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>
  </div>
</template>
