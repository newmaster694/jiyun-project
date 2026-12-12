<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { usePage } from '@/composables/usePage'
import Pagination from '@/components/Pagination.vue'
import {
  changeWorkRuleEnabled,
  createWorkRule,
  getWorkRulePage,
  priorityMap,
  removeWorkRules,
  updateWorkRule,
  woTypeMap,
  type QueryWorkRuleParams,
  type WorkRuleForm,
  type WorkRuleItem,
} from '@/api/work'
import { ROLE_CODES as R } from '@/utils/roles'
const woTypeOptions = Object.entries(woTypeMap).map(([value, item]) => ({ value: Number(value), label: item.label }))
const priorityOptions = Object.entries(priorityMap).map(([value, item]) => ({ value: Number(value), label: item.label }))

const { loading, records, total, query, load, search, reset } = usePage<WorkRuleItem, QueryWorkRuleParams>(
  getWorkRulePage,
  { ruleName: '', woType: undefined, enabled: undefined },
)

const selectionIds = ref<string[]>([])

function handleSelectionChange(rows: WorkRuleItem[]) {
  selectionIds.value = rows.map((row) => row.id)
}

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()

function emptyForm(): WorkRuleForm {
  return {
    id: undefined,
    ruleName: '',
    conditionExpr: '',
    woType: undefined,
    priority: undefined,
    autoAssignRole: '',
    printLabel: false,
    enabled: true,
  }
}

const form = ref<WorkRuleForm>(emptyForm())

const rules = reactive<FormRules<WorkRuleForm>>({
  ruleName: [
    { required: true, message: '请输入规则名', trigger: 'blur' },
    { max: 100, message: '规则名最大支持100个字符', trigger: 'blur' },
  ],
  conditionExpr: [
    { required: true, message: '请输入条件表达式', trigger: 'blur' },
    { max: 500, message: '条件表达式最大支持500个字符', trigger: 'blur' },
  ],
  woType: [{ required: true, message: '请选择工单类型', trigger: 'change' }],
})

function openCreate() {
  isEdit.value = false
  dialogTitle.value = '新增规则'
  form.value = emptyForm()
  dialogVisible.value = true
}

function openEdit(row: WorkRuleItem) {
  isEdit.value = true
  dialogTitle.value = '编辑规则'
  form.value = {
    id: row.id,
    ruleName: row.ruleName ?? '',
    conditionExpr: row.conditionExpr ?? '',
    woType: row.woType,
    priority: row.priority,
    autoAssignRole: row.autoAssignRole ?? '',
    printLabel: row.printLabel ?? false,
    enabled: row.enabled ?? true,
  }
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateWorkRule(form.value)
    } else {
      await createWorkRule(form.value)
    }
    ElMessage.success('操作成功')
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function handleEnabledChange(row: WorkRuleItem) {
  try {
    await changeWorkRuleEnabled(row.id, row.enabled ?? false)
    ElMessage.success(row.enabled ? '规则已启用' : '规则已停用')
  } catch {
    row.enabled = !row.enabled
  }
}

async function handleDelete(row: WorkRuleItem) {
  const ok = await ElMessageBox.confirm(`确定删除规则「${row.ruleName}」吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await removeWorkRules([row.id])
  ElMessage.success('删除成功')
  load()
}

async function handleBatchDelete() {
  if (selectionIds.value.length === 0) {
    ElMessage.warning('请先选择要删除的规则')
    return
  }
  const ok = await ElMessageBox.confirm(`确定删除选中的 ${selectionIds.value.length} 条规则吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await removeWorkRules(selectionIds.value)
  ElMessage.success('删除成功')
  load()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent>
        <el-form-item label="规则名">
          <el-input v-model="query.ruleName" placeholder="请输入规则名" clearable style="width: 180px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="工单类型">
          <el-select v-model="query.woType" placeholder="请选择工单类型" clearable style="width: 150px">
            <el-option v-for="item in woTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="启用状态">
          <el-select v-model="query.enabled" placeholder="请选择启用状态" clearable style="width: 130px">
            <el-option label="启用" :value="true" />
            <el-option label="停用" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="'Search'" @click="search">查询</el-button>
          <el-button :icon="'Refresh'" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">工单规则列表</span>
        <div>
          <el-button v-role="[R.ADMIN]" type="primary" :icon="'Plus'" @click="openCreate">新增</el-button>
          <el-button v-role="[R.ADMIN]" type="danger" :icon="'Delete'" @click="handleBatchDelete">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="ruleName" label="规则名" min-width="140" show-overflow-tooltip />
        <el-table-column prop="conditionExpr" label="条件表达式" min-width="220" show-overflow-tooltip />
        <el-table-column label="工单类型" width="100">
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
        <el-table-column label="自动分配角色" width="120">
          <template #default="{ row }">{{ row.autoAssignRole || '-' }}</template>
        </el-table-column>
        <el-table-column label="打印标签" width="90">
          <template #default="{ row }">
            <el-tag :type="row.printLabel ? 'success' : 'info'">{{ row.printLabel ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="启用" width="80">
          <template #default="{ row }">
            <el-switch v-model="row.enabled" @change="handleEnabledChange(row)" />
          </template>
        </el-table-column>
        <el-table-column prop="createAt" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="规则名" prop="ruleName">
          <el-input v-model="form.ruleName" placeholder="请输入规则名，如 质检工单规则" />
        </el-form-item>
        <el-form-item label="条件表达式" prop="conditionExpr">
          <el-input
            v-model="form.conditionExpr"
            type="textarea"
            :rows="3"
            placeholder="SpEL 表达式，如 weight_deviation>10 && temperature>40"
          />
        </el-form-item>
        <el-form-item label="工单类型" prop="woType">
          <el-select v-model="form.woType" placeholder="请选择工单类型" style="width: 100%">
            <el-option v-for="item in woTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级" prop="priority">
          <el-select v-model="form.priority" placeholder="请选择优先级" clearable style="width: 100%">
            <el-option v-for="item in priorityOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="自动分配角色" prop="autoAssignRole">
          <el-input v-model="form.autoAssignRole" placeholder="请输入自动分配角色代码，如 OPS" />
        </el-form-item>
        <el-form-item label="打印异常标签" prop="printLabel">
          <el-switch v-model="form.printLabel" />
        </el-form-item>
        <el-form-item label="启用" prop="enabled">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
