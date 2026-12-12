<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  ALARM_LEVEL_OPTIONS,
  ALARM_SOURCE_OPTIONS,
  ALARM_STATUS_OPTIONS,
  dictLabel,
  dictTag,
  getAlarmDetails,
  getAlarmPage,
  getWarehouseOptions,
  handleAlarm,
  type AlarmHandleDTO,
  type AlarmRecordVO,
  type QueryAlarmRecordDTO,
  type WarehouseOption,
} from '@/api/iot'
import { ROLE_CODES as R } from '@/utils/roles'
const warehouses = ref<WarehouseOption[]>([])

onMounted(async () => {
  warehouses.value = await getWarehouseOptions()
})

function warehouseName(id: string | null): string {
  return warehouses.value.find((item) => item.id === id)?.warehouseName ?? '-'
}

const timeRange = ref<[string, string] | null>(null)

function onTimeRangeChange(value: [string, string] | null) {
  query.beginTime = value ? value[0] : null
  query.endTime = value ? value[1] : null
}

const { loading, records, total, query, load, search, reset } = usePage<AlarmRecordVO, QueryAlarmRecordDTO>(getAlarmPage, {
  sourceType: null,
  alarmLevel: null,
  status: null,
  deviceId: null,
  warehouseId: null,
  beginTime: null,
  endTime: null,
})

function resetQuery() {
  timeRange.value = null
  reset()
}

const handleVisible = ref(false)
const saving = ref(false)
const handleFormRef = ref<FormInstance>()
const current = ref<AlarmRecordVO | null>(null)
const handleForm = reactive<AlarmHandleDTO>({
  alarmId: '',
  status: 1,
  remark: '',
})

const handleRules: FormRules<AlarmHandleDTO> = {
  status: [{ required: true, message: '请选择目标状态', trigger: 'change' }],
  remark: [{ max: 255, message: '处理备注最大支持255个字符', trigger: 'blur' }],
}

const handleStatusOptions = ALARM_STATUS_OPTIONS.filter((item) => item.value !== 0)

function openHandle(row: AlarmRecordVO) {
  current.value = row
  Object.assign(handleForm, { alarmId: row.id, status: row.status === 0 ? 1 : 2, remark: '' })
  handleVisible.value = true
}

async function submitHandle() {
  const valid = await handleFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    await handleAlarm(handleForm)
    ElMessage.success('处理成功')
    handleVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const detailVisible = ref(false)
const detail = ref<AlarmRecordVO | null>(null)
const detailLoading = ref(false)

async function openDetail(row: AlarmRecordVO) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getAlarmDetails(row.id)
  } finally {
    detailLoading.value = false
  }
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent="search">
        <el-form-item label="告警源">
          <el-select v-model="query.sourceType" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="item in ALARM_SOURCE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="告警级别">
          <el-select v-model="query.alarmLevel" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="item in ALARM_LEVEL_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="item in ALARM_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="query.warehouseId" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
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
        <span class="title">告警记录</span>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="id" label="告警ID" width="90" />
        <el-table-column prop="ruleName" label="命中规则" min-width="140" show-overflow-tooltip />
        <el-table-column label="告警源" width="90">
          <template #default="{ row }">{{ dictLabel(ALARM_SOURCE_OPTIONS, row.sourceType) }}</template>
        </el-table-column>
        <el-table-column label="级别" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="dictTag(ALARM_LEVEL_OPTIONS, row.alarmLevel)">{{ dictLabel(ALARM_LEVEL_OPTIONS, row.alarmLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="相关设备" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.deviceName ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="仓库" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column prop="alarmContent" label="告警内容" min-width="200" show-overflow-tooltip />
        <el-table-column prop="metricValue" label="触发值" width="90" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="dictTag(ALARM_STATUS_OPTIONS, row.status)">{{ dictLabel(ALARM_STATUS_OPTIONS, row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="告警时间" width="165" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN, R.DEVICE_OPS, R.WAREHOUSE_MANAGER]" v-if="row.status === 0 || row.status === 1" link type="primary" @click="openHandle(row)">处理</el-button>
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="handleVisible" title="告警处理" width="520px" destroy-on-close>
      <el-alert v-if="current" type="warning" :closable="false" style="margin-bottom: 12px">
        {{ current.alarmContent }}（当前状态：{{ current.statusDesc || dictLabel(ALARM_STATUS_OPTIONS, current.status) }}）
      </el-alert>
      <el-form ref="handleFormRef" :model="handleForm" :rules="handleRules" label-width="90px">
        <el-form-item label="目标状态" prop="status">
          <el-radio-group v-model="handleForm.status">
            <el-radio v-for="item in handleStatusOptions" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理意见" prop="remark">
          <el-input v-model="handleForm.remark" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="请输入处理意见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.DEVICE_OPS, R.WAREHOUSE_MANAGER]" type="primary" :loading="saving" @click="submitHandle">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="告警详情" width="680px">
      <el-descriptions v-loading="detailLoading" :column="2" border>
        <el-descriptions-item label="告警ID">{{ detail?.id ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="命中规则">{{ detail?.ruleName ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="告警源">{{ detail ? dictLabel(ALARM_SOURCE_OPTIONS, detail.sourceType) : '-' }}</el-descriptions-item>
        <el-descriptions-item label="告警级别">
          <el-tag v-if="detail" :type="dictTag(ALARM_LEVEL_OPTIONS, detail.alarmLevel)">{{ dictLabel(ALARM_LEVEL_OPTIONS, detail.alarmLevel) }}</el-tag>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="相关设备">{{ detail?.deviceName ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="相关仓库">{{ detail ? warehouseName(detail.warehouseId) : '-' }}</el-descriptions-item>
        <el-descriptions-item label="告警内容" :span="2">{{ detail?.alarmContent ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="触发时指标值">{{ detail?.metricValue ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="关联业务ID">{{ detail?.bizId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理状态">
          <el-tag v-if="detail" :type="dictTag(ALARM_STATUS_OPTIONS, detail.status)">{{ dictLabel(ALARM_STATUS_OPTIONS, detail.status) }}</el-tag>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="关联工单ID">{{ detail?.workOrderId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理时间">{{ detail?.handledAt ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="告警时间">{{ detail?.createTime ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理意见" :span="2">{{ detail?.handleRemark ?? '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>
