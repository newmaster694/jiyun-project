<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  ALARM_LEVEL_OPTIONS,
  ALARM_SOURCE_OPTIONS,
  changeAlarmRuleEnabled,
  channelLabel,
  COMPARE_OP_OPTIONS,
  createAlarmRule,
  deleteAlarmRules,
  dictLabel,
  dictTag,
  getAlarmRulePage,
  getDevicePage,
  NOTIFY_CHANNEL_OPTIONS,
  updateAlarmRule,
  type AlarmRule,
  type AlarmRuleDTO,
  type IotDevice,
  type QueryAlarmRuleDTO,
} from '@/api/iot'
import { ROLE_CODES as R } from '@/utils/roles'
const devices = ref<IotDevice[]>([])

onMounted(async () => {
  const res = await getDevicePage({ number: 1, limit: 100 })
  devices.value = res.records
})

function deviceName(id: string | null): string {
  if (!id) {
    return '全部设备'
  }
  return devices.value.find((item) => item.id === id)?.deviceName ?? String(id)
}

const { loading, records, total, query, load, search, reset } = usePage<AlarmRule, QueryAlarmRuleDTO>(getAlarmRulePage, {
  ruleName: '',
  sourceType: null,
  alarmLevel: null,
  enabled: null,
})

const selection = ref<AlarmRule[]>([])

const dialogVisible = ref(false)
const dialogTitle = ref('')
const saving = ref(false)
const formRef = ref<FormInstance>()
const channelList = ref<string[]>([])
const form = reactive<AlarmRuleDTO>({
  id: undefined,
  ruleName: '',
  sourceType: null,
  metric: '',
  compareOp: '>',
  threshold: null,
  durationSec: 0,
  alarmLevel: null,
  notifyChannels: '',
  deviceId: null,
  enabled: true,
})

const rules: FormRules<AlarmRuleDTO> = {
  ruleName: [
    { required: true, message: '请输入规则名称', trigger: 'blur' },
    { max: 100, message: '规则名称最大支持100个字符', trigger: 'blur' },
  ],
  sourceType: [{ required: true, message: '请选择告警源', trigger: 'change' }],
  metric: [
    { required: true, message: '请输入监测指标', trigger: 'blur' },
    { max: 50, message: '监测指标最大支持50个字符', trigger: 'blur' },
  ],
  compareOp: [{ required: true, message: '请选择比较符', trigger: 'change' }],
  threshold: [{ required: true, message: '请输入阈值', trigger: 'blur' }],
  alarmLevel: [{ required: true, message: '请选择告警级别', trigger: 'change' }],
  notifyChannels: [{ required: true, message: '请选择通知渠道', trigger: 'change' }],
}

function openCreate() {
  dialogTitle.value = '新增告警规则'
  Object.assign(form, {
    id: undefined,
    ruleName: '',
    sourceType: null,
    metric: '',
    compareOp: '>',
    threshold: null,
    durationSec: 0,
    alarmLevel: null,
    notifyChannels: '',
    deviceId: null,
    enabled: true,
  })
  channelList.value = []
  dialogVisible.value = true
}

function openEdit(row: AlarmRule) {
  dialogTitle.value = '编辑告警规则'
  Object.assign(form, {
    id: row.id,
    ruleName: row.ruleName,
    sourceType: row.sourceType,
    metric: row.metric,
    compareOp: row.compareOp,
    threshold: row.threshold,
    durationSec: row.durationSec,
    alarmLevel: row.alarmLevel,
    notifyChannels: row.notifyChannels,
    deviceId: row.deviceId,
    enabled: row.enabled,
  })
  channelList.value = row.notifyChannels ? row.notifyChannels.split(',') : []
  dialogVisible.value = true
}

async function save() {
  form.notifyChannels = channelList.value.join(',')
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await updateAlarmRule(form)
    } else {
      await createAlarmRule(form)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row: AlarmRule) {
  await ElMessageBox.confirm(`确认删除规则【${row.ruleName}】吗？`, '提示', { type: 'warning' })
  await deleteAlarmRules([row.id])
  ElMessage.success('删除成功')
  load()
}

async function removeBatch() {
  const ids = selection.value.map((item) => item.id)
  await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条规则吗？`, '提示', { type: 'warning' })
  await deleteAlarmRules(ids)
  ElMessage.success('删除成功')
  load()
}

async function toggleEnabled(row: AlarmRule, enabled: boolean) {
  try {
    await changeAlarmRuleEnabled(row.id, enabled)
    ElMessage.success(enabled ? '已启用' : '已停用')
  } finally {
    load()
  }
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent="search">
        <el-form-item label="规则名称">
          <el-input v-model="query.ruleName" placeholder="请输入规则名称" clearable style="width: 170px" @keyup.enter="search" />
        </el-form-item>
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
        <el-form-item label="启用状态">
          <el-select v-model="query.enabled" placeholder="全部" clearable style="width: 110px">
            <el-option label="启用" :value="true" />
            <el-option label="停用" :value="false" />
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
        <span class="title">告警规则配置</span>
        <div>
          <el-button v-role="[R.ADMIN]" type="primary" icon="Plus" @click="openCreate">新增规则</el-button>
          <el-button v-role="[R.ADMIN]" type="danger" icon="Delete" :disabled="selection.length === 0" @click="removeBatch">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="(rows: AlarmRule[]) => (selection = rows)">
        <el-table-column type="selection" width="46" />
        <el-table-column prop="ruleName" label="规则名称" min-width="150" show-overflow-tooltip />
        <el-table-column label="告警源" width="90">
          <template #default="{ row }">{{ dictLabel(ALARM_SOURCE_OPTIONS, row.sourceType) }}</template>
        </el-table-column>
        <el-table-column label="触发条件" min-width="160">
          <template #default="{ row }">{{ row.metric }} {{ row.compareOp }} {{ row.threshold }}</template>
        </el-table-column>
        <el-table-column label="持续时长" width="90" align="center">
          <template #default="{ row }">{{ row.durationSec > 0 ? `${row.durationSec}秒` : '立即' }}</template>
        </el-table-column>
        <el-table-column label="告警级别" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="dictTag(ALARM_LEVEL_OPTIONS, row.alarmLevel)">{{ dictLabel(ALARM_LEVEL_OPTIONS, row.alarmLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="通知渠道" min-width="180">
          <template #default="{ row }">
            <el-tag v-for="channel in String(row.notifyChannels || '').split(',').filter(Boolean)" :key="channel" size="small" style="margin-right: 4px">
              {{ channelLabel(channel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="限定设备" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceName(row.deviceId) }}</template>
        </el-table-column>
        <el-table-column label="启用" width="80" align="center">
          <template #default="{ row }">
            <el-switch :model-value="row.enabled" @change="(value: boolean | string | number) => toggleEnabled(row, Boolean(value))" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="165" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="620px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item label="规则名称" prop="ruleName">
              <el-input v-model="form.ruleName" placeholder="如 库房温度过高告警" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="告警源" prop="sourceType">
              <el-select v-model="form.sourceType" placeholder="请选择告警源" style="width: 100%">
                <el-option v-for="item in ALARM_SOURCE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="监测指标" prop="metric">
              <el-input v-model="form.metric" placeholder="如 temperature / smoke / stock_qty" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="比较符" prop="compareOp">
              <el-select v-model="form.compareOp" placeholder="请选择比较符" style="width: 100%">
                <el-option v-for="item in COMPARE_OP_OPTIONS" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="阈值" prop="threshold">
              <el-input-number v-model="form.threshold" :precision="2" :controls="false" placeholder="请输入阈值" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="持续时长(秒)" prop="durationSec">
              <el-input-number v-model="form.durationSec" :min="0" :precision="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="告警级别" prop="alarmLevel">
              <el-select v-model="form.alarmLevel" placeholder="请选择告警级别" style="width: 100%">
                <el-option v-for="item in ALARM_LEVEL_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="通知渠道" prop="notifyChannels">
              <el-checkbox-group v-model="channelList">
                <el-checkbox v-for="item in NOTIFY_CHANNEL_OPTIONS" :key="item.value" :value="item.value">{{ item.label }}</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="限定设备" prop="deviceId">
              <el-select v-model="form.deviceId" placeholder="不选=全部设备" clearable filterable style="width: 100%">
                <el-option v-for="item in devices" :key="item.id" :label="`${item.deviceName}（${item.deviceCode}）`" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="启用" prop="enabled">
              <el-switch v-model="form.enabled" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
