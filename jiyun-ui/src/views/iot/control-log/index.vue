<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  CONTROL_TYPE_OPTIONS,
  dictLabel,
  dictTag,
  getControlLogPage,
  getDevicePage,
  type IotDevice,
  type IotEnvControlLog,
  type QueryControlLogDTO,
} from '@/api/iot'

const devices = ref<IotDevice[]>([])

onMounted(async () => {
  const res = await getDevicePage({ number: 1, limit: 100 })
  devices.value = res.records
})

function deviceLabel(id: string | null): string {
  const device = devices.value.find((item) => item.id === id)
  return device ? `${device.deviceName}（${device.deviceCode}）` : String(id ?? '-')
}

const timeRange = ref<[string, string] | null>(null)

function onTimeRangeChange(value: [string, string] | null) {
  query.beginTime = value ? value[0] : null
  query.endTime = value ? value[1] : null
}

const { loading, records, total, query, load, search, reset } = usePage<IotEnvControlLog, QueryControlLogDTO>(getControlLogPage, {
  deviceId: null,
  controlType: null,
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
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent="search">
        <el-form-item label="设备">
          <el-select v-model="query.deviceId" placeholder="全部" clearable filterable style="width: 220px">
            <el-option v-for="item in devices" :key="item.id" :label="`${item.deviceName}（${item.deviceCode}）`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="控制动作">
          <el-select v-model="query.controlType" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="item in CONTROL_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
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
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">环境联动控制日志</span>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="id" label="日志ID" width="90" />
        <el-table-column label="设备" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceLabel(row.deviceId) }}</template>
        </el-table-column>
        <el-table-column label="控制动作" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="dictTag(CONTROL_TYPE_OPTIONS, row.controlType)">{{ dictLabel(CONTROL_TYPE_OPTIONS, row.controlType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="triggerReason" label="触发原因" min-width="200" show-overflow-tooltip />
        <el-table-column label="执行结果" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.result ? 'success' : 'danger'">{{ row.result ? '成功' : '失败' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="envDataId" label="环境数据ID" width="110" />
        <el-table-column prop="createTime" label="执行时间" width="165" />
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>
  </div>
</template>
