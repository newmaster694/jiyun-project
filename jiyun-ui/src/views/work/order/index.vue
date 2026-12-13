<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { usePage } from '@/composables/usePage'
import Pagination from '@/components/Pagination.vue'
import { getUserPage, type SysUserItem } from '@/api/system'
import { getParcelPage } from '@/api/order'
import { getDevicePage } from '@/api/iot'
import { getInventoryPage } from '@/api/wms'
import {
  assignWorkOrder,
  closeWorkOrder,
  createWorkOrder,
  getWorkOrderDetails,
  getWorkOrderPage,
  getWorkOrderStats,
  priorityMap,
  processWorkOrder,
  reviewWorkOrder,
  submitWorkOrder,
  woTypeMap,
  workOrderActionMap,
  workOrderStatusMap,
  WORK_ORDER_STATUS,
  type AssignWorkOrderForm,
  type CreateWorkOrderForm,
  type QueryWorkOrderParams,
  type ReviewWorkOrderForm,
  type WorkOrderDetails,
  type WorkOrderItem,
  type WorkOrderStats,
} from '@/api/work'
import { ROLE_CODES as R } from '@/utils/roles'
const woTypeOptions = Object.entries(woTypeMap).map(([value, item]) => ({ value: Number(value), label: item.label }))
const statusOptions = Object.entries(workOrderStatusMap).map(([value, item]) => ({ value: Number(value), label: item.label }))
const priorityOptions = Object.entries(priorityMap).map(([value, item]) => ({ value: Number(value), label: item.label }))

const { loading, records, total, query, load, search, reset } = usePage<WorkOrderItem, QueryWorkOrderParams>(
  getWorkOrderPage,
  { orderNo: '', woType: undefined, status: undefined, priority: undefined, beginTime: undefined, endTime: undefined },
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

const stats = ref<WorkOrderStats>({})

async function loadStats() {
  stats.value = await getWorkOrderStats()
}

const userOptions = ref<SysUserItem[]>([])

async function loadUsers() {
  const page = await getUserPage({ number: 1, limit: 100 })
  userOptions.value = page.records
}

onMounted(() => {
  loadStats()
  loadUsers()
})

function refreshAll() {
  load()
  loadStats()
}

const statusCountEntries = computed(() => Object.entries(stats.value.statusCount ?? {}))
const typeCountEntries = computed(() =>
  Object.entries(stats.value.typeCount ?? {}).map(([key, count]) => ({
    label: woTypeMap[Number(key)]?.label ?? key,
    count,
  })),
)

function canAssign(row: WorkOrderItem) {
  return row.status === WORK_ORDER_STATUS.PENDING_ASSIGN || row.status === WORK_ORDER_STATUS.REJECTED
}

function canProcess(row: WorkOrderItem) {
  return row.status === WORK_ORDER_STATUS.PENDING_PROCESS
}

function canSubmit(row: WorkOrderItem) {
  return row.status === WORK_ORDER_STATUS.PROCESSING
}

function canReview(row: WorkOrderItem) {
  return row.status === WORK_ORDER_STATUS.PENDING_REVIEW
}

function canClose(row: WorkOrderItem) {
  return row.status !== undefined && row.status !== WORK_ORDER_STATUS.CLOSED
}

const createDialogVisible = ref(false)
const createSubmitting = ref(false)
const createFormRef = ref<FormInstance>()

function emptyCreateForm(): CreateWorkOrderForm {
  return {
    woType: undefined,
    title: '',
    content: '',
    priority: undefined,
    assigneeId: undefined,
    deadline: undefined,
    bizType: '',
    bizId: '',
  }
}

const createForm = ref<CreateWorkOrderForm>(emptyCreateForm())

/**
 * 关联业务对象按业务类型换数据源，让人挑而不是手填主键：
 * 填错的 bizId 不会报错，只会让工单指向一个不存在的包裹或设备。
 */
const bizOptions = ref<Array<{ id: string; label: string }>>([])
const bizLoading = ref(false)

async function searchBizIds(keyword: string) {
  const bizType = createForm.value.bizType
  if (!bizType) {
    bizOptions.value = []
    return
  }
  
  bizLoading.value = true
  try {
    if (bizType === 'PARCEL') {
      const page = await getParcelPage({ number: 1, limit: 50, parcelNo: keyword || undefined })
      bizOptions.value = page.records.map((item) => ({
        id: item.id,
        label: item.goodsName ? `${item.parcelNo} · ${item.goodsName}` : item.parcelNo,
      }))
    } else if (bizType === 'DEVICE') {
      const page = await getDevicePage({ number: 1, limit: 50, deviceName: keyword || undefined })
      bizOptions.value = page.records.map((item) => ({ id: item.id, label: `${item.deviceName}（${item.deviceCode}）` }))
    } else if (bizType === 'INVENTORY') {
      const page = await getInventoryPage({ number: 1, limit: 50, skuName: keyword || undefined })
      bizOptions.value = page.records.map((item) => ({ id: item.id, label: `${item.skuName}（${item.skuCode}）` }))
    } else {
      bizOptions.value = []
    }
  } finally {
    bizLoading.value = false
  }
}

function handleBizTypeChange() {
  createForm.value.bizId = ''
  bizOptions.value = []
  if (createForm.value.bizType) {
    searchBizIds('')
  }
}

const createRules = reactive<FormRules<CreateWorkOrderForm>>({
  woType: [{ required: true, message: '请选择工单类型', trigger: 'change' }],
  title: [
    { required: true, message: '请输入工单标题', trigger: 'blur' },
    { max: 200, message: '工单标题最大支持200个字符', trigger: 'blur' },
  ],
  content: [{ max: 1000, message: '异常描述最大支持1000个字符', trigger: 'blur' }],
})

function openCreate() {
  createForm.value = emptyCreateForm()
  createDialogVisible.value = true
}

async function submitCreate() {
  const valid = await createFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  createSubmitting.value = true
  try {
    await createWorkOrder(createForm.value)
    ElMessage.success('创建成功')
    createDialogVisible.value = false
    refreshAll()
  } finally {
    createSubmitting.value = false
  }
}

const assignDialogVisible = ref(false)
const assignSubmitting = ref(false)
const assignFormRef = ref<FormInstance>()
const assignForm = ref<AssignWorkOrderForm>({ woId: '', assigneeId: '', deadline: undefined, remark: '' })
const assignOrderNo = ref('')

const assignRules = reactive<FormRules<AssignWorkOrderForm>>({
  assigneeId: [{ required: true, message: '请选择处理人', trigger: 'change' }],
  remark: [{ max: 500, message: '处理说明最大支持500个字符', trigger: 'blur' }],
})

function openAssign(row: WorkOrderItem) {
  assignOrderNo.value = row.orderNo ?? ''
  assignForm.value = { woId: row.id, assigneeId: '', deadline: undefined, remark: '' }
  assignDialogVisible.value = true
}

async function submitAssign() {
  const valid = await assignFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  assignSubmitting.value = true
  try {
    await assignWorkOrder(assignForm.value)
    ElMessage.success('分配成功')
    assignDialogVisible.value = false
    refreshAll()
  } finally {
    assignSubmitting.value = false
  }
}

const reviewDialogVisible = ref(false)
const reviewSubmitting = ref(false)
const reviewFormRef = ref<FormInstance>()
const reviewForm = ref<ReviewWorkOrderForm>({ woId: '', pass: true, reviewRemark: '' })
const reviewOrderNo = ref('')

const reviewRules = reactive<FormRules<ReviewWorkOrderForm>>({
  pass: [{ required: true, message: '请选择复核结论', trigger: 'change' }],
  reviewRemark: [{ max: 255, message: '复核意见最大支持255个字符', trigger: 'blur' }],
})

function openReview(row: WorkOrderItem) {
  reviewOrderNo.value = row.orderNo ?? ''
  reviewForm.value = { woId: row.id, pass: true, reviewRemark: '' }
  reviewDialogVisible.value = true
}

async function submitReview() {
  const valid = await reviewFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  reviewSubmitting.value = true
  try {
    await reviewWorkOrder(reviewForm.value)
    ElMessage.success('复核完成')
    reviewDialogVisible.value = false
    refreshAll()
  } finally {
    reviewSubmitting.value = false
  }
}

async function handleProcess(row: WorkOrderItem) {
  const ok = await ElMessageBox.confirm(`确定开始处理工单「${row.orderNo}」吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await processWorkOrder({ woId: row.id })
  ElMessage.success('操作成功')
  refreshAll()
}

async function handleSubmit(row: WorkOrderItem) {
  const ok = await ElMessageBox.confirm(`确定将工单「${row.orderNo}」提交复核吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await submitWorkOrder({ woId: row.id })
  ElMessage.success('提交成功')
  refreshAll()
}

async function handleClose(row: WorkOrderItem) {
  const ok = await ElMessageBox.confirm(`确定关闭工单「${row.orderNo}」吗？关闭后不可再流转。`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await closeWorkOrder({ woId: row.id })
  ElMessage.success('关闭成功')
  refreshAll()
}

const drawerVisible = ref(false)
const details = ref<WorkOrderDetails>()

async function openDetails(row: WorkOrderItem) {
  details.value = await getWorkOrderDetails(row.id)
  drawerVisible.value = true
}

function flowActionLabel(action?: string) {
  if (!action) {
    return '-'
  }
  return workOrderActionMap[action] ?? action
}

function flowStatusDesc(status?: number) {
  if (status === undefined || status === null) {
    return ''
  }
  return workOrderStatusMap[status]?.label ?? String(status)
}

function userLabel(id?: string) {
  if (!id) {
    return '-'
  }
  return userOptions.value.find((user) => user.id === id)?.realName || userOptions.value.find((user) => user.id === id)?.username || id
}
</script>

<template>
  <div class="page-container">
    <el-row :gutter="12" class="stats-row">
      <el-col :span="6">
        <el-card shadow="never">
          <el-statistic title="工单总量" :value="stats.total ?? 0" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never">
          <el-statistic title="平均处理时长（小时）" :value="stats.avgHandleHours ?? 0" :precision="1" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never">
          <div class="stats-title">状态分布</div>
          <div class="stats-tags">
            <el-tag v-for="[label, count] in statusCountEntries" :key="label" class="stats-tag" type="info">
              {{ label }}：{{ count }}
            </el-tag>
            <span v-if="statusCountEntries.length === 0">暂无数据</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never">
          <div class="stats-title">类型分布</div>
          <div class="stats-tags">
            <el-tag v-for="item in typeCountEntries" :key="item.label" class="stats-tag" type="warning">
              {{ item.label }}：{{ item.count }}
            </el-tag>
            <span v-if="typeCountEntries.length === 0">暂无数据</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent>
        <el-form-item label="工单编号">
          <el-input v-model="query.orderNo" placeholder="请输入工单编号" clearable style="width: 170px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="工单类型">
          <el-select v-model="query.woType" placeholder="请选择类型" clearable style="width: 130px">
            <el-option v-for="item in woTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="请选择状态" clearable style="width: 130px">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="query.priority" placeholder="请选择优先级" clearable style="width: 120px">
            <el-option v-for="item in priorityOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建时间">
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
        <span class="title">工单列表</span>
        <div>
          <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER]" type="primary" :icon="'Plus'" @click="openCreate">手动创建工单</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="orderNo" label="工单编号" min-width="160" />
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.woType" :type="woTypeMap[row.woType]?.type ?? 'info'">
              {{ woTypeMap[row.woType]?.label ?? row.woType }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.priority" :type="priorityMap[row.priority]?.type ?? 'info'">
              {{ priorityMap[row.priority]?.label ?? row.priority }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="workOrderStatusMap[row.status]?.type ?? 'info'">
              {{ row.statusDesc || workOrderStatusMap[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="assigneeName" label="处理人" min-width="100">
          <template #default="{ row }">{{ row.assigneeName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="creatorName" label="创建人" min-width="100">
          <template #default="{ row }">{{ row.creatorName || '系统' }}</template>
        </el-table-column>
        <el-table-column prop="deadline" label="处理时限" min-width="160">
          <template #default="{ row }">{{ row.deadline || '-' }}</template>
        </el-table-column>
        <el-table-column prop="createAt" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetails(row)">详情</el-button>
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" v-if="canAssign(row)" link type="primary" @click="openAssign(row)">分配</el-button>
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER, R.DEVICE_OPS]" v-if="canProcess(row)" link type="primary" @click="handleProcess(row)">开始处理</el-button>
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER, R.DEVICE_OPS]" v-if="canSubmit(row)" link type="primary" @click="handleSubmit(row)">提交复核</el-button>
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" v-if="canReview(row)" link type="primary" @click="openReview(row)">复核</el-button>
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER, R.DEVICE_OPS]" v-if="canClose(row)" link type="primary" @click="handleClose(row)">关闭</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="createDialogVisible" title="手动创建工单" width="560px">
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="100px">
        <el-form-item label="工单类型" prop="woType">
          <el-select v-model="createForm.woType" placeholder="请选择工单类型" style="width: 100%">
            <el-option v-for="item in woTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="工单标题" prop="title">
          <el-input v-model="createForm.title" placeholder="请输入工单标题" />
        </el-form-item>
        <el-form-item label="异常描述" prop="content">
          <el-input v-model="createForm.content" type="textarea" :rows="3" placeholder="请输入异常描述" />
        </el-form-item>
        <el-form-item label="优先级" prop="priority">
          <el-select v-model="createForm.priority" placeholder="请选择优先级" clearable style="width: 100%">
            <el-option v-for="item in priorityOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理人" prop="assigneeId">
          <el-select v-model="createForm.assigneeId" placeholder="选择后创建即完成分配" clearable filterable style="width: 100%">
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="user.realName ? `${user.realName}（${user.username}）` : user.username"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="处理时限" prop="deadline">
          <el-date-picker
            v-model="createForm.deadline"
            type="datetime"
            placeholder="请选择处理时限"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="业务类型" prop="bizType">
          <el-select
            v-model="createForm.bizType"
            placeholder="请选择关联业务类型"
            clearable
            style="width: 100%"
            @change="handleBizTypeChange"
          >
            <el-option label="包裹（PARCEL）" value="PARCEL" />
            <el-option label="设备（DEVICE）" value="DEVICE" />
            <el-option label="库存（INVENTORY）" value="INVENTORY" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联业务" prop="bizId">
          <el-select
            v-model="createForm.bizId"
            :placeholder="createForm.bizType ? '搜索编号或名称' : '请先选择业务类型'"
            filterable
            remote
            clearable
            :disabled="!createForm.bizType"
            :remote-method="searchBizIds"
            :loading="bizLoading"
            style="width: 100%"
          >
            <el-option v-for="item in bizOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER]" type="primary" :loading="createSubmitting" @click="submitCreate">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignDialogVisible" title="分配工单" width="480px">
      <el-form ref="assignFormRef" :model="assignForm" :rules="assignRules" label-width="90px">
        <el-form-item label="工单编号">
          <span>{{ assignOrderNo }}</span>
        </el-form-item>
        <el-form-item label="处理人" prop="assigneeId">
          <el-select v-model="assignForm.assigneeId" placeholder="请选择处理人" filterable style="width: 100%">
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="user.realName ? `${user.realName}（${user.username}）` : user.username"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="处理时限" prop="deadline">
          <el-date-picker
            v-model="assignForm.deadline"
            type="datetime"
            placeholder="请选择处理时限"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="处理说明" prop="remark">
          <el-input v-model="assignForm.remark" type="textarea" :rows="2" placeholder="请输入处理说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignDialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" type="primary" :loading="assignSubmitting" @click="submitAssign">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reviewDialogVisible" title="复核工单" width="480px">
      <el-form ref="reviewFormRef" :model="reviewForm" :rules="reviewRules" label-width="90px">
        <el-form-item label="工单编号">
          <span>{{ reviewOrderNo }}</span>
        </el-form-item>
        <el-form-item label="复核结论" prop="pass">
          <el-radio-group v-model="reviewForm.pass">
            <el-radio :value="true">通过</el-radio>
            <el-radio :value="false">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="复核意见" prop="reviewRemark">
          <el-input v-model="reviewForm.reviewRemark" type="textarea" :rows="3" placeholder="请输入复核意见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" type="primary" :loading="reviewSubmitting" @click="submitReview">确定</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawerVisible" title="工单详情" size="560px">
      <template v-if="details">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="工单编号">{{ details.orderNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="工单标题">{{ details.title || '-' }}</el-descriptions-item>
          <el-descriptions-item label="工单类型">
            <el-tag v-if="details.woType" :type="woTypeMap[details.woType]?.type ?? 'info'">
              {{ woTypeMap[details.woType]?.label ?? details.woType }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="优先级">
            <el-tag v-if="details.priority" :type="priorityMap[details.priority]?.type ?? 'info'">
              {{ priorityMap[details.priority]?.label ?? details.priority }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="workOrderStatusMap[details.status ?? -1]?.type ?? 'info'">
              {{ details.statusDesc || workOrderStatusMap[details.status ?? -1]?.label || details.status }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="异常描述">{{ details.content || '-' }}</el-descriptions-item>
          <el-descriptions-item label="命中规则">{{ details.ruleName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="关联业务">
            <span v-if="details.bizType">{{ details.bizType }} / {{ details.bizId || '-' }}</span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="处理人">{{ details.assigneeName || userLabel(details.assigneeId) }}</el-descriptions-item>
          <el-descriptions-item label="创建人">{{ details.creatorName || '系统' }}</el-descriptions-item>
          <el-descriptions-item label="分配时间">{{ details.assignedAt || '-' }}</el-descriptions-item>
          <el-descriptions-item label="处理时限">{{ details.deadline || '-' }}</el-descriptions-item>
          <el-descriptions-item label="完成时间">{{ details.finishedAt || '-' }}</el-descriptions-item>
          <el-descriptions-item label="复核人">{{ userLabel(details.reviewerId) }}</el-descriptions-item>
          <el-descriptions-item label="复核时间">{{ details.reviewTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="复核意见">{{ details.reviewRemark || '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ details.createAt || '-' }}</el-descriptions-item>
        </el-descriptions>

        <div class="flow-title">流转轨迹</div>
        <el-timeline v-if="details.flows && details.flows.length > 0">
          <el-timeline-item v-for="flow in details.flows" :key="flow.id" :timestamp="flow.createAt">
            <div class="flow-action">{{ flowActionLabel(flow.action) }}</div>
            <div class="flow-meta">
              操作人：{{ flow.operatorName || userLabel(flow.operatorId) }}
              <template v-if="flow.fromStatus !== undefined && flow.fromStatus !== null">
                ；{{ flowStatusDesc(flow.fromStatus) }} → {{ flowStatusDesc(flow.toStatus) }}
              </template>
            </div>
            <div v-if="flow.remark" class="flow-meta">说明：{{ flow.remark }}</div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无流转记录" :image-size="60" />
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.stats-row {
  margin-bottom: 12px;
}

.stats-title {
  font-size: 14px;
  color: #909399;
  margin-bottom: 10px;
}

.stats-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  color: #909399;
  font-size: 13px;
}

.stats-tag {
  margin: 0;
}

.flow-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin: 16px 0 12px;
}

.flow-action {
  font-weight: 600;
  color: #303133;
}

.flow-meta {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}
</style>
