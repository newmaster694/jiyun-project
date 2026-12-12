<script setup lang="ts">
import { computed, markRaw, onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import { Bell, Goods, Refresh, Sort, Tickets, Warning } from '@element-plus/icons-vue'
import { get } from '@/utils/request'
import { useUserStore } from '@/stores/user'

interface Page<T> {
  records: T[]
  total: string
}

interface WorkOrderStats {
  total: string
  statusCount: Record<string, string>
  typeCount: Record<string, string>
  avgHandleHours: number | null
}

interface InventoryAlertItem {
  id: string
  warehouseName?: string
  locationCode?: string
  skuCode?: string
  skuName?: string
  quantity: number | null
  safetyStock: number | null
  unit?: string
}

interface PerformanceRankItem {
  userId: string
  pickCount: number | null
  sortCount: number | null
  inboundCount: number | null
  sortAccuracy: number | null
  score: number | null
}

interface EnvNodeItem {
  id: string
  deviceId: string
  warehouseId: string
  temperature: number | null
  humidity: number | null
  smoke: number | null
  light: number | null
  abnormal: boolean
  deviceTime: string
}

const WORK_ORDER_TYPES: Record<string, string> = {
  '1': '质检异常',
  '2': '设备维修',
  '3': '库存盘点',
  '4': '客户投诉',
}

const WEEK_NAMES = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

const userStore = useUserStore()

const loading = ref(false)
const orderTotal = ref<number | null>(null)
const alarmTotal = ref<number | null>(null)
const alertCount = ref<number | null>(null)
const alertList = ref<InventoryAlertItem[]>([])
const pendingWorkOrder = ref<number | null>(null)
const sortTodayTotal = ref<number | null>(null)
const envList = ref<EnvNodeItem[]>([])
const stats = ref<WorkOrderStats | null>(null)
const rankList = ref<PerformanceRankItem[]>([])

const typeChartRef = ref<HTMLDivElement>()
const rankChartRef = ref<HTMLDivElement>()
let typeChart: echarts.ECharts | null = null
let rankChart: echarts.ECharts | null = null

const now = new Date()
const dateText = `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${WEEK_NAMES[now.getDay()]}`

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '凌晨好'
  if (h < 9) return '早上好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const displayName = computed(
  () => userStore.userInfo?.realName || userStore.userInfo?.username || '管理员',
)

const roleText = computed(
  () => userStore.userInfo?.roleList?.map((r) => r.roleName).filter(Boolean).join(' / ') ?? '',
)

const statCards = computed(() => [
  {
    title: '订单总数',
    value: fmt(orderTotal.value),
    icon: markRaw(Goods),
    color: '#409eff',
    bg: 'rgba(64, 158, 255, 0.12)',
  },
  {
    title: '未处理告警',
    value: fmt(alarmTotal.value),
    icon: markRaw(Bell),
    color: '#f56c6c',
    bg: 'rgba(245, 108, 108, 0.12)',
  },
  {
    title: '库存预警',
    value: fmt(alertCount.value),
    icon: markRaw(Warning),
    color: '#e6a23c',
    bg: 'rgba(230, 162, 60, 0.12)',
  },
  {
    title: '待处理工单',
    value: fmt(pendingWorkOrder.value),
    icon: markRaw(Tickets),
    color: '#9254de',
    bg: 'rgba(146, 84, 222, 0.12)',
  },
  {
    title: '今日分拣任务',
    value: fmt(sortTodayTotal.value),
    icon: markRaw(Sort),
    color: '#13c2c2',
    bg: 'rgba(19, 194, 194, 0.12)',
  },
])

const pieData = computed(() => {
  const s = stats.value
  if (!s || !s.typeCount) return []
  return Object.entries(s.typeCount).map(([k, v]) => ({
    name: WORK_ORDER_TYPES[k] ?? `类型${k}`,
    value: Number(v) || 0,
  }))
})

const hasTypeData = computed(() => pieData.value.some((d) => d.value > 0))

const alertRows = computed(() => alertList.value.slice(0, 6))

function fmt(v: number | null): string {
  return v === null ? '--' : String(v)
}

function pad(n: number): string {
  return String(n).padStart(2, '0')
}

function todayRange(): { beginTime: string; endTime: string } {
  const d = new Date()
  const day = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
  return { beginTime: `${day} 00:00:00`, endTime: `${day} 23:59:59` }
}

function val<T>(r: PromiseSettledResult<T | null>): T | null {
  return r.status === 'fulfilled' ? r.value : null
}

function envMetrics(n: EnvNodeItem) {
  return [
    {
      label: '温度',
      text: n.temperature == null ? '--' : `${n.temperature}℃`,
      danger: n.temperature != null && n.temperature > 40,
    },
    {
      label: '湿度',
      text: n.humidity == null ? '--' : `${n.humidity}%`,
      danger: n.humidity != null && n.humidity > 85,
    },
    {
      label: '烟雾',
      text: n.smoke == null ? '--' : `${n.smoke}ppm`,
      danger: n.smoke != null && n.smoke > 200,
    },
    {
      label: '光照',
      text: n.light == null ? '--' : `${n.light}lux`,
      danger: false,
    },
  ]
}

function renderTypeChart() {
  if (!typeChart && typeChartRef.value) {
    typeChart = echarts.init(typeChartRef.value)
  }
  if (!typeChart) return
  typeChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}：{c} 件（{d}%）' },
    legend: { bottom: 0, icon: 'circle', textStyle: { color: '#606266' } },
    series: [
      {
        name: '工单类型',
        type: 'pie',
        radius: ['42%', '66%'],
        center: ['50%', '44%'],
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{c} 件', color: '#606266' },
        data: pieData.value,
      },
    ],
  })
}

function renderRankChart() {
  if (!rankChart && rankChartRef.value) {
    rankChart = echarts.init(rankChartRef.value)
  }
  if (!rankChart) return
  const list = rankList.value
  rankChart.setOption({
    grid: { left: 64, right: 56, top: 12, bottom: 24 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#eef1f6' } },
      axisLabel: { color: '#909399' },
    },
    yAxis: {
      type: 'category',
      inverse: true,
      data: list.map((_item, i) => `第${i + 1}名`),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#606266' },
    },
    series: [
      {
        name: '加权得分',
        type: 'bar',
        barWidth: 12,
        itemStyle: {
          borderRadius: 6,
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#83bff6' },
            { offset: 1, color: '#188df0' },
          ]),
        },
        label: { show: true, position: 'right', color: '#606266' },
        data: list.map((item) => Number(item.score) || 0),
      },
    ],
  })
}

async function loadAll() {
  loading.value = true
  const { beginTime, endTime } = todayRange()
  const results = await Promise.allSettled([
    get<WorkOrderStats>('/work/order/stats').catch(() => null),
    get<Page<unknown>>('/order/page', { number: 1, limit: 1 }).catch(() => null),
    get<Page<unknown>>('/iot/alarm/page', { number: 1, limit: 1, status: 0 }).catch(() => null),
    get<InventoryAlertItem[]>('/wms/inventory/alerts').catch(() => null),
    get<EnvNodeItem[]>('/iot/env/latest').catch(() => null),
    get<PerformanceRankItem[]>('/wms/performance/ranking', { limit: 10 }).catch(() => null),
    get<Page<unknown>>('/wms/sort/task/page', { number: 1, limit: 1, beginTime, endTime }).catch(
      () => null,
    ),
  ])
  const [statsRes, orderRes, alarmRes, alertRes, envRes, rankRes, sortRes] = results

  const statsData = val(statsRes)
  stats.value = statsData
  pendingWorkOrder.value = statsData ? Number(statsData.statusCount?.['待处理'] ?? 0) : null

  const orderPage = val(orderRes)
  orderTotal.value = orderPage ? Number(orderPage.total) || 0 : null

  const alarmPage = val(alarmRes)
  alarmTotal.value = alarmPage ? Number(alarmPage.total) || 0 : null

  const alerts = val(alertRes)
  alertList.value = alerts ?? []
  alertCount.value = alerts ? alerts.length : null

  envList.value = val(envRes) ?? []
  rankList.value = val(rankRes) ?? []

  const sortPage = val(sortRes)
  sortTodayTotal.value = sortPage ? Number(sortPage.total) || 0 : null

  loading.value = false
  renderTypeChart()
  renderRankChart()
}

function handleResize() {
  typeChart?.resize()
  rankChart?.resize()
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  loadAll()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  typeChart?.dispose()
  typeChart = null
  rankChart?.dispose()
  rankChart = null
})
</script>

<template>
  <div class="page-container dashboard-page">
    <el-card class="welcome-card" shadow="never">
      <div class="welcome">
        <div class="welcome-left">
          <div class="hello">{{ greeting }}，{{ displayName }}</div>
          <div class="sub">
            <el-tag v-if="roleText" size="small" effect="light" class="role-tag">
              {{ roleText }}
            </el-tag>
            <span>欢迎使用极运智能物流管理平台，祝你工作顺利！</span>
          </div>
        </div>
        <div class="welcome-right">
          <div class="date">{{ dateText }}</div>
          <el-button type="primary" :icon="Refresh" :loading="loading" @click="loadAll">
            刷新
          </el-button>
        </div>
      </div>
    </el-card>

    <div class="stat-grid">
      <el-card v-for="card in statCards" :key="card.title" shadow="hover" class="stat-card">
        <div class="stat-body">
          <div class="stat-icon" :style="{ color: card.color, background: card.bg }">
            <el-icon :size="24"><component :is="card.icon" /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
            <div class="stat-title">{{ card.title }}</div>
          </div>
        </div>
      </el-card>
    </div>

    <el-row :gutter="16" class="block-row">
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>工单类型分布</span>
              <span v-if="stats" class="card-extra">
                工单总量 {{ stats.total }} 件，平均处理时长
                {{ stats.avgHandleHours == null ? '--' : stats.avgHandleHours + ' 小时' }}
              </span>
            </div>
          </template>
          <div class="chart-wrap">
            <div ref="typeChartRef" class="chart"></div>
            <div v-if="!hasTypeData" class="chart-empty">
              <el-empty description="暂无工单数据" :image-size="72" />
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>绩效排行 Top10（加权得分）</span>
            </div>
          </template>
          <div class="chart-wrap">
            <div ref="rankChartRef" class="chart"></div>
            <div v-if="!rankList.length" class="chart-empty">
              <el-empty description="暂无绩效数据" :image-size="72" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="block-row">
      <el-col :xs="24" :md="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>仓库环境实时监测</span>
              <span class="card-extra">来源：物联网监测节点（温度/湿度/烟雾/光照）</span>
            </div>
          </template>
          <div v-if="envList.length" class="env-grid">
            <div
              v-for="node in envList"
              :key="node.id"
              class="env-card"
              :class="{ 'env-card-danger': node.abnormal }"
            >
              <div class="env-head">
                <span class="env-name">节点 {{ node.deviceId }}</span>
                <span class="env-tag" :class="node.abnormal ? 'bad' : 'good'">
                  {{ node.abnormal ? '异常' : '正常' }}
                </span>
              </div>
              <div class="env-metrics">
                <div v-for="m in envMetrics(node)" :key="m.label" class="env-metric">
                  <span class="metric-label">{{ m.label }}</span>
                  <span class="metric-value" :class="{ danger: m.danger }">{{ m.text }}</span>
                </div>
              </div>
              <div class="env-time">{{ node.deviceTime || '--' }}</div>
            </div>
          </div>
          <el-empty v-else description="暂无环境监测数据" :image-size="72" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="10">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>安全库存告警</span>
              <span class="card-extra">
                共 {{ alertCount == null ? '--' : alertCount }} 条
              </span>
            </div>
          </template>
          <el-table :data="alertRows" size="small" empty-text="暂无库存告警">
            <el-table-column prop="skuName" label="商品" min-width="120" show-overflow-tooltip>
              <template #default="{ row }">
                <div>{{ row.skuName || '--' }}</div>
                <div class="sku-code">{{ row.skuCode }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="locationCode" label="库位" width="100" show-overflow-tooltip />
            <el-table-column label="当前/安全库存" width="120" align="center">
              <template #default="{ row }">
                <span class="qty-danger">{{ row.quantity ?? '--' }}</span>
                <span> / {{ row.safetyStock ?? '--' }} {{ row.unit || '' }}</span>
              </template>
            </el-table-column>
            <el-table-column
              prop="warehouseName"
              label="仓库"
              width="100"
              show-overflow-tooltip
            />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.welcome-card {
  margin-bottom: 16px;
  border: none;
  background: linear-gradient(120deg, #ecf5ff 0%, #f7fbff 55%, #ffffff 100%);
}

.welcome {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.hello {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.sub {
  margin-top: 8px;
  font-size: 13px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 8px;
}

.role-tag {
  flex-shrink: 0;
}

.welcome-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.date {
  font-size: 14px;
  color: #606266;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.stat-body {
  display: flex;
  align-items: center;
  gap: 14px;
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.2;
}

.stat-title {
  margin-top: 4px;
  font-size: 13px;
  color: #909399;
}

.block-row {
  margin-bottom: 0;
}

.block-row .el-col {
  margin-bottom: 16px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  color: #303133;
}

.card-extra {
  font-size: 12px;
  font-weight: 400;
  color: #909399;
}

.chart-wrap {
  position: relative;
  height: 320px;
}

.chart {
  width: 100%;
  height: 100%;
}

.chart-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
}

.env-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
  gap: 12px;
}

.env-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 10px 12px;
  background: #fafcff;
}

.env-card-danger {
  border-color: #fbc4c4;
  background: #fef0f0;
}

.env-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.env-name {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}

.env-tag {
  font-size: 12px;
  padding: 1px 8px;
  border-radius: 10px;
}

.env-tag.good {
  color: #67c23a;
  background: #f0f9eb;
}

.env-tag.bad {
  color: #f56c6c;
  background: #fde2e2;
}

.env-metrics {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px 10px;
}

.env-metric {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
}

.metric-label {
  color: #909399;
}

.metric-value {
  color: #303133;
  font-weight: 600;
}

.metric-value.danger {
  color: #f56c6c;
}

.env-time {
  margin-top: 8px;
  font-size: 11px;
  color: #c0c4cc;
}

.qty-danger {
  color: #f56c6c;
  font-weight: 600;
}

.sku-code {
  font-size: 11px;
  color: #c0c4cc;
}
</style>
