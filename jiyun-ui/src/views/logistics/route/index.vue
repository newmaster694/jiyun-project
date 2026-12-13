<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  ROUTE_ALGORITHM_OPTIONS,
  ROUTE_PLAN_STATUS,
  ROUTE_PLAN_STATUS_OPTIONS,
  ROUTE_STOP_STATUS,
  TRIGGER_SOURCE_OPTIONS,
  abnormalStop,
  arriveStop,
  assignRoute,
  cancelRoutePlan,
  createRoutePlan,
  dictLabel,
  getRiderDetails,
  getRiderPage,
  getRoutePlanDetails,
  getRoutePlanPage,
  getVehiclePage,
  listRouteStops,
  reorderRouteStops,
  routePlanStatusOption,
  routeStopStatusOption,
  signStop,
  startRoutePlan,
  type QueryRoutePlanDTO,
  type RiderVO,
  type RoutePlanCreateDTO,
  type RoutePlanDetailsVO,
  type RoutePlanForm,
  type RoutePlanVO,
  type RouteStopItemDTO,
  type RouteStopVO,
  type VehicleVO,
} from '@/api/logistics'
import { getDevicePage, type IotDevice } from '@/api/iot'
import { getOrderPage, type OrderBrief } from '@/api/order'
import { getWarehouse, getWarehouseEnabledList, type Warehouse } from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
const CHINA_GEO_URL = 'https://geo.datav.aliyun.com/areas_v3/bound/100000_full.json'

const { loading, records, total, query, load, search, reset } = usePage<RoutePlanVO, QueryRoutePlanDTO>(
  getRoutePlanPage,
  {
    planNo: undefined,
    warehouseId: undefined,
    riderId: undefined,
    status: undefined,
    beginTime: undefined,
    endTime: undefined,
  },
)

const dateRange = ref<[string, string] | null>(null)
watch(dateRange, (value) => {
  query.beginTime = value?.[0]
  query.endTime = value?.[1]
})

const riderOptions = ref<RiderVO[]>([])
const vehicleOptions = ref<VehicleVO[]>([])

/** 仓库列表不分页，取一次本地翻名，避免逐行请求 */
const warehouseList = ref<Warehouse[]>([])
/** 停用仓库不在启用列表里，按 id 单查后缓存，翻名与坐标预填共用这一份 */
const extraWarehouses = reactive<Record<string, Warehouse>>({})

function findWarehouse(id?: string) {
  if (!id) {
    return undefined
  }
  return warehouseList.value.find((item) => item.id === id) ?? extraWarehouses[id]
}

/** 历史方案的出发仓库很可能后来被停用了，启用列表查不到就按 id 补查一次 */
async function resolveWarehouse(id?: string) {
  const hit = findWarehouse(id)
  if (hit || !id) {
    return hit
  }
  const data = await getWarehouse(id).catch(() => undefined)
  if (data) {
    extraWarehouses[id] = data
  }
  return data
}

function warehouseName(id?: string) {
  if (!id) {
    return '-'
  }
  return findWarehouse(id)?.warehouseName ?? id
}

/** 告警触发设备数量可控，取一次本地供选择器下拉，避免逐行请求 */
const deviceList = ref<IotDevice[]>([])

/**
 * 配送点手填订单主键易出错，改成远程搜索选择器。
 * 订单可能上千，按关键词分页搜，选中结果写入缓存，
 * 保证切换搜索词后已选订单仍能显示订单号而不是裸主键。
 */
const orderCache = reactive<Record<string, OrderBrief>>({})
const orderOptions = ref<OrderBrief[]>([])
const orderLoading = ref(false)

/**
 * wms_warehouse 本身就存经纬度，选完仓库直接带出来，不再让人照抄一遍。
 * 仓库没配坐标时清空两个输入框，交给必填校验提示，而不是留着上一个仓库的值。
 */
function applyWarehouseCoords(id?: string) {
  const warehouse = findWarehouse(id)
  createForm.warehouseLng = warehouse?.longitude ?? undefined
  createForm.warehouseLat = warehouse?.latitude ?? undefined
}

function searchOrders(keyword: string) {
  orderLoading.value = true
  getOrderPage({ number: 1, limit: 20, orderNo: keyword || undefined })
    .then((res) => {
      const list = res.records.map((item) => ({ id: item.id, orderNo: item.orderNo }))
      list.forEach((item) => {
        orderCache[item.id] = item
      })
      orderOptions.value = list
    })
    .catch(() => {
      orderOptions.value = []
    })
    .finally(() => {
      orderLoading.value = false
    })
}

/** 已选中但不在当前搜索结果里的订单要补进选项，否则选择器只显示主键 */
function orderOptionsFor(selectedId?: string) {
  const cached = selectedId ? orderCache[selectedId] : undefined
  if (!cached || !cached.orderNo || orderOptions.value.some((item) => item.id === cached.id)) {
    return orderOptions.value
  }
  return [cached, ...orderOptions.value]
}

const createVisible = ref(false)
const createSubmitting = ref(false)
const createFormRef = ref<FormInstance>()
const createForm = reactive<RoutePlanForm>({
  warehouseId: '',
  warehouseLng: undefined,
  warehouseLat: undefined,
  riderId: undefined,
  vehicleId: undefined,
  algorithm: 'NN',
  triggerSource: 2,
  deviceId: undefined,
  stops: [],
})
const createRules: FormRules<RoutePlanForm> = {
  warehouseId: [{ required: true, message: '请选择出发仓库', trigger: 'change' }],
  warehouseLng: [{ required: true, message: '请输入出发仓库经度', trigger: 'blur' }],
  warehouseLat: [{ required: true, message: '请输入出发仓库纬度', trigger: 'blur' }],
  algorithm: [{ required: true, message: '请选择路径规划策略', trigger: 'change' }],
}

const assignVisible = ref(false)
const assignSubmitting = ref(false)
const assignFormRef = ref<FormInstance>()
const assignForm = reactive({ planId: '', planNo: '', riderId: undefined as string | undefined, vehicleId: undefined as string | undefined })
const assignRules: FormRules<typeof assignForm> = {
  riderId: [{ required: true, message: '请选择骑手', trigger: 'change' }],
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<RoutePlanDetailsVO>()
const stopList = ref<RouteStopVO[]>([])
const riderInfo = ref<RiderVO>()
const originLng = ref<number>()
const originLat = ref<number>()
const stopDirty = ref(false)

const chartRef = ref<HTMLDivElement>()
const geoReady = ref(false)
let chart: ReturnType<typeof echarts.init> | null = null
let mapRegistered = false

function handleReset() {
  dateRange.value = null
  reset()
}

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  warehouseList.value = await getWarehouseEnabledList().catch(() => [])
  const riderRes = await getRiderPage({ number: 1, limit: 100 }).catch(() => undefined)
  riderOptions.value = riderRes?.records ?? []
  const vehicleRes = await getVehiclePage({ number: 1, limit: 100 }).catch(() => undefined)
  vehicleOptions.value = vehicleRes?.records ?? []
  const deviceRes = await getDevicePage({ number: 1, limit: 100 }).catch(() => undefined)
  deviceList.value = deviceRes?.records ?? []
  await loadChinaMap()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
  chart = null
})

async function loadChinaMap() {
  if (mapRegistered) {
    geoReady.value = true
    return
  }
  try {
    const resp = await fetch(CHINA_GEO_URL)
    if (!resp.ok) {
      throw new Error(`地图数据请求失败：${resp.status}`)
    }
    const geoJson = await resp.json()
    echarts.registerMap('china', geoJson)
    mapRegistered = true
    geoReady.value = true
  } catch {
    geoReady.value = false
    ElMessage.warning('地图底图加载失败，已降级为经纬度直角坐标系展示')
  }
  renderChart()
}

function handleResize() {
  chart?.resize()
}

function buildSegments(): number[][][] {
  const points: number[][] = []
  if (originLng.value !== undefined && originLat.value !== undefined) {
    points.push([originLng.value, originLat.value])
  }
  stopList.value.forEach((item) => {
    if (item.longitude !== undefined && item.latitude !== undefined) {
      points.push([item.longitude, item.latitude])
    }
  })
  const segments: number[][][] = []
  for (let i = 0; i < points.length - 1; i += 1) {
    segments.push([points[i], points[i + 1]])
  }
  return segments
}

function renderChart() {
  if (!chart) {
    return
  }
  const stops = stopList.value
  const segments = buildSegments().map((coords) => ({ coords }))
  const riderPoint =
    riderInfo.value?.curLng !== undefined && riderInfo.value?.curLat !== undefined
      ? [[riderInfo.value.curLng, riderInfo.value.curLat]]
      : []

  const option = geoReady.value
    ? {
        tooltip: { trigger: 'item' },
        geo: {
          map: 'china',
          roam: true,
          zoom: 1.2,
          label: { show: false },
          itemStyle: { areaColor: '#f2f6fc', borderColor: '#c0c4cc' },
          emphasis: { label: { show: false }, itemStyle: { areaColor: '#e4e7ed' } },
        },
        series: [
          {
            name: '配送途经点',
            type: 'scatter',
            coordinateSystem: 'geo',
            symbolSize: 18,
            itemStyle: { color: '#409eff' },
            label: { show: true, formatter: '{b}', color: '#ffffff', fontSize: 11 },
            data: stops.map((item) => ({ name: String(item.seq), value: [item.longitude, item.latitude] })),
          },
          {
            name: '配送路线',
            type: 'lines',
            coordinateSystem: 'geo',
            zlevel: 2,
            lineStyle: { color: '#67c23a', width: 2, opacity: 0.85, curveness: 0.12 },
            effect: { show: true, period: 4, trailLength: 0.25, symbol: 'arrow', symbolSize: 7, color: '#e6a23c' },
            data: segments,
          },
          {
            name: '骑手位置',
            type: 'scatter',
            coordinateSystem: 'geo',
            symbolSize: 16,
            symbol: 'pin',
            itemStyle: { color: '#f56c6c' },
            label: { show: true, formatter: '骑手', position: 'top', color: '#f56c6c', fontSize: 11 },
            data: riderPoint,
          },
        ],
      }
    : {
        tooltip: { trigger: 'item' },
        grid: { left: 60, right: 30, top: 40, bottom: 50 },
        xAxis: { type: 'value', name: '经度', scale: true, splitLine: { lineStyle: { type: 'dashed' } } },
        yAxis: { type: 'value', name: '纬度', scale: true, splitLine: { lineStyle: { type: 'dashed' } } },
        series: [
          {
            name: '配送途经点',
            type: 'scatter',
            symbolSize: 18,
            itemStyle: { color: '#409eff' },
            label: {
              show: true,
              position: 'top',
              color: '#409eff',
              formatter: (params: { dataIndex: number }) => String(stops[params.dataIndex]?.seq ?? ''),
            },
            data: stops.map((item) => [item.longitude, item.latitude]),
          },
          {
            name: '配送路线',
            type: 'lines',
            coordinateSystem: 'cartesian2d',
            polyline: false,
            zlevel: 2,
            lineStyle: { color: '#67c23a', width: 2, opacity: 0.85 },
            effect: { show: true, period: 4, trailLength: 0.25, symbol: 'arrow', symbolSize: 7, color: '#e6a23c' },
            data: segments,
          },
          {
            name: '骑手位置',
            type: 'scatter',
            symbolSize: 16,
            itemStyle: { color: '#f56c6c' },
            label: { show: true, position: 'top', formatter: '骑手', color: '#f56c6c' },
            data: riderPoint,
          },
        ],
      }

  chart.setOption(option as never, true)
}

async function ensureChart() {
  await nextTick()
  if (!chartRef.value) {
    return
  }
  if (!chart || chart.isDisposed()) {
    chart = echarts.init(chartRef.value)
  }
  renderChart()
}

function handleDrawerClosed() {
  chart?.dispose()
  chart = null
}

async function openDetail(row: RoutePlanVO) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = undefined
  stopList.value = []
  stopDirty.value = false
  riderInfo.value = undefined
  try {
    const data = await getRoutePlanDetails(row.id)
    detail.value = data
    stopList.value = [...(data.stops ?? [])]
    // 重排要用出发仓库的坐标，而仓库表里本来就有，先带上；确实取不到时清空，
    // 避免沿用上一个方案残留的坐标
    const origin = await resolveWarehouse(data.warehouseId)
    originLng.value = origin?.longitude ?? undefined
    originLat.value = origin?.latitude ?? undefined
    if (data.riderId) {
      riderInfo.value = await getRiderDetails(data.riderId).catch(() => undefined)
    }
  } finally {
    detailLoading.value = false
  }
  await ensureChart()
}

async function refreshStops() {
  if (!detail.value) {
    return
  }
  stopList.value = await listRouteStops(detail.value.id)
  stopDirty.value = false
  renderChart()
}

function openCreate() {
  Object.assign(createForm, {
    warehouseId: '',
    warehouseLng: undefined,
    warehouseLat: undefined,
    riderId: undefined,
    vehicleId: undefined,
    algorithm: 'NN',
    triggerSource: 2,
    deviceId: undefined,
    stops: [],
  })
  createVisible.value = true
  createFormRef.value?.clearValidate()
}

function addStop() {
  const item: RouteStopItemDTO = { orderId: '', address: '', longitude: 0, latitude: 0 }
  createForm.stops = [...createForm.stops, item]
}

function removeStop(index: number) {
  const stops = [...createForm.stops]
  stops.splice(index, 1)
  createForm.stops = stops
}

async function submitCreate() {
  const valid = await createFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  if (createForm.stops.length === 0) {
    ElMessage.warning('请至少添加一个配送点')
    return
  }
  const invalid = createForm.stops.some(
    (item) => !item.orderId || !item.address || typeof item.longitude !== 'number' || typeof item.latitude !== 'number',
  )
  if (invalid) {
    ElMessage.warning('配送点的订单、地址与经纬度均为必填')
    return
  }
  createSubmitting.value = true
  try {
    const payload: RoutePlanCreateDTO = {
      warehouseId: createForm.warehouseId,
      warehouseLng: createForm.warehouseLng as number,
      warehouseLat: createForm.warehouseLat as number,
      riderId: createForm.riderId || undefined,
      vehicleId: createForm.vehicleId || undefined,
      algorithm: createForm.algorithm,
      triggerSource: Number(createForm.triggerSource),
      deviceId: createForm.deviceId || undefined,
      stops: createForm.stops,
    }
    await createRoutePlan(payload)
    ElMessage.success('规划成功')
    createVisible.value = false
    load()
  } finally {
    createSubmitting.value = false
  }
}

function openAssign(row: RoutePlanVO) {
  Object.assign(assignForm, {
    planId: row.id,
    planNo: row.planNo,
    riderId: row.riderId,
    vehicleId: row.vehicleId,
  })
  assignVisible.value = true
  assignFormRef.value?.clearValidate()
}

async function submitAssign() {
  const valid = await assignFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  assignSubmitting.value = true
  try {
    await assignRoute({
      planId: assignForm.planId,
      riderId: assignForm.riderId,
      vehicleId: assignForm.vehicleId,
    })
    ElMessage.success('派单成功')
    assignVisible.value = false
    load()
  } finally {
    assignSubmitting.value = false
  }
}

async function handleStart(row: RoutePlanVO) {
  await ElMessageBox.confirm(`确认方案【${row.planNo}】发车吗？发车后将联动包裹出库与运输。`, '提示', {
    type: 'warning',
  })
  await startRoutePlan(row.id)
  ElMessage.success('发车成功')
  load()
}

async function handleCancelPlan(row: RoutePlanVO) {
  await ElMessageBox.confirm(`确认取消方案【${row.planNo}】吗？`, '提示', { type: 'warning' })
  await cancelRoutePlan(row.id)
  ElMessage.success('取消成功')
  load()
}

async function handleArrive(stop: RouteStopVO) {
  await ElMessageBox.confirm(`确认骑手已到达【${stop.address}】吗？`, '提示', { type: 'warning' })
  await arriveStop({ stopId: stop.id })
  ElMessage.success('已记录到达')
  await refreshStops()
}

async function handleSign(stop: RouteStopVO) {
  await ElMessageBox.confirm(`确认【${stop.address}】妥投签收吗？`, '提示', { type: 'warning' })
  await signStop({ stopId: stop.id })
  ElMessage.success('签收成功')
  await refreshStops()
  load()
}

async function handleAbnormal(stop: RouteStopVO) {
  const { value } = await ElMessageBox.prompt(`标记【${stop.address}】为异常`, '异常登记', {
    inputPlaceholder: '请输入异常说明，如拒收/联系不上',
    inputType: 'textarea',
    type: 'warning',
  })
  await abnormalStop({ stopId: stop.id, remark: value || undefined })
  ElMessage.success('已记录异常')
  await refreshStops()
  load()
}

function moveStop(index: number, offset: number) {
  const target = index + offset
  if (target < 0 || target >= stopList.value.length) {
    return
  }
  const list = [...stopList.value]
  const temp = list[index]
  list[index] = list[target]
  list[target] = temp
  stopList.value = list.map((item, i) => ({ ...item, seq: i + 1 }))
  stopDirty.value = true
  renderChart()
}

async function saveOrder() {
  if (!detail.value) {
    return
  }
  if (originLng.value === undefined || originLat.value === undefined) {
    ElMessage.warning('请先填写出发仓库经纬度，用于重算里程与预计到达时间')
    return
  }
  await reorderRouteStops({
    planId: detail.value.id,
    warehouseLng: originLng.value,
    warehouseLat: originLat.value,
    stopIds: stopList.value.map((item) => item.id),
  })
  ElMessage.success('重排成功')
  await refreshStops()
  load()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form :model="query" inline @submit.prevent>
        <el-form-item label="方案编号">
          <el-input v-model="query.planNo" placeholder="请输入方案编号" clearable style="width: 170px" />
        </el-form-item>
        <el-form-item label="出发仓库">
          <el-select v-model="query.warehouseId" placeholder="全部" filterable clearable style="width: 180px">
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="`${item.warehouseName}（${item.warehouseCode}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="骑手">
          <el-select v-model="query.riderId" placeholder="全部" clearable filterable style="width: 150px">
            <el-option v-for="item in riderOptions" :key="item.id" :label="item.riderName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="方案状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option
              v-for="item in ROUTE_PLAN_STATUS_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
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
        <span class="title">配送方案列表</span>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>生成配送方案
        </el-button>
      </div>

      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="planNo" label="方案编号" min-width="180" />
        <el-table-column label="出发仓库" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column label="骑手" width="110">
          <template #default="{ row }">{{ row.riderName ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="车辆" width="110">
          <template #default="{ row }">{{ row.vehiclePlateNo ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="规划策略" width="150">
          <template #default="{ row }">
            {{ ROUTE_ALGORITHM_OPTIONS.find((item) => item.value === row.algorithm)?.label ?? row.algorithm ?? '-' }}
          </template>
        </el-table-column>
        <el-table-column label="触发来源" width="100">
          <template #default="{ row }">{{ dictLabel(TRIGGER_SOURCE_OPTIONS, row.triggerSource) }}</template>
        </el-table-column>
        <el-table-column prop="stopCount" label="途经点" width="80" />
        <el-table-column prop="totalDistance" label="总里程(km)" width="110" />
        <el-table-column prop="totalDuration" label="预计时长(分)" width="120" />
        <el-table-column prop="totalWeight" label="载货总重(kg)" width="120" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="routePlanStatusOption(row.status).tag">{{ routePlanStatusOption(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" v-if="row.status === ROUTE_PLAN_STATUS.GENERATED" link type="primary" @click="openAssign(row)">
              派单/改派
            </el-button>
            <el-button
              v-if="row.status === ROUTE_PLAN_STATUS.GENERATED && row.riderId"
              link
              type="primary"
              @click="handleStart(row)"
            >
              发车
            </el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" v-if="row.status === ROUTE_PLAN_STATUS.GENERATED" link type="primary" @click="handleCancelPlan(row)">
              取消
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="createVisible" title="生成配送方案" width="960px" top="5vh">
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="120px">
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="出发仓库" prop="warehouseId">
              <el-select
                v-model="createForm.warehouseId"
                placeholder="请选择出发仓库"
                filterable
                style="width: 100%"
                @change="applyWarehouseCoords"
              >
                <el-option
                  v-for="item in warehouseList"
                  :key="item.id"
                  :label="`${item.warehouseName}（${item.warehouseCode}）`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="仓库经度" prop="warehouseLng">
              <el-input-number
                v-model="createForm.warehouseLng"
                :min="-180"
                :max="180"
                :precision="6"
                :controls="false"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="仓库纬度" prop="warehouseLat">
              <el-input-number
                v-model="createForm.warehouseLat"
                :min="-90"
                :max="90"
                :precision="6"
                :controls="false"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="指派骑手" prop="riderId">
              <el-select v-model="createForm.riderId" placeholder="可空，后续派单" clearable filterable style="width: 100%">
                <el-option
                  v-for="item in riderOptions"
                  :key="item.id"
                  :label="`${item.riderName}（${item.phone}）`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="指派车辆" prop="vehicleId">
              <el-select v-model="createForm.vehicleId" placeholder="可空" clearable filterable style="width: 100%">
                <el-option v-for="item in vehicleOptions" :key="item.id" :label="item.plateNo" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="规划策略" prop="algorithm">
              <el-select v-model="createForm.algorithm" placeholder="请选择策略" style="width: 100%">
                <el-option
                  v-for="item in ROUTE_ALGORITHM_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                  :disabled="!item.implemented"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="触发来源" prop="triggerSource">
              <el-select v-model="createForm.triggerSource" placeholder="请选择" style="width: 100%">
                <el-option
                  v-for="item in TRIGGER_SOURCE_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="触发设备" prop="deviceId">
              <el-select v-model="createForm.deviceId" placeholder="硬件按键触发时选择，可空" clearable filterable style="width: 100%">
                <el-option
                  v-for="item in deviceList"
                  :key="item.id"
                  :label="`${item.deviceName}（${item.deviceCode}）`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="配送点明细">
          <div style="width: 100%">
            <el-button size="small" @click="addStop">
              <el-icon><Plus /></el-icon>添加配送点
            </el-button>
            <el-table :data="createForm.stops" size="small" border style="margin-top: 8px">
              <el-table-column label="订单" width="200">
                <template #default="{ row }">
                  <el-select
                    v-model="row.orderId"
                    placeholder="搜索订单号"
                    filterable
                    remote
                    clearable
                    :remote-method="searchOrders"
                    :loading="orderLoading"
                    style="width: 100%"
                  >
                    <el-option
                      v-for="item in orderOptionsFor(row.orderId)"
                      :key="item.id"
                      :label="item.orderNo"
                      :value="item.id"
                    />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="配送地址" min-width="200">
                <template #default="{ row }">
                  <el-input v-model="row.address" placeholder="收货地址" maxlength="255" />
                </template>
              </el-table-column>
              <el-table-column label="经度" width="140">
                <template #default="{ row }">
                  <el-input-number v-model="row.longitude" :min="-180" :max="180" :precision="6" :controls="false" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column label="纬度" width="140">
                <template #default="{ row }">
                  <el-input-number v-model="row.latitude" :min="-90" :max="90" :precision="6" :controls="false" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column label="载重(kg)" width="130">
                <template #default="{ row }">
                  <el-input-number v-model="row.weight" :min="0" :precision="2" :controls="false" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column label="操作" width="70">
                <template #default="{ $index }">
                  <el-button link type="primary" @click="removeStop($index)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="createSubmitting" @click="submitCreate">生成方案</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignVisible" title="派单 / 改派" width="480px">
      <el-form ref="assignFormRef" :model="assignForm" :rules="assignRules" label-width="100px">
        <el-form-item label="方案编号">
          <span>{{ assignForm.planNo }}</span>
        </el-form-item>
        <el-form-item label="指派骑手" prop="riderId">
          <el-select v-model="assignForm.riderId" placeholder="请选择骑手" clearable filterable style="width: 100%">
            <el-option
              v-for="item in riderOptions"
              :key="item.id"
              :label="`${item.riderName}（${item.phone}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="指派车辆" prop="vehicleId">
          <el-select v-model="assignForm.vehicleId" placeholder="可空" clearable filterable style="width: 100%">
            <el-option v-for="item in vehicleOptions" :key="item.id" :label="item.plateNo" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="assignSubmitting" @click="submitAssign">确定派单</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="配送方案详情" size="86%" destroy-on-close @closed="handleDrawerClosed">
      <div v-loading="detailLoading">
        <el-descriptions v-if="detail" :column="4" border size="small">
          <el-descriptions-item label="方案编号">{{ detail.planNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="routePlanStatusOption(detail.status).tag">
              {{ routePlanStatusOption(detail.status).label }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="出发仓库">{{ warehouseName(detail.warehouseId) }}</el-descriptions-item>
          <el-descriptions-item label="规划策略">
            {{ ROUTE_ALGORITHM_OPTIONS.find((item) => item.value === detail?.algorithm)?.label ?? detail?.algorithm ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="骑手">
            {{ detail.riderName ?? '-' }}
            <span v-if="riderInfo">（{{ riderInfo.phone }}）</span>
          </el-descriptions-item>
          <el-descriptions-item label="车辆">{{ detail.vehiclePlateNo ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="总里程(km)">{{ detail.totalDistance ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="预计时长(分)">{{ detail.totalDuration ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="载货总重(kg)">{{ detail.totalWeight ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="发车时间">{{ detail.startedAt ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="完成时间">{{ detail.finishedAt ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detail.createTime }}</el-descriptions-item>
        </el-descriptions>

        <el-row :gutter="12" style="margin-top: 12px">
          <el-col :span="14">
            <el-card shadow="never">
              <div class="table-toolbar">
                <span class="title">配送路线（{{ geoReady ? '地图模式' : '经纬度坐标模式' }}）</span>
                <el-tag v-if="riderInfo?.curLng" type="warning">
                  骑手当前：{{ riderInfo.curLng }} , {{ riderInfo.curLat }}
                </el-tag>
              </div>
              <div ref="chartRef" style="width: 100%; height: 420px"></div>
              <el-alert
                v-if="!geoReady"
                type="info"
                show-icon
                :closable="false"
                title="在线地图底图不可用，已降级为经纬度直角坐标系展示路线"
                style="margin-top: 8px"
              />
            </el-card>
          </el-col>
          <el-col :span="10">
            <el-card shadow="never">
              <div class="table-toolbar">
                <span class="title">途经点（{{ stopList.length }}）</span>
                <div>
                  <span style="font-size: 12px; color: #909399; margin-right: 6px">出发点经纬度（重排必填）</span>
                  <el-input-number
                    v-model="originLng"
                    :min="-180"
                    :max="180"
                    :precision="6"
                    :controls="false"
                    placeholder="出发点经度"
                    size="small"
                    style="width: 120px"
                  />
                  <el-input-number
                    v-model="originLat"
                    :min="-90"
                    :max="90"
                    :precision="6"
                    :controls="false"
                    placeholder="出发点纬度"
                    size="small"
                    style="width: 120px; margin: 0 6px"
                  />
                  <el-button
                    size="small"
                    type="primary"
                    :disabled="detail?.status !== ROUTE_PLAN_STATUS.GENERATED || !stopDirty"
                    @click="saveOrder"
                  >
                    保存顺序
                  </el-button>
                </div>
              </div>
              <el-table :data="stopList" size="small" border max-height="420">
                <el-table-column prop="seq" label="序" width="45" />
                <el-table-column prop="address" label="配送地址" min-width="160" show-overflow-tooltip />
                <el-table-column label="经纬度" width="150">
                  <template #default="{ row }">{{ row.longitude }} , {{ row.latitude }}</template>
                </el-table-column>
                <el-table-column prop="distance" label="里程(km)" width="90" />
                <el-table-column prop="eta" label="预计到达" width="150" />
                <el-table-column label="状态" width="90">
                  <template #default="{ row }">
                    <el-tag :type="routeStopStatusOption(row.status).tag">
                      {{ routeStopStatusOption(row.status).label }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="230" fixed="right">
                  <template #default="{ row, $index }">
                    <el-button
                      v-if="row.status === ROUTE_STOP_STATUS.PENDING"
                      link
                      type="primary"
                      @click="handleArrive(row)"
                    >
                      到达
                    </el-button>
                    <el-button
                      v-if="row.status === ROUTE_STOP_STATUS.PENDING || row.status === ROUTE_STOP_STATUS.ARRIVED"
                      link
                      type="primary"
                      @click="handleSign(row)"
                    >
                      签收
                    </el-button>
                    <el-button
                      v-if="row.status === ROUTE_STOP_STATUS.PENDING || row.status === ROUTE_STOP_STATUS.ARRIVED"
                      link
                      type="primary"
                      @click="handleAbnormal(row)"
                    >
                      异常
                    </el-button>
                    <el-button
                      v-if="detail?.status === ROUTE_PLAN_STATUS.GENERATED"
                      link
                      type="primary"
                      :disabled="$index === 0"
                      @click="moveStop($index, -1)"
                    >
                      上移
                    </el-button>
                    <el-button
                      v-if="detail?.status === ROUTE_PLAN_STATUS.GENERATED"
                      link
                      type="primary"
                      :disabled="$index === stopList.length - 1"
                      @click="moveStop($index, 1)"
                    >
                      下移
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>
        </el-row>
      </div>
    </el-drawer>
  </div>
</template>
