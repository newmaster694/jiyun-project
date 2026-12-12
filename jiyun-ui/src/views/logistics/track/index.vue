<script setup lang="ts">
import { ref, watch } from 'vue'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import { TRACK_NODE_OPTIONS, dictLabel, getTrackByOrder, getTrackByParcel, getTrackPage, type QueryTrackDTO, type TrackVO } from '@/api/logistics'

const { loading, records, total, query, load, search, reset } = usePage<TrackVO, QueryTrackDTO>(getTrackPage, {
  parcelId: undefined,
  orderId: undefined,
  node: undefined,
  beginTime: undefined,
  endTime: undefined,
})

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

function handleReset() {
  dateRange.value = null
  reset()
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
    timelineList.value = queryType.value === 'order' ? await getTrackByOrder(id) : await getTrackByParcel(id)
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
          <el-select v-model="queryType" style="width: 140px">
            <el-option label="按订单ID" value="order" />
            <el-option label="按包裹ID" value="parcel" />
          </el-select>
        </el-form-item>
        <el-form-item :label="queryType === 'order' ? '订单ID' : '包裹ID'">
          <el-input
            v-model="queryId"
            :placeholder="queryType === 'order' ? '请输入订单ID' : '请输入包裹ID'"
            clearable
            style="width: 220px"
            @keyup.enter="loadTimeline"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadTimeline">查询轨迹</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="search-card" shadow="never">
      <div class="table-toolbar">
        <span class="title">
          {{ queryType === 'order' ? '订单' : '包裹' }}轨迹（{{ queryId || '未查询' }}）
        </span>
      </div>
      <div v-loading="timelineLoading">
        <el-empty v-if="!timelineLoaded" description="请输入ID后查询轨迹" />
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
              <el-tag size="small" style="margin-left: 6px">包裹 {{ item.parcelId }}</el-tag>
            </div>
            <div>{{ item.nodeDesc || '-' }}</div>
            <div style="color: #909399; font-size: 12px">
              操作人：{{ item.operatorName || '系统自动' }}　地点：{{ item.locationDesc || '-' }}　仓库：{{
                item.warehouseId ?? '-'
              }}
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-form :model="query" inline style="margin-bottom: 4px" @submit.prevent>
        <el-form-item label="订单ID">
          <el-input v-model="query.orderId" placeholder="请输入订单ID" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="包裹ID">
          <el-input v-model="query.parcelId" placeholder="请输入包裹ID" clearable style="width: 150px" />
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
        <el-table-column prop="parcelId" label="包裹ID" width="90" />
        <el-table-column prop="orderId" label="订单ID" width="90" />
        <el-table-column label="节点" width="110">
          <template #default="{ row }">{{ dictLabel(TRACK_NODE_OPTIONS, row.node) }}</template>
        </el-table-column>
        <el-table-column prop="nodeDesc" label="节点描述" min-width="180" show-overflow-tooltip />
        <el-table-column prop="warehouseId" label="仓库" width="90" />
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
