<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  changePerformanceRuleEnabled,
  createPerformanceRule,
  deletePerformanceRules,
  listPerformanceRules,
  metricLabel,
  PERFORMANCE_METRIC_OPTIONS,
  updatePerformanceRule,
  type PerformanceRuleDTO,
  type WmsPerformanceRule,
} from '@/api/performance'
import { ROLE_CODES as R } from '@/utils/roles'
const loading = ref(false)
const records = ref<WmsPerformanceRule[]>([])
const selection = ref<WmsPerformanceRule[]>([])

async function load() {
  loading.value = true
  try {
    records.value = await listPerformanceRules()
  } finally {
    loading.value = false
  }
}

onMounted(load)

const dialogVisible = ref(false)
const dialogTitle = ref('')
const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<PerformanceRuleDTO>({
  id: undefined,
  metric: '',
  minValue: null,
  warnValue: null,
  weight: null,
  enabled: true,
})

const rules: FormRules<PerformanceRuleDTO> = {
  metric: [
    { required: true, message: '请选择指标', trigger: 'change' },
    { max: 50, message: '指标最大支持50个字符', trigger: 'change' },
  ],
  weight: [{ required: true, message: '请输入权重', trigger: 'blur' }],
}

function openCreate() {
  dialogTitle.value = '新增绩效规则'
  Object.assign(form, { id: undefined, metric: '', minValue: null, warnValue: null, weight: null, enabled: true })
  dialogVisible.value = true
}

function openEdit(row: WmsPerformanceRule) {
  dialogTitle.value = '编辑绩效规则'
  Object.assign(form, {
    id: row.id,
    metric: row.metric,
    minValue: row.minValue,
    warnValue: row.warnValue,
    weight: row.weight,
    enabled: row.enabled,
  })
  dialogVisible.value = true
}

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await updatePerformanceRule(form)
    } else {
      await createPerformanceRule(form)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row: WmsPerformanceRule) {
  await ElMessageBox.confirm(`确认删除指标【${metricLabel(row.metric)}】的规则吗？`, '提示', { type: 'warning' })
  await deletePerformanceRules([row.id])
  ElMessage.success('删除成功')
  load()
}

async function removeBatch() {
  const ids = selection.value.map((item) => item.id)
  await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条规则吗？`, '提示', { type: 'warning' })
  await deletePerformanceRules(ids)
  ElMessage.success('删除成功')
  load()
}

async function toggleEnabled(row: WmsPerformanceRule, enabled: boolean) {
  try {
    await changePerformanceRuleEnabled(row.id, enabled)
    ElMessage.success(enabled ? '已启用' : '已停用')
  } finally {
    load()
  }
}
</script>

<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">绩效阈值规则</span>
        <div>
          <el-button icon="Refresh" @click="load">刷新</el-button>
          <el-button v-role="[R.ADMIN]" type="primary" icon="Plus" @click="openCreate">新增规则</el-button>
          <el-button v-role="[R.ADMIN]" type="danger" icon="Delete" :disabled="selection.length === 0" @click="removeBatch">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="(rows: WmsPerformanceRule[]) => (selection = rows)">
        <el-table-column type="selection" width="46" />
        <el-table-column label="指标" min-width="140">
          <template #default="{ row }">
            <span>{{ metricLabel(row.metric) }}</span>
            <span class="metric-code">{{ row.metric }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="minValue" label="达标下限" width="110" align="center" />
        <el-table-column prop="warnValue" label="预警线" width="110" align="center" />
        <el-table-column prop="weight" label="综合得分权重" width="130" align="center" />
        <el-table-column label="启用" width="90" align="center">
          <template #default="{ row }">
            <el-switch :model-value="row.enabled" @change="(value: boolean | string | number) => toggleEnabled(row, Boolean(value))" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="165" />
        <el-table-column prop="updateTime" label="更新时间" width="165" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="540px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="指标" prop="metric">
          <el-select v-model="form.metric" placeholder="请选择指标" style="width: 100%">
            <el-option v-for="item in PERFORMANCE_METRIC_OPTIONS" :key="item.value" :label="`${item.label}（${item.value}）`" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="达标下限" prop="minValue">
          <el-input-number v-model="form.minValue" :min="0" :precision="2" :controls="false" placeholder="请输入达标下限" style="width: 100%" />
        </el-form-item>
        <el-form-item label="预警线" prop="warnValue">
          <el-input-number v-model="form.warnValue" :min="0" :precision="2" :controls="false" placeholder="低于预警线将推送管理员" style="width: 100%" />
        </el-form-item>
        <el-form-item label="权重" prop="weight">
          <el-input-number v-model="form.weight" :min="0" :precision="2" :controls="false" placeholder="请输入综合得分权重" style="width: 100%" />
        </el-form-item>
        <el-form-item label="启用" prop="enabled">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.metric-code {
  margin-left: 6px;
  font-size: 12px;
  color: #909399;
}
</style>
