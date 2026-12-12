<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  createRole,
  getRoleList,
  removeRoles,
  updateRole,
  DATA_SCOPE,
  DATA_SCOPE_HINTS,
  DATA_SCOPE_LABELS,
  DATA_SCOPE_OPTIONS,
  DATA_SCOPE_TAG_TYPES,
  type DataScope,
  type SysRoleForm,
  type SysRoleItem,
} from '@/api/system'
import { ROLE_CODES as R } from '@/utils/roles'
const loading = ref(false)
const records = ref<SysRoleItem[]>([])
const selectionIds = ref<string[]>([])

async function load() {
  loading.value = true
  try {
    records.value = await getRoleList()
  } finally {
    loading.value = false
  }
}

onMounted(load)

function handleSelectionChange(rows: SysRoleItem[]) {
  selectionIds.value = rows.map((row) => row.id)
}

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()

function emptyForm(): SysRoleForm {
  return { id: undefined, roleCode: '', roleName: '', dataScope: DATA_SCOPE.WAREHOUSE, remark: '' }
}

const form = ref<SysRoleForm>(emptyForm())

const rules = reactive<FormRules<SysRoleForm>>({
  roleCode: [{ required: true, message: '请输入角色代码', trigger: 'blur' }],
  roleName: [{ required: true, message: '请输入角色名', trigger: 'blur' }],
  dataScope: [{ required: true, message: '请选择数据范围', trigger: 'change' }],
})

function scopeLabel(scope?: DataScope) {
  return scope ? (DATA_SCOPE_LABELS[scope] ?? scope) : '未设置'
}

function scopeHint(scope?: DataScope) {
  return scope ? (DATA_SCOPE_HINTS[scope] ?? '') : ''
}

function scopeTagType(scope?: DataScope) {
  return (scope && DATA_SCOPE_TAG_TYPES[scope]) || 'info'
}

function openCreate() {
  isEdit.value = false
  dialogTitle.value = '新增角色'
  form.value = emptyForm()
  dialogVisible.value = true
}

function openEdit(row: SysRoleItem) {
  isEdit.value = true
  dialogTitle.value = '编辑角色'
  form.value = {
    id: row.id,
    roleCode: row.roleCode,
    roleName: row.roleName,
    // 迁移前建的角色没有这个字段，回填成 WAREHOUSE 与数据库默认值一致
    dataScope: (row.dataScope ?? DATA_SCOPE.WAREHOUSE) as DataScope,
    remark: row.remark ?? '',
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
      await updateRole(form.value)
    } else {
      await createRole(form.value)
    }
    ElMessage.success('操作成功')
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: SysRoleItem) {
  const ok = await ElMessageBox.confirm(`确定删除角色「${row.roleName}」吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await removeRoles([row.id])
  ElMessage.success('删除成功')
  load()
}

async function handleBatchDelete() {
  if (selectionIds.value.length === 0) {
    ElMessage.warning('请先选择要删除的角色')
    return
  }
  const ok = await ElMessageBox.confirm(`确定删除选中的 ${selectionIds.value.length} 个角色吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await removeRoles(selectionIds.value)
  ElMessage.success('删除成功')
  load()
}
</script>

<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">角色列表</span>
        <div>
          <el-button v-role="[R.ADMIN]" type="primary" :icon="'Plus'" @click="openCreate">新增</el-button>
          <el-button v-role="[R.ADMIN]" type="danger" :icon="'Delete'" @click="handleBatchDelete">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="roleCode" label="角色代码" min-width="140" />
        <el-table-column prop="roleName" label="角色名" min-width="140" />
        <el-table-column prop="dataScope" label="数据范围" width="120">
          <template #default="{ row }">
            <el-tag :type="scopeTagType(row.dataScope)" effect="plain">{{ scopeLabel(row.dataScope) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
        <el-table-column prop="createAt" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="角色代码" prop="roleCode">
          <el-input v-model="form.roleCode" placeholder="请输入角色代码，如 admin" />
        </el-form-item>
        <el-form-item label="角色名" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名，如 管理员" />
        </el-form-item>
        <el-form-item label="数据范围" prop="dataScope">
          <el-select v-model="form.dataScope" placeholder="请选择数据范围" style="width: 100%">
            <el-option v-for="opt in DATA_SCOPE_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <div class="form-hint">{{ scopeHint(form.dataScope) }}</div>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
