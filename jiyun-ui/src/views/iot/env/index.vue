<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  getDevicePage,
  getEnvPage,
  getLatestEnv,
  getWarehouseOptions,
  type IotDevice,
  type IotEnvData,
  type QueryEnvDataDTO,
  type WarehouseOption,
} from '@/api/iot'

const TEMP_LIMIT = 40
const HUMIDITY_LIMIT = 85
const SMOKE_LIMIT = 500
const LIGHT_LIMIT = 2000

const warehouses = ref<WarehouseOption[]>([])
const envDevices = ref<IotDevice[]>([])
const latestList = ref<IotEnvData[]>([])
const latestLoading = ref(false)
const latestWarehouseId = ref<string | null>(null)

function deviceName(id: string | null): string {
  return envDevices.value.find((item) => item.id === id)?.deviceName ?? String(id ?? '-')
}

function overTemp(item: IotEnvData): boolean {
  return item.abnormal || (item.temperature ?? 0) > TEMP_LIMIT
}

function overHumidity(item: IotEnvData): boolean {
  return (item.humidity ?? 0) > HUMIDITY_LIMIT
}

function overSmoke(item: IotEnvData): boolean {
  return (item.smoke ?? 0) > SMOKE_LIMIT
}

function overLight(item: IotEnvData): boolean {
  return (item.light ?? 0) > LIGHT_LIMIT
}

async function loadLatest() {
  latestLoading.value = true
  try {
    latestList.value = await getLatestEnv(latestWarehouseId.value)
  } finally {
    latestLoading.value = false
  }
}

const chartNodeId = ref<string | null>(null)
const chartRef = ref<HTMLDivElement>()
let chart: echarts.ECharts | null = null

async function loadChart() {
  if (!chart || !chartNodeId.value) {
    return
  }
  const res = await getEnvPage({ deviceId: chartNodeId.value, number: 1, limit: 60 })
  const rows = [...res.records].reverse()
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['温度(℃)', '湿度(%)', '烟雾(ppm)', '光照(lux)'] },
    grid: { left: 50, right: 60, top: 40, bottom: 30 },
    xAxis: {
      type: 'category',
      data: rows.map((item) => item.deviceTime?.slice(5, 16) ?? item.createTime?.slice(5, 16) ?? ''),
    },
    yAxis: [
      { type: 'value', name: '温度/湿度' },
      { type: 'value', name: '烟雾/光照' },
    ],
    series: [
      { name: '温度(℃)', type: 'line', smooth: true, data: rows.map((item) => item.temperature) },
      { name: '湿度(%)', type: 'line', smooth: true, data: rows.map((item) => item.humidity) },
      { name: '烟雾(ppm)', type: 'line', smooth: true, yAxisIndex: 1, data: rows.map((item) => item.smoke) },
      { name: '光照(lux)', type: 'line', smooth: true, yAxisIndex: 1, data: rows.map((item) => item.light) },
    ],
  })
}

function resizeChart() {
  chart?.resize()
}

let timer: number | undefined

onMounted(async () => {
  chart = echarts.init(chartRef.value!)
  window.addEventListener('resize', resizeChart)
  const [warehouseList, deviceRes] = await Promise.all([getWarehouseOptions(), getDevicePage({ deviceType: 1, number: 1, limit: 100 })])
  warehouses.value = warehouseList
  envDevices.value = deviceRes.records
  if (envDevices.value.length > 0) {
    chartNodeId.value = envDevices.value[0].id
  }
  await Promise.all([loadLatest(), loadChart()])
  timer = window.setInterval(loadLatest, 5000)
})

onUnmounted(() => {
  window.clearInterval(timer)
  window.removeEventListener('resize', resizeChart)
  chart?.dispose()
  chart = null
})

async function onChartNodeChange() {
  await loadChart()
}

const timeRange = ref<[string, string] | null>(null)

function onTimeRangeChange(value: [string, string] | null) {
  query.beginTime = value ? value[0] : null
  query.endTime = value ? value[1] : null
}

const { loading, records, total, query, load, search, reset } = usePage<IotEnvData, QueryEnvDataDTO>(getEnvPage, {
  deviceId: null,
  warehouseId: null,
  abnormal: null,
  beginTime: null,
  endTime: null,
})

function resetQuery() {
  timeRange.value = null
  reset()
}
</script>

<template>
  <div class="page-container">
    <el-card shadow="never" style="margin-bottom: 12px">
      <div class="table-toolbar">
        <span class="title">实时环境监测（每 5 秒刷新，超限标红：温度&gt;{{ TEMP_LIMIT }}℃ / 湿度&gt;{{ HUMIDITY_LIMIT }}% / 烟雾&gt;{{ SMOKE_LIMIT }}ppm / 光照&gt;{{ LIGHT_LIMIT }}lux）</span>
        <div>
          <el-select v-model="latestWarehouseId" placeholder="全部仓库" clearable style="width: 180px; margin-right: 8px" @change="loadLatest">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
          <el-button icon="Refresh" :loading="latestLoading" @click="loadLatest">刷新</el-button>
        </div>
      </div>
      <div v-loading="latestLoading" class="node-card-list">
        <el-empty v-if="latestList.length === 0" description="暂无监测节点数据" :image-size="60" />
        <el-card v-for="item in latestList" :key="item.id" class="node-card" shadow="hover">
          <div class="node-head">
            <span class="node-name">{{ deviceName(item.deviceId) }}</span>
            <el-tag v-if="item.abnormal" type="danger" size="small">异常上报</el-tag>
            <el-tag v-else type="success" size="small">正常</el-tag>
          </div>
          <div class="node-metrics">
            <span :class="{ over: overTemp(item) }">温度 {{ item.temperature ?? '-' }} ℃</span>
            <span :class="{ over: overHumidity(item) }">湿度 {{ item.humidity ?? '-' }} %</span>
            <span :class="{ over: overSmoke(item) }">烟雾 {{ item.smoke ?? '-' }} ppm</span>
            <span :class="{ over: overLight(item) }">光照 {{ item.light ?? '-' }} lux</span>
          </div>
          <div class="node-time">采集时间：{{ item.deviceTime || item.createTime }}</div>
        </el-card>
      </div>
    </el-card>

    <el-card shadow="never" style="margin-bottom: 12px">
      <div class="table-toolbar">
        <span class="title">节点历史曲线（最近 60 条）</span>
        <el-select v-model="chartNodeId" placeholder="选择监测节点" filterable style="width: 220px" @change="onChartNodeChange">
          <el-option v-for="item in envDevices" :key="item.id" :label="item.deviceName" :value="item.id" />
        </el-select>
      </div>
      <div ref="chartRef" class="chart-box"></div>
    </el-card>

    <el-card shadow="never">
      <el-form inline class="search-form" @submit.prevent="search">
        <el-form-item label="仓库">
          <el-select v-model="query.warehouseId" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="监测节点">
          <el-select v-model="query.deviceId" placeholder="全部" clearable filterable style="width: 180px">
            <el-option v-for="item in envDevices" :key="item.id" :label="item.deviceName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否异常">
          <el-select v-model="query.abnormal" placeholder="全部" clearable style="width: 110px">
            <el-option label="正常" :value="false" />
            <el-option label="异常" :value="true" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间段">
          <el-date-picker
            v-model="timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            @change="onTimeRangeChange"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search">查询</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <div class="table-toolbar">
        <span class="title">历史环境数据</span>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column label="监测节点" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceName(row.deviceId) }}</template>
        </el-table-column>
        <el-table-column prop="temperature" label="温度(℃)" width="100" />
        <el-table-column prop="humidity" label="湿度(%)" width="100" />
        <el-table-column prop="smoke" label="烟雾(ppm)" width="110" />
        <el-table-column prop="light" label="光照(lux)" width="110" />
        <el-table-column label="是否异常" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.abnormal ? 'danger' : 'success'">{{ row.abnormal ? '异常' : '正常' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="deviceTime" label="采集时间" width="165" />
        <el-table-column prop="createTime" label="入库时间" width="165" />
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>
  </div>
</template>

<style scoped>
.node-card-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  min-height: 60px;
}

.node-card {
  width: 300px;
}

.node-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.node-name {
  font-weight: 600;
  font-size: 14px;
}

.node-metrics {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px 10px;
  font-size: 13px;
  color: #303133;
}

.node-metrics .over {
  color: #f56c6c;
  font-weight: 700;
}

.node-time {
  margin-top: 10px;
  font-size: 12px;
  color: #909399;
}

.chart-box {
  height: 320px;
}

.search-form {
  margin-bottom: 4px;
}
</style>
