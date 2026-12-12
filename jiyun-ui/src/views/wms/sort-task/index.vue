<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  cancelSortTask,
  createSortTask,
  getSortTaskDetails,
  getSortTaskPage,
  interveneSortTask,
  issueSortTask,
  SORT_TASK_STATUS,
  SORT_TASK_STATUS_LABELS,
  SORT_TASK_STATUS_TAG_TYPES,
  type QuerySortTaskDTO,
  type SortTaskCreateDTO,
  type SortTaskStatus,
  type SortTaskVO,
} from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<SortTaskVO, QuerySortTaskDTO>(
  getSortTaskPage,
  {
    taskNo: '',
    parcelId: undefined,
    deviceId: undefined,
    status: undefined,
    beginTime: undefined,
    endTime: undefined,
  },
)

const createVisible = ref(false)
const createSubmitting = ref(false)
const createFormRef = ref<FormInstance>()

const createForm = reactive<SortTaskCreateDTO>({
  parcelId: '',
  deviceId: '',
  channelNo: undefined,
})

const createRules: FormRules<SortTaskCreateDTO> = {
  parcelId: [{ required: true, message: '请输入包裹ID', trigger: 'blur' }],
  deviceId: [{ required: true, message: '请输入分拣设备ID', trigger: 'blur' }],
  channelNo: [{ required: true, message: '请选择目标通道号', trigger: 'change' }],
}

function openCreate() {
  Object.assign(createForm, { parcelId: '', deviceId: '', channelNo: undefined })
  createVisible.value = true
  createFormRef.value?.clearValidate()
}

async function handleCreateSubmit() {
  const valid = await createFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  createSubmitting.value = true
  try {
    await createSortTask({
      parcelId: createForm.parcelId,
      deviceId: createForm.deviceId,
      channelNo: createForm.channelNo,
    })
    ElMessage.success('创建成功')
    createVisible.value = false
    load()
  } finally {
    createSubmitting.value = false
  }
}

async function handleIssue(row: SortTaskVO) {
  try {
    await ElMessageBox.confirm(`确认下发分拣任务【${row.taskNo}】到设备吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await issueSortTask({ taskId: row.id })
  ElMessage.success('下发成功')
  load()
}

const handleVisible = ref(false)
const handleSubmitting = ref(false)
const handleMode = ref<'intervene' | 'cancel'>('intervene')
const handleCurrent = ref<SortTaskVO>()
const handleReason = ref('')

const handleTitles: Record<'intervene' | 'cancel', string> = {
  intervene: '人工介入',
  cancel: '取消任务',
}

function openHandle(row: SortTaskVO, mode: 'intervene' | 'cancel') {
  handleCurrent.value = row
  handleMode.value = mode
  handleReason.value = ''
  handleVisible.value = true
}

async function handleTaskSubmit() {
  if (!handleCurrent.value) {
    return
  }
  handleSubmitting.value = true
  try {
    const data = { taskId: handleCurrent.value.id, reason: handleReason.value || undefined }
    if (handleMode.value === 'intervene') {
      await interveneSortTask(data)
      ElMessage.success('人工介入完成')
    } else {
      await cancelSortTask(data)
      ElMessage.success('取消成功')
    }
    handleVisible.value = false
    load()
  } finally {
    handleSubmitting.value = false
  }
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<SortTaskVO>()

async function openDetail(row: SortTaskVO) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getSortTaskDetails(row.id)
  } finally {
    detailLoading.value = false
  }
}

function canIssue(row: SortTaskVO) {
  return row.status === SORT_TASK_STATUS.QUEUED
}

function canIntervene(row: SortTaskVO) {
  return row.status === SORT_TASK_STATUS.JAMMED
}

function canCancel(row: SortTaskVO) {
  return row.status === SORT_TASK_STATUS.QUEUED || row.status === SORT_TASK_STATUS.ISSUED
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card">
      <el-form inline @submit.prevent>
        <el-form-item label="任务编号">
          <el-input v-model="query.taskNo" placeholder="请输入任务编号" clearable @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="包裹ID">
          <el-input v-model="query.parcelId" placeholder="请输入包裹ID" clearable style="width: 170px" />
        </el-form-item>
        <el-form-item label="设备ID">
          <el-input v-model="query.deviceId" placeholder="请输入分拣设备ID" clearable style="width: 170px" />
        </el-form-item>
        <el-form-item label="任务状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option
              v-for="(label, value) in SORT_TASK_STATUS_LABELS"
              :key="value"
              :label="label"
              :value="Number(value)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="query.beginTime"
            type="datetime"
            placeholder="开始时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 190px"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="query.endTime"
            type="datetime"
            placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 190px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search()">查询</el-button>
          <el-button icon="Refresh" @click="reset()">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <div class="table-toolbar">
        <span class="title">分拣任务列表</span>
        <div>
          <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" icon="Plus" @click="openCreate">创建任务</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="taskNo" label="任务编号" min-width="160" show-overflow-tooltip />
        <el-table-column prop="parcelId" label="包裹ID" min-width="150" show-overflow-tooltip />
        <el-table-column prop="deviceId" label="设备ID" min-width="150" show-overflow-tooltip />
        <el-table-column prop="channelNo" label="通道号" width="80" />
        <el-table-column prop="channelName" label="通道名称" min-width="110" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="SORT_TASK_STATUS_TAG_TYPES[row.status as SortTaskStatus]">
              {{ SORT_TASK_STATUS_LABELS[row.status as SortTaskStatus] ?? row.statusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="issuedAt" label="下发时间" width="170" />
        <el-table-column prop="finishedAt" label="完成时间" width="170" />
        <el-table-column prop="failReason" label="失败/卡货原因" min-width="140" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" v-if="canIssue(row)" link type="primary" @click="handleIssue(row)">下发指令</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" v-if="canIntervene(row)" link type="primary" @click="openHandle(row, 'intervene')">
              人工介入
            </el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" v-if="canCancel(row)" link type="primary" @click="openHandle(row, 'cancel')">取消</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="createVisible" title="创建分拣任务" width="480px" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="110px">
        <el-form-item label="包裹ID" prop="parcelId">
          <el-input v-model="createForm.parcelId" placeholder="请输入包裹ID" />
        </el-form-item>
        <el-form-item label="分拣设备ID" prop="deviceId">
          <el-input v-model="createForm.deviceId" placeholder="请输入分拣设备ID" />
        </el-form-item>
        <el-form-item label="目标通道号" prop="channelNo">
          <el-select v-model="createForm.channelNo" placeholder="请选择通道号" style="width: 100%">
            <el-option label="1号通道" :value="1" />
            <el-option label="2号通道" :value="2" />
            <el-option label="3号通道" :value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="createSubmitting" @click="handleCreateSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="handleVisible" :title="handleTitles[handleMode]" width="480px" destroy-on-close>
      <el-descriptions v-if="handleCurrent" :column="1" border class="handle-desc">
        <el-descriptions-item label="任务编号">{{ handleCurrent.taskNo }}</el-descriptions-item>
        <el-descriptions-item label="包裹ID">{{ handleCurrent.parcelId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="当前状态">
          {{ SORT_TASK_STATUS_LABELS[handleCurrent.status as SortTaskStatus] ?? handleCurrent.statusDesc }}
        </el-descriptions-item>
      </el-descriptions>
      <el-form label-width="70px">
        <el-form-item label="说明">
          <el-input
            v-model="handleReason"
            type="textarea"
            :rows="3"
            maxlength="255"
            :placeholder="handleMode === 'intervene' ? '选填，人工介入处理说明' : '选填，取消原因'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible = false">关闭</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="handleSubmitting" @click="handleTaskSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="分拣任务详情" width="680px" destroy-on-close>
      <el-descriptions v-loading="detailLoading" :column="2" border>
        <el-descriptions-item label="任务ID">{{ detail?.id }}</el-descriptions-item>
        <el-descriptions-item label="任务编号">{{ detail?.taskNo }}</el-descriptions-item>
        <el-descriptions-item label="包裹ID">{{ detail?.parcelId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="设备ID">{{ detail?.deviceId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="通道号">{{ detail?.channelNo ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="通道名称">{{ detail?.channelName ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag v-if="detail" :type="SORT_TASK_STATUS_TAG_TYPES[detail.status as SortTaskStatus]">
            {{ detail.statusDesc ?? SORT_TASK_STATUS_LABELS[detail.status as SortTaskStatus] }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="介入人ID">{{ detail?.interveneUserId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="下发主题">{{ detail?.cmdTopic ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="回报主题">{{ detail?.resultTopic ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="下发指令" :span="2">{{ detail?.cmdPayload ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="失败/卡货原因" :span="2">{{ detail?.failReason ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="下发时间">{{ detail?.issuedAt ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="完成时间">{{ detail?.finishedAt ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ detail?.createTime ?? '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.handle-desc {
  margin-bottom: 12px;
}
</style>
