<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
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
import { getDevice, getDevicePage, type IotDevice } from '@/api/iot'
import { getParcelBrief, getParcelPage, type ParcelBrief, type ParcelVO } from '@/api/order'
import { getUserBrief, type UserOption } from '@/api/system'
import { ROLE_CODES as R } from '@/utils/roles'
/** iot_device.device_type：3 = 分拣执行 */
const SORT_DEVICE_TYPE = 3
/** 选择器只用到 id 与包裹编号，补选项时无需构造完整 ParcelVO */
type ParcelOption = Pick<ParcelVO, 'id' | 'parcelNo'>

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

/** 分拣设备一次拉 100 条，页面只让选不让填主键 */
const sortDevices = ref<IotDevice[]>([])
/** 不在这 100 条里的设备 id 单独补查后缓存，null 表示设备已经不存在了 */
const deviceCache = reactive<Record<string, IotDevice | null>>({})
/** 介入人姓名按当前页出现过的 id 批量取一次并缓存 */
const userCache = reactive<Record<string, UserOption>>({})

onMounted(async () => {
  sortDevices.value = await getDevicePage({ deviceType: SORT_DEVICE_TYPE, number: 1, limit: 100 }).then(
    (res) => res.records,
    () => [],
  )
})

function deviceLabel(id?: string | null) {
  if (!id) {
    return '-'
  }
  const device = sortDevices.value.find((item) => item.id === id) ?? deviceCache[id] ?? undefined
  return device ? `${device.deviceName}（${device.deviceCode}）` : id
}

/** 已选中但没加载到列表里的设备要补进选项，否则选择器只显示主键 */
function deviceOptionsFor(selectedId?: string) {
  const options = sortDevices.value.map((item) => ({
    id: item.id,
    label: `${item.deviceName}（${item.deviceCode}）`,
  }))
  if (selectedId && !options.some((item) => item.id === selectedId)) {
    options.unshift({ id: selectedId, label: deviceLabel(selectedId) })
  }
  return options
}

async function resolveDevices(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter(
    (id) => !(id in deviceCache) && !sortDevices.value.some((item) => item.id === id),
  )
  await Promise.all(
    pending.map((id) =>
      getDevice(id).then(
        (device) => {
          deviceCache[id] = device
        },
        () => {
          deviceCache[id] = null
        },
      ),
    ),
  )
}

async function resolveUsers(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in userCache))
  if (pending.length === 0) {
    return
  }

  const list = await getUserBrief(pending).catch(() => [])
  list.forEach((user) => {
    userCache[user.id] = user
  })
  // 查不到的（账号已注销）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    userCache[id] ??= { id, username: '' }
  })
}

function userName(id?: string | null) {
  if (!id) {
    return '-'
  }
  const user = userCache[id]
  return (user && (user.realName || user.username)) || id
}

/**
 * 分拣任务表只存 parcelId 主键，包裹编号要回订单库批量取。
 * 按当前页出现过的 id 解析一次并缓存，避免逐行请求。
 */
const parcelCache = reactive<Record<string, ParcelBrief>>({})

async function resolveParcels(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in parcelCache))
  if (pending.length === 0) {
    return
  }

  const list = await getParcelBrief(pending).catch(() => [])
  list.forEach((parcel) => {
    parcelCache[parcel.id] = parcel
  })
  // 查不到的（越权或已删）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    parcelCache[id] ??= { id, parcelNo: '' }
  })
}

function parcelNo(id?: string | null) {
  if (!id) {
    return '-'
  }
  return parcelCache[id]?.parcelNo || id
}

/** 包裹可能上千，选择器走包裹编号远程搜索而不是把名册全拉下来 */
const parcelOptions = ref<ParcelOption[]>([])
const parcelLoading = ref(false)

function searchParcels(keyword: string) {
  parcelLoading.value = true
  getParcelPage({ number: 1, limit: 50, parcelNo: keyword || undefined })
    .then((page) => {
      parcelOptions.value = page.records
    })
    .catch(() => {
      parcelOptions.value = []
    })
    .finally(() => {
      parcelLoading.value = false
    })
}

/** 已选中但不在搜索结果里的包裹要补进选项，否则选择器只显示主键 */
function parcelOptionsFor(selectedId?: string | null) {
  const cached = selectedId ? parcelCache[selectedId] : undefined
  if (!cached || !cached.parcelNo || parcelOptions.value.some((item) => item.id === cached.id)) {
    return parcelOptions.value
  }
  return [{ id: cached.id, parcelNo: cached.parcelNo }, ...parcelOptions.value]
}

const createVisible = ref(false)
const createSubmitting = ref(false)
const createFormRef = ref<FormInstance>()

const createForm = reactive<SortTaskCreateDTO>({
  parcelId: '',
  deviceId: '',
  channelNo: undefined,
})

const createRules: FormRules<SortTaskCreateDTO> = {
  parcelId: [{ required: true, message: '请选择包裹', trigger: 'change' }],
  deviceId: [{ required: true, message: '请选择分拣设备', trigger: 'change' }],
  channelNo: [{ required: true, message: '请选择目标通道号', trigger: 'change' }],
}

function openCreate() {
  Object.assign(createForm, { parcelId: '', deviceId: '', channelNo: undefined })
  searchParcels('')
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

/** 当前页出现过的设备、介入人与包裹 id 批量解析并缓存，避免逐行请求 */
watch(
  records,
  (rows) => {
    resolveDevices(rows.map((row) => row.deviceId))
    resolveUsers(rows.map((row) => row.interveneUserId))
    resolveParcels(rows.map((row) => row.parcelId))
  },
  { immediate: true },
)
watch(
  detail,
  (value) => {
    resolveUsers([value?.interveneUserId])
    resolveParcels([value?.parcelId])
  },
)
watch([() => query.deviceId, () => createForm.deviceId], ([queryId, bindId]) => resolveDevices([queryId, bindId]))
watch(
  [() => query.parcelId, () => createForm.parcelId],
  ([queryId, bindId]) => resolveParcels([queryId, bindId]),
)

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
        <el-form-item label="包裹">
          <el-select
            v-model="query.parcelId"
            placeholder="搜索包裹编号"
            filterable
            remote
            clearable
            :remote-method="searchParcels"
            :loading="parcelLoading"
            style="width: 200px"
          >
            <el-option
              v-for="item in parcelOptionsFor(query.parcelId)"
              :key="item.id"
              :label="item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="分拣设备">
          <el-select v-model="query.deviceId" placeholder="全部" filterable clearable style="width: 220px">
            <el-option v-for="item in deviceOptionsFor(query.deviceId)" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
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
        <el-table-column label="包裹" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ parcelNo(row.parcelId) }}</template>
        </el-table-column>
        <el-table-column label="设备" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceLabel(row.deviceId) }}</template>
        </el-table-column>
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
        <el-form-item label="包裹" prop="parcelId">
          <el-select
            v-model="createForm.parcelId"
            placeholder="搜索包裹编号"
            filterable
            remote
            clearable
            :remote-method="searchParcels"
            :loading="parcelLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in parcelOptionsFor(createForm.parcelId)"
              :key="item.id"
              :label="item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="分拣设备" prop="deviceId">
          <el-select v-model="createForm.deviceId" placeholder="请选择分拣设备" filterable clearable style="width: 100%">
            <el-option
              v-for="item in deviceOptionsFor(createForm.deviceId)"
              :key="item.id"
              :label="item.label"
              :value="item.id"
            />
          </el-select>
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
        <el-descriptions-item label="包裹">{{ parcelNo(handleCurrent.parcelId) }}</el-descriptions-item>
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
        <el-descriptions-item label="包裹">{{ parcelNo(detail?.parcelId) }}</el-descriptions-item>
        <el-descriptions-item label="设备">{{ deviceLabel(detail?.deviceId) }}</el-descriptions-item>
        <el-descriptions-item label="通道号">{{ detail?.channelNo ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="通道名称">{{ detail?.channelName ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag v-if="detail" :type="SORT_TASK_STATUS_TAG_TYPES[detail.status as SortTaskStatus]">
            {{ detail.statusDesc ?? SORT_TASK_STATUS_LABELS[detail.status as SortTaskStatus] }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="介入人">{{ userName(detail?.interveneUserId) }}</el-descriptions-item>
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
