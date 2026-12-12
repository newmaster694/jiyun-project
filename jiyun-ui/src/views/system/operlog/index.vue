<script setup lang="ts">
import { ref } from 'vue'
import { usePage } from '@/composables/usePage'
import Pagination from '@/components/Pagination.vue'
import { getOperLogPage, type QueryOperLogParams, type SysOperLog } from '@/api/system'

const operTypeMap: Record<string, { label: string; type: 'info' | 'primary' | 'warning' | 'success' | 'danger' }> = {
  CREATE: { label: '新增', type: 'success' },
  UPDATE: { label: '修改', type: 'primary' },
  DELETE: { label: '删除', type: 'danger' },
  LOGIN: { label: '登录', type: 'warning' },
  LOGOUT: { label: '退出', type: 'info' },
  EXPORT: { label: '导出', type: 'primary' },
  IMPORT: { label: '导入', type: 'primary' },
  OTHER: { label: '其他', type: 'info' },
}

const operTypeOptions = Object.keys(operTypeMap)

const { loading, records, total, query, load, search, reset } = usePage<SysOperLog, QueryOperLogParams>(
  getOperLogPage,
  { username: '', module: '', operType: undefined, status: undefined, beginTime: undefined, endTime: undefined },
)

const timeRange = ref<[string, string] | null>(null)

function handleTimeChange(value: [string, string] | null) {
  query.beginTime = value?.[0]
  query.endTime = value?.[1]
}

function handleReset() {
  timeRange.value = null
  reset()
}

const detailsVisible = ref(false)
const details = ref<SysOperLog>()

function openDetails(row: SysOperLog) {
  details.value = row
  detailsVisible.value = true
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent>
        <el-form-item label="操作人">
          <el-input v-model="query.username" placeholder="请输入操作人登录名" clearable style="width: 170px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="业务模块">
          <el-input v-model="query.module" placeholder="请输入业务模块" clearable style="width: 150px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="操作类型">
          <el-select v-model="query.operType" placeholder="请选择操作类型" clearable style="width: 140px">
            <el-option v-for="item in operTypeOptions" :key="item" :label="operTypeMap[item].label" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="请选择状态" clearable style="width: 120px">
            <el-option label="成功" :value="true" />
            <el-option label="失败" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作时间">
          <el-date-picker
            v-model="timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            @change="handleTimeChange"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="'Search'" @click="search">查询</el-button>
          <el-button :icon="'Refresh'" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">操作日志</span>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="username" label="操作人" min-width="110" />
        <el-table-column prop="module" label="业务模块" min-width="100" />
        <el-table-column label="操作类型" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.operType" :type="operTypeMap[row.operType]?.type ?? 'info'">
              {{ operTypeMap[row.operType]?.label ?? row.operType }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="operContent" label="操作描述" min-width="160" show-overflow-tooltip />
        <el-table-column prop="requestUrl" label="请求URL" min-width="180" show-overflow-tooltip />
        <el-table-column prop="ip" label="操作IP" min-width="120" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status ? 'success' : 'danger'">{{ row.status ? '成功' : '失败' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="操作时间" min-width="160" />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetails(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="detailsVisible" title="日志详情" width="640px">
      <el-descriptions v-if="details" :column="1" border>
        <el-descriptions-item label="操作人">{{ details.username || '-' }}</el-descriptions-item>
        <el-descriptions-item label="业务模块">{{ details.module || '-' }}</el-descriptions-item>
        <el-descriptions-item label="操作类型">
          <el-tag v-if="details.operType" :type="operTypeMap[details.operType]?.type ?? 'info'">
            {{ operTypeMap[details.operType]?.label ?? details.operType }}
          </el-tag>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="操作描述">{{ details.operContent || '-' }}</el-descriptions-item>
        <el-descriptions-item label="请求方法">{{ details.method || '-' }}</el-descriptions-item>
        <el-descriptions-item label="请求URL">{{ details.requestUrl || '-' }}</el-descriptions-item>
        <el-descriptions-item label="请求参数">
          <div class="param-text">{{ details.requestParam || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="操作IP">{{ details.ip || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="details.status ? 'success' : 'danger'">{{ details.status ? '成功' : '失败' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item v-if="details.errorMsg" label="失败原因">
          <div class="param-text">{{ details.errorMsg }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="操作时间">{{ details.createTime || '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailsVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.param-text {
  max-height: 160px;
  overflow: auto;
  word-break: break-all;
  white-space: pre-wrap;
}
</style>
