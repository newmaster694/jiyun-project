<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import {
  getAlerts,
  getRanking,
  getTrend,
  metricLabel,
  type PerformanceAlertVO,
  type PerformanceRankVO,
} from '@/api/performance'

function todayStr(): string {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const date = ref(todayStr())
const rankLoading = ref(false)
const alertLoading = ref(false)
const trendLoading = ref(false)
const ranking = ref<PerformanceRankVO[]>([])
const alerts = ref<PerformanceAlertVO[]>([])
const trendUserId = ref<string | null>(null)

const chartRef = ref<HTMLDivElement>()
let chart: echarts.ECharts | null = null

function resizeChart() {
  chart?.resize()
}

async function loadRanking() {
  rankLoading.value = true
  try {
    ranking.value = await getRanking(date.value, 10)
    const exists = ranking.value.some((item) => String(item.userId) === String(trendUserId.value))
    if (!exists) {
      trendUserId.value = ranking.value.length > 0 ? String(ranking.value[0].userId) : null
    }
    await loadTrend()
  } finally {
    rankLoading.value = false
  }
}

async function loadAlerts() {
  alertLoading.value = true
  try {
    alerts.value = await getAlerts(date.value)
  } finally {
    alertLoading.value = false
  }
}

async function loadTrend() {
  if (!chart || !trendUserId.value) {
    chart?.clear()
    return
  }
  trendLoading.value = true
  try {
    const rows = await getTrend(trendUserId.value)
    chart.setOption(
      {
        tooltip: { trigger: 'axis' },
        legend: { data: ['绩效得分', '拣货量', '分拣量', '入库操作量', '分拣准确率(%)'] },
        grid: { left: 50, right: 60, top: 40, bottom: 30 },
        xAxis: { type: 'category', data: rows.map((item) => item.statDate) },
        yAxis: [
          { type: 'value', name: '数量' },
          { type: 'value', name: '得分/准确率' },
        ],
        series: [
          { name: '绩效得分', type: 'line', smooth: true, yAxisIndex: 1, data: rows.map((item) => item.score) },
          { name: '拣货量', type: 'line', smooth: true, data: rows.map((item) => item.pickCount) },
          { name: '分拣量', type: 'line', smooth: true, data: rows.map((item) => item.sortCount) },
          { name: '入库操作量', type: 'line', smooth: true, data: rows.map((item) => item.inboundCount) },
          { name: '分拣准确率(%)', type: 'line', smooth: true, yAxisIndex: 1, data: rows.map((item) => item.sortAccuracy) },
        ],
      },
      true,
    )
  } finally {
    trendLoading.value = false
  }
}

function onDateChange() {
  loadRanking()
  loadAlerts()
}

const MEDAL_COLORS = ['#d4af37', '#a8a8a8', '#b87333']

onMounted(() => {
  chart = echarts.init(chartRef.value!)
  window.addEventListener('resize', resizeChart)
  loadRanking()
  loadAlerts()
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeChart)
  chart?.dispose()
  chart = null
})
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline>
        <el-form-item label="统计日期">
          <el-date-picker v-model="date" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" :clearable="false" @change="onDateChange" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Refresh" @click="onDateChange">刷新</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="12">
      <el-col :span="14">
        <el-card shadow="never">
          <div class="table-toolbar">
            <span class="title">绩效排行榜（TOP 10）</span>
          </div>
          <el-table v-loading="rankLoading" :data="ranking" stripe>
            <el-table-column label="排名" width="70" align="center">
              <template #default="{ $index }">
                <el-icon v-if="$index < 3" :size="20" :color="MEDAL_COLORS[$index]"><Medal /></el-icon>
                <span v-else>{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="用户" min-width="100">
              <template #default="{ row }">用户 {{ row.userId }}</template>
            </el-table-column>
            <el-table-column prop="pickCount" label="拣货量" width="80" align="center" />
            <el-table-column prop="sortCount" label="分拣量" width="80" align="center" />
            <el-table-column prop="sortCorrect" label="分拣正确数" width="95" align="center" />
            <el-table-column prop="inboundCount" label="入库量" width="80" align="center" />
            <el-table-column prop="sortAccuracy" label="准确率(%)" width="95" align="center" />
            <el-table-column label="综合得分" width="95" align="center">
              <template #default="{ row }">
                <span class="score-text">{{ row.score ?? '-' }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="never">
          <div class="table-toolbar">
            <span class="title">绩效预警</span>
          </div>
          <el-table v-loading="alertLoading" :data="alerts" stripe :row-class-name="() => 'alert-row'">
            <el-table-column label="用户" min-width="100">
              <template #default="{ row }">用户 {{ row.userId }}</template>
            </el-table-column>
            <el-table-column label="预警指标" min-width="110">
              <template #default="{ row }">{{ metricLabel(row.metric) }}</template>
            </el-table-column>
            <el-table-column label="当前值" width="90" align="center">
              <template #default="{ row }">
                <span class="alert-value">{{ row.value }}</span>
              </template>
            </el-table-column>
            <el-table-column label="预警线" width="90" align="center">
              <template #default="{ row }">
                <span class="alert-warn">{{ row.warnValue }}</span>
              </template>
            </el-table-column>
            <template #empty>
              <el-empty description="当日暂无绩效预警" :image-size="60" />
            </template>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-top: 12px">
      <div class="table-toolbar">
        <span class="title">个人绩效趋势（近 30 天）</span>
        <el-select v-model="trendUserId" placeholder="选择用户" filterable style="width: 200px" @change="loadTrend">
          <el-option v-for="item in ranking" :key="item.userId" :label="`用户 ${item.userId}`" :value="String(item.userId)" />
        </el-select>
      </div>
      <div v-loading="trendLoading" ref="chartRef" class="chart-box"></div>
    </el-card>
  </div>
</template>

<style scoped>
.chart-box {
  height: 340px;
}

.score-text {
  font-weight: 700;
  color: #409eff;
}

.alert-value {
  color: #f56c6c;
  font-weight: 700;
}

.alert-warn {
  color: #e6a23c;
}

:deep(.el-table .alert-row) {
  color: #f56c6c;
}
</style>
