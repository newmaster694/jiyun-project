<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  channelLabel,
  getMyNotifyPage,
  markAllNotifyRead,
  markNotifyRead,
  type AlarmNotify,
  type QueryNotifyDTO,
} from '@/api/iot'

const { loading, records, total, query, load, search, reset } = usePage<AlarmNotify, QueryNotifyDTO>(getMyNotifyPage, {
  readFlag: null,
})

const SEND_STATUS_MAP: Record<number, { label: string; tag: 'primary' | 'success' | 'info' | 'warning' | 'danger' }> = {
  0: { label: '待发送', tag: 'info' },
  1: { label: '发送成功', tag: 'success' },
  2: { label: '发送失败', tag: 'danger' },
}

function rowClass({ row }: { row: AlarmNotify }): string {
  return row.readFlag === 0 ? 'unread-row' : ''
}

async function markRead(row: AlarmNotify) {
  await markNotifyRead(row.id)
  ElMessage.success('已标记为已读')
  load()
}

async function markAll() {
  await ElMessageBox.confirm('确认将全部未读站内信标记为已读吗？', '提示', { type: 'warning' })
  await markAllNotifyRead()
  ElMessage.success('操作成功')
  load()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent="search">
        <el-form-item label="读取状态">
          <el-select v-model="query.readFlag" placeholder="全部" clearable style="width: 120px">
            <el-option label="未读" :value="0" />
            <el-option label="已读" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search">查询</el-button>
          <el-button icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">我的站内信</span>
        <el-button type="primary" icon="Check" @click="markAll">全部已读</el-button>
      </div>
      <el-table v-loading="loading" :data="records" stripe :row-class-name="rowClass">
        <el-table-column label="读取状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.readFlag === 0 ? 'danger' : 'info'">{{ row.readFlag === 0 ? '未读' : '已读' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
        <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
        <el-table-column label="通知渠道" width="100" align="center">
          <template #default="{ row }">{{ channelLabel(row.channel) }}</template>
        </el-table-column>
        <el-table-column label="发送状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="SEND_STATUS_MAP[row.sendStatus]?.tag ?? 'info'">{{ SEND_STATUS_MAP[row.sendStatus]?.label ?? '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="通知时间" width="165" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.readFlag === 0" link type="primary" @click="markRead(row)">标记已读</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>
  </div>
</template>

<style scoped>
:deep(.el-table .unread-row td.el-table__cell) {
  background-color: #fef0f0;
}

:deep(.el-table .unread-row) {
  font-weight: 600;
}
</style>
