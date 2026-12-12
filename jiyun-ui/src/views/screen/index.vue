<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { get } from '@/utils/request'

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

interface AlarmItem {
  id: string
  alarmLevel: number
  alarmContent: string
  statusDesc?: string
  alarmLevelDesc?: string
  deviceName?: string
  createTime: string
}

interface SortDistItem {
  name: string
  value: number
}

const SORT_STATUS_LIST: { code: number; name: string }[] = [
  { code: 0, name: '排队中' },
  { code: 1, name: '已下发' },
  { code: 2, name: '执行中' },
  { code: 3, name: '成功' },
  { code: 4, name: '卡货' },
  { code: 5, name: '人工介入' },
  { code: 6, name: '取消' },
]

const CLOSED_WORK_STATUS = ['已完成', '已关闭']

const LEVEL_COLORS: Record<number, string> = {
  1: '#ff4d4f',
  2: '#faad14',
  3: '#40a9ff',
}

const WEEK_NAMES = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

const router = useRouter()

const clock = ref('')
const todayOrder = ref<number | null>(null)
const totalOrder = ref<number | null>(null)
const todayInbound = ref<number | null>(null)
const todayOutbound = ref<number | null>(null)
const unhandledAlarm = ref<number | null>(null)
const abnormalWorkOrder = ref<number | null>(null)
const temperature = ref<number | null>(null)
const humidity = ref<number | null>(null)
const alarmList = ref<AlarmItem[]>([])
const sortDist = ref<SortDistItem[]>([])

const gaugeRef = ref<HTMLDivElement>()
const sortChartRef = ref<HTMLDivElement>()
let gaugeChart: echarts.ECharts | null = null
let sortChart: echarts.ECharts | null = null
let clockTimer: number | undefined
let dataTimer: number | undefined

const hasSortData = computed(() => sortDist.value.some((d) => d.value > 0))

const scrollList = computed(() =>
  alarmList.value.length > 4 ? [...alarmList.value, ...alarmList.value] : alarmList.value,
)

const scrolling = computed(() => alarmList.value.length > 4)

function pad(n: number): string {
  return String(n).padStart(2, '0')
}

function todayRange(): { beginTime: string; endTime: string } {
  const d = new Date()
  const day = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
  return { beginTime: `${day} 00:00:00`, endTime: `${day} 23:59:59` }
}

function tickClock() {
  const d = new Date()
  clock.value = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())} ${WEEK_NAMES[d.getDay()]}`
}

function fmt(v: number | null): string {
  return v === null ? '--' : String(v)
}

function val<T>(r: PromiseSettledResult<T | null>): T | null {
  return r.status === 'fulfilled' ? r.value : null
}

function levelColor(level: number): string {
  return LEVEL_COLORS[level] ?? '#40a9ff'
}

function shortTime(time?: string): string {
  return time ? time.slice(5, 16) : '--'
}

function avgOf(list: EnvNodeItem[], key: 'temperature' | 'humidity'): number | null {
  const values = list
    .map((n) => n[key])
    .filter((v): v is number => v != null)
    .map((v) => Number(v))
  if (!values.length) return null
  return Math.round((values.reduce((a, b) => a + b, 0) / values.length) * 10) / 10
}

function gaugeSeries(
  centerX: string,
  max: number,
  color: string,
  unit: string,
  name: string,
  value: number | null,
) {
  return {
    type: 'gauge' as const,
    center: [centerX, '58%'],
    radius: '76%',
    min: 0,
    max,
    splitNumber: 5,
    progress: { show: true, width: 8, itemStyle: { color } },
    axisLine: { lineStyle: { width: 8, color: [[1, 'rgba(120, 160, 255, 0.15)']] } },
    axisTick: { distance: -14, length: 4, lineStyle: { color: 'rgba(160, 200, 255, 0.4)' } },
    splitLine: { distance: -18, length: 8, lineStyle: { color: 'rgba(160, 200, 255, 0.5)' } },
    axisLabel: { distance: 12, color: 'rgba(180, 210, 255, 0.65)', fontSize: 10 },
    pointer: { width: 4, length: '58%', itemStyle: { color } },
    anchor: { show: true, size: 8, itemStyle: { color } },
    title: { offsetCenter: [0, '82%'], color: 'rgba(200, 225, 255, 0.85)', fontSize: 13 },
    detail: {
      offsetCenter: [0, '52%'],
      fontSize: 18,
      fontWeight: 700,
      color,
      formatter: value === null ? () => '--' : `{value}${unit}`,
    },
    data: [{ value: value ?? 0, name }],
  }
}

function renderGauge() {
  if (!gaugeChart && gaugeRef.value) {
    gaugeChart = echarts.init(gaugeRef.value)
  }
  if (!gaugeChart) return
  gaugeChart.setOption({
    series: [
      gaugeSeries('26%', 60, '#36cfc9', '℃', '仓库温度', temperature.value),
      gaugeSeries('74%', 100, '#5b8ff9', '%', '仓库湿度', humidity.value),
    ],
  })
}

function renderSortChart() {
  if (!sortChart && sortChartRef.value) {
    sortChart = echarts.init(sortChartRef.value)
  }
  if (!sortChart) return
  sortChart.setOption({
    color: ['#5b8ff9', '#61ddaa', '#f6bd16', '#7262fd', '#78d3f8', '#f6903d', '#e8684a'],
    tooltip: { trigger: 'item', formatter: '{b}：{c} 件（{d}%）' },
    legend: {
      orient: 'vertical',
      right: 8,
      top: 'center',
      itemWidth: 10,
      itemHeight: 10,
      textStyle: { color: 'rgba(200, 225, 255, 0.8)', fontSize: 11 },
    },
    series: [
      {
        name: '分拣任务状态',
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['36%', '50%'],
        itemStyle: { borderColor: '#061533', borderWidth: 2 },
        label: { show: false },
        data: sortDist.value.filter((d) => d.value > 0),
      },
    ],
  })
}

async function loadSortDist(beginTime: string, endTime: string): Promise<SortDistItem[]> {
  const results = await Promise.allSettled(
    SORT_STATUS_LIST.map((s) =>
      get<Page<unknown>>('/wms/sort/task/page', {
        number: 1,
        limit: 1,
        status: s.code,
        beginTime,
        endTime,
      }).catch(() => null),
    ),
  )
  return SORT_STATUS_LIST.map((s, i) => {
    const page = val(results[i])
    return { name: s.name, value: page ? Number(page.total) || 0 : 0 }
  })
}

async function loadData() {
  const { beginTime, endTime } = todayRange()
  const results = await Promise.allSettled([
    get<Page<unknown>>('/order/page', { number: 1, limit: 1, beginTime, endTime }).catch(
      () => null,
    ),
    get<Page<unknown>>('/order/page', { number: 1, limit: 1 }).catch(() => null),
    get<Page<unknown>>('/wms/stock-record/page', {
      number: 1,
      limit: 1,
      type: 1,
      beginTime,
      endTime,
    }).catch(() => null),
    get<Page<unknown>>('/wms/stock-record/page', {
      number: 1,
      limit: 1,
      type: 2,
      beginTime,
      endTime,
    }).catch(() => null),
    get<EnvNodeItem[]>('/iot/env/latest').catch(() => null),
    get<Page<unknown>>('/iot/alarm/page', { number: 1, limit: 1, status: 0 }).catch(() => null),
    get<Page<AlarmItem>>('/iot/alarm/page', { number: 1, limit: 8 }).catch(() => null),
    get<WorkOrderStats>('/work/order/stats').catch(() => null),
    loadSortDist(beginTime, endTime),
  ])
  const [
    todayOrderRes,
    totalOrderRes,
    inboundRes,
    outboundRes,
    envRes,
    unhandledRes,
    alarmPageRes,
    statsRes,
    sortRes,
  ] = results

  const todayOrderPage = val(todayOrderRes)
  todayOrder.value = todayOrderPage ? Number(todayOrderPage.total) || 0 : null

  const totalOrderPage = val(totalOrderRes)
  totalOrder.value = totalOrderPage ? Number(totalOrderPage.total) || 0 : null

  const inboundPage = val(inboundRes)
  todayInbound.value = inboundPage ? Number(inboundPage.total) || 0 : null

  const outboundPage = val(outboundRes)
  todayOutbound.value = outboundPage ? Number(outboundPage.total) || 0 : null

  const envList = val(envRes) ?? []
  temperature.value = avgOf(envList, 'temperature')
  humidity.value = avgOf(envList, 'humidity')

  const unhandledPage = val(unhandledRes)
  unhandledAlarm.value = unhandledPage ? Number(unhandledPage.total) || 0 : null

  const alarmPage = val(alarmPageRes)
  alarmList.value = alarmPage?.records ?? []

  const statsData = val(statsRes)
  abnormalWorkOrder.value = statsData
    ? Object.entries(statsData.statusCount ?? {})
        .filter(([status]) => !CLOSED_WORK_STATUS.includes(status))
        .reduce((sum, [, count]) => sum + (Number(count) || 0), 0)
    : null

  sortDist.value = val(sortRes) ?? []

  renderGauge()
  renderSortChart()
}

function handleResize() {
  gaugeChart?.resize()
  sortChart?.resize()
}

function exitScreen() {
  router.push('/')
}

onMounted(() => {
  tickClock()
  clockTimer = window.setInterval(tickClock, 1000)
  loadData()
  dataTimer = window.setInterval(loadData, 10000)
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.clearInterval(clockTimer)
  window.clearInterval(dataTimer)
  window.removeEventListener('resize', handleResize)
  gaugeChart?.dispose()
  gaugeChart = null
  sortChart?.dispose()
  sortChart = null
})
</script>

<template>
  <div class="screen">
    <header class="screen-header">
      <div class="header-side">
        <span class="clock">{{ clock }}</span>
      </div>
      <h1 class="screen-title">极运智能物流平台数据大屏</h1>
      <div class="header-side right">
        <button class="exit-btn" @click="exitScreen">退出大屏</button>
      </div>
    </header>

    <main class="screen-body">
      <section class="col">
        <div class="panel">
          <div class="panel-title">今日订单量</div>
          <div class="big-num cyan">{{ fmt(todayOrder) }}</div>
          <div class="sub-text">当日新增客户订单（笔）</div>
        </div>
        <div class="panel">
          <div class="panel-title">订单总数</div>
          <div class="big-num blue">{{ fmt(totalOrder) }}</div>
          <div class="sub-text">平台累计订单（笔）</div>
        </div>
        <div class="panel">
          <div class="panel-title">今日入库量</div>
          <div class="big-num green">{{ fmt(todayInbound) }}</div>
          <div class="sub-text">当日入库流水（笔）</div>
        </div>
        <div class="panel">
          <div class="panel-title">今日出库量</div>
          <div class="big-num purple">{{ fmt(todayOutbound) }}</div>
          <div class="sub-text">当日出库流水（笔）</div>
        </div>
      </section>

      <section class="col">
        <div class="panel">
          <div class="panel-title">仓库温湿度实时仪表盘</div>
          <div ref="gaugeRef" class="chart"></div>
        </div>
        <div class="panel">
          <div class="panel-title">今日分拣任务状态分布</div>
          <div class="chart-wrap">
            <div ref="sortChartRef" class="chart"></div>
            <div v-if="!hasSortData" class="chart-empty">暂无分拣任务数据</div>
          </div>
        </div>
      </section>

      <section class="col">
        <div class="panel">
          <div class="panel-title">未处理告警</div>
          <div class="big-num red">{{ fmt(unhandledAlarm) }}</div>
          <div class="sub-text">物联网实时告警（条）</div>
        </div>
        <div class="panel">
          <div class="panel-title">异常工单数</div>
          <div class="big-num orange">{{ fmt(abnormalWorkOrder) }}</div>
          <div class="sub-text">未完结工单（待分配/待处理/处理中/待复核/已驳回）</div>
        </div>
        <div class="panel list-panel">
          <div class="panel-title">最新告警动态</div>
          <div class="alarm-scroll">
            <ul :class="{ scrolling }">
              <li v-for="(alarm, index) in scrollList" :key="`${alarm.id}-${index}`">
                <span
                  class="level"
                  :style="{ color: levelColor(alarm.alarmLevel), borderColor: levelColor(alarm.alarmLevel) }"
                >
                  {{ alarm.alarmLevelDesc || '告警' }}
                </span>
                <span class="content">{{ alarm.alarmContent || '--' }}</span>
                <span class="time">{{ shortTime(alarm.createTime) }}</span>
              </li>
            </ul>
            <div v-if="!alarmList.length" class="list-empty">暂无告警记录</div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<style scoped>
.screen {
  position: relative;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  color: #d5e7ff;
  background:
    radial-gradient(ellipse at 50% -10%, rgba(30, 100, 220, 0.35) 0%, rgba(6, 21, 51, 0) 55%),
    linear-gradient(180deg, #061533 0%, #030c21 60%, #020817 100%);
}

.screen::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(rgba(64, 158, 255, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(64, 158, 255, 0.05) 1px, transparent 1px);
  background-size: 42px 42px;
}

.screen-header {
  position: relative;
  height: 76px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background: linear-gradient(180deg, rgba(20, 60, 140, 0.35), rgba(6, 21, 51, 0));
  border-bottom: 1px solid rgba(64, 158, 255, 0.25);
  box-shadow: 0 2px 16px rgba(30, 120, 255, 0.15);
}

.screen-title {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  margin: 0;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 8px;
  white-space: nowrap;
  background: linear-gradient(180deg, #f0f8ff 20%, #57a9ff 90%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  filter: drop-shadow(0 0 12px rgba(64, 158, 255, 0.55));
}

.header-side {
  display: flex;
  align-items: center;
  min-width: 260px;
  z-index: 1;
}

.header-side.right {
  justify-content: flex-end;
}

.clock {
  font-size: 15px;
  color: #9cc4ff;
  letter-spacing: 1px;
  font-family: Consolas, 'Courier New', monospace;
}

.exit-btn {
  padding: 7px 18px;
  font-size: 13px;
  color: #9cc4ff;
  background: rgba(64, 158, 255, 0.1);
  border: 1px solid rgba(64, 158, 255, 0.5);
  border-radius: 4px;
  cursor: pointer;
  letter-spacing: 2px;
  transition: all 0.2s;
}

.exit-btn:hover {
  color: #fff;
  background: rgba(64, 158, 255, 0.3);
  box-shadow: 0 0 12px rgba(64, 158, 255, 0.6);
}

.screen-body {
  position: relative;
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1fr 1.35fr 1fr;
  gap: 14px;
  padding: 14px 20px 20px;
}

.col {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 0;
}

.panel {
  position: relative;
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 12px 16px;
  background: rgba(8, 27, 62, 0.55);
  border: 1px solid rgba(64, 158, 255, 0.28);
  border-radius: 4px;
  box-shadow:
    inset 0 0 18px rgba(30, 120, 255, 0.12),
    0 0 10px rgba(30, 120, 255, 0.1);
}

.panel::before,
.panel::after {
  content: '';
  position: absolute;
  width: 14px;
  height: 14px;
  border-color: #3fa9ff;
  border-style: solid;
  pointer-events: none;
}

.panel::before {
  top: -1px;
  left: -1px;
  border-width: 2px 0 0 2px;
}

.panel::after {
  bottom: -1px;
  right: -1px;
  border-width: 0 2px 2px 0;
}

.panel-title {
  flex-shrink: 0;
  font-size: 14px;
  letter-spacing: 2px;
  color: #9cc4ff;
  padding-left: 10px;
  border-left: 3px solid #3fa9ff;
  margin-bottom: 8px;
}

.big-num {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 44px;
  font-weight: 700;
  font-family: 'Bahnschrift', 'DIN Alternate', Consolas, sans-serif;
  letter-spacing: 2px;
}

.big-num.cyan {
  color: #36cfc9;
  text-shadow: 0 0 18px rgba(54, 207, 201, 0.65);
}

.big-num.blue {
  color: #5b8ff9;
  text-shadow: 0 0 18px rgba(91, 143, 249, 0.65);
}

.big-num.green {
  color: #61ddaa;
  text-shadow: 0 0 18px rgba(97, 221, 170, 0.65);
}

.big-num.purple {
  color: #b37feb;
  text-shadow: 0 0 18px rgba(179, 127, 235, 0.65);
}

.big-num.red {
  color: #ff4d4f;
  text-shadow: 0 0 18px rgba(255, 77, 79, 0.7);
}

.big-num.orange {
  color: #faad14;
  text-shadow: 0 0 18px rgba(250, 173, 20, 0.65);
}

.sub-text {
  flex-shrink: 0;
  text-align: center;
  font-size: 12px;
  color: rgba(156, 196, 255, 0.55);
  padding-bottom: 4px;
}

.chart {
  flex: 1;
  min-height: 0;
  width: 100%;
}

.chart-wrap {
  position: relative;
  flex: 1;
  min-height: 0;
  display: flex;
}

.chart-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: rgba(156, 196, 255, 0.5);
  letter-spacing: 2px;
}

.list-panel {
  flex: 1.6;
}

.alarm-scroll {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.alarm-scroll ul {
  list-style: none;
  margin: 0;
  padding: 0;
}

.alarm-scroll ul.scrolling {
  animation: scroll-up 20s linear infinite;
}

.alarm-scroll:hover ul.scrolling {
  animation-play-state: paused;
}

@keyframes scroll-up {
  0% {
    transform: translateY(0);
  }
  100% {
    transform: translateY(-50%);
  }
}

.alarm-scroll li {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 2px;
  border-bottom: 1px dashed rgba(64, 158, 255, 0.18);
  font-size: 12px;
}

.alarm-scroll .level {
  flex-shrink: 0;
  padding: 1px 7px;
  border: 1px solid;
  border-radius: 3px;
  font-size: 11px;
}

.alarm-scroll .content {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #d5e7ff;
}

.alarm-scroll .time {
  flex-shrink: 0;
  color: rgba(156, 196, 255, 0.55);
  font-family: Consolas, monospace;
}

.list-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: rgba(156, 196, 255, 0.5);
  letter-spacing: 2px;
}

@media (max-width: 1200px) {
  .screen-body {
    display: flex;
    flex-direction: column;
    overflow-y: auto;
  }

  .col {
    flex: none;
    min-height: 0;
  }

  .panel {
    flex: none;
  }

  .chart,
  .chart-wrap {
    flex: none;
    height: 280px;
  }

  .alarm-scroll {
    flex: none;
    height: 240px;
  }
}
</style>
