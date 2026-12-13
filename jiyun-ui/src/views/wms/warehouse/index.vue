<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  changeWarehouseStatus,
  createWarehouse,
  deleteWarehouses,
  getWarehouseEnabledList,
  getWarehousePage,
  updateWarehouse,
  WAREHOUSE_STATUS,
  type QueryWarehouseDTO,
  type Warehouse,
  type WarehouseDTO,
} from '@/api/wms'
import { bindWarehouseUsers, getUserOptions, type UserOption } from '@/api/system'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<Warehouse, QueryWarehouseDTO>(
  getWarehousePage,
  { warehouseCode: '', warehouseName: '', status: undefined },
)

/**
 * 「谁属于哪个仓库」只有 sys_user.warehouse_id 这一条线，
 * 所以候选名单和列表里的仓管员都来自 admin 的用户选项接口，仓库表本身不再存人。
 */
const managerOptions = ref<UserOption[]>([])
const allWarehouses = ref<Warehouse[]>([])

function reloadManagers() {
  return getUserOptions(R.WAREHOUSE_MANAGER).catch(() => managerOptions.value)
}

onMounted(async () => {
  managerOptions.value = await reloadManagers()
  allWarehouses.value = await getWarehouseEnabledList().catch(() => [])
})

function displayName(user: UserOption) {
  return user.realName || user.username
}

function managersOf(warehouseId?: string) {
  if (!warehouseId) {
    return []
  }
  return managerOptions.value.filter((user) => user.warehouseId === warehouseId)
}

function warehouseLabel(warehouseId?: string) {
  if (!warehouseId) {
    return ''
  }
  return allWarehouses.value.find((item) => item.id === warehouseId)?.warehouseName ?? warehouseId
}

const selection = ref<Warehouse[]>([])

function handleSelectionChange(rows: Warehouse[]) {
  selection.value = rows
}

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()

function emptyForm(): WarehouseDTO {
  return {
    id: undefined,
    warehouseCode: '',
    warehouseName: '',
    address: '',
    longitude: undefined,
    latitude: undefined,
    status: WAREHOUSE_STATUS.ENABLED,
  }
}

const form = reactive<WarehouseDTO>(emptyForm())

const rules: FormRules<WarehouseDTO> = {
  warehouseCode: [
    { required: true, message: '请输入仓库编码', trigger: 'blur' },
    { max: 50, message: '仓库编码最大支持50个字符', trigger: 'blur' },
  ],
  warehouseName: [
    { required: true, message: '请输入仓库名称', trigger: 'blur' },
    { max: 100, message: '仓库名称最大支持100个字符', trigger: 'blur' },
  ],
  address: [{ max: 255, message: '仓库地址最大支持255个字符', trigger: 'blur' }],
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialogTitle.value = '新增仓库'
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: Warehouse) {
  Object.assign(form, {
    id: row.id,
    warehouseCode: row.warehouseCode,
    warehouseName: row.warehouseName,
    address: row.address ?? '',
    longitude: row.longitude ?? undefined,
    latitude: row.latitude ?? undefined,
    status: row.status,
  })
  dialogTitle.value = '编辑仓库'
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    if (form.id) {
      await updateWarehouse(form)
      ElMessage.success('更新成功')
    } else {
      await createWarehouse(form)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function handleStatusChange(row: Warehouse, status: number) {
  const previous = status === WAREHOUSE_STATUS.ENABLED ? WAREHOUSE_STATUS.DISABLED : WAREHOUSE_STATUS.ENABLED
  try {
    await ElMessageBox.confirm(
      `确认${status === WAREHOUSE_STATUS.ENABLED ? '启用' : '停用'}仓库【${row.warehouseName}】吗？`,
      '提示',
      { type: 'warning' },
    )
    await changeWarehouseStatus(row.id, status)
    ElMessage.success('操作成功')
    load()
  } catch {
    row.status = previous
  }
}

async function handleDelete(row: Warehouse) {
  const bound = managersOf(row.id).length
  try {
    await ElMessageBox.confirm(
      `确认删除仓库【${row.warehouseName}】吗？` +
        (bound > 0 ? `该仓库下的 ${bound} 名仓管员会同时被解除所属仓库。` : ''),
      '提示',
      { type: 'warning' },
    )
  } catch {
    return
  }
  const unbound = await deleteWarehouses([row.id])
  ElMessage.success(unbound > 0 ? `删除成功，已解除 ${unbound} 人的所属仓库` : '删除成功')
  managerOptions.value = await reloadManagers()
  load()
}

async function handleBatchDelete() {
  if (selection.value.length === 0) {
    ElMessage.warning('请先勾选要删除的仓库')
    return
  }
  const ids = selection.value.map((item) => item.id)
  const bound = managerOptions.value.filter((user) => user.warehouseId && ids.includes(user.warehouseId)).length
  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${ids.length} 个仓库吗？` + (bound > 0 ? `这些仓库下的 ${bound} 名仓管员会同时被解除所属仓库。` : ''),
      '提示',
      { type: 'warning' },
    )
  } catch {
    return
  }
  const unbound = await deleteWarehouses(ids)
  ElMessage.success(unbound > 0 ? `删除成功，已解除 ${unbound} 人的所属仓库` : '删除成功')
  managerOptions.value = await reloadManagers()
  load()
}

const managerDialogVisible = ref(false)
const managerSubmitting = ref(false)
const managerWarehouse = ref<Warehouse>()
const selectedManagerIds = ref<string[]>([])

function openManagerDialog(row: Warehouse) {
  managerWarehouse.value = row
  selectedManagerIds.value = managersOf(row.id).map((user) => user.id)
  managerDialogVisible.value = true
}

/** 勾选了但原本挂在别的仓库下的人：保存后会被改绑到本仓库 */
const incoming = computed(() => {
  const current = managerWarehouse.value
  if (!current) {
    return []
  }
  return managerOptions.value.filter(
    (user) => selectedManagerIds.value.includes(user.id) && user.warehouseId && user.warehouseId !== current.id,
  )
})

/** 原本在本仓库、这次没勾选的人：保存后失去该仓库的数据权限 */
const outgoing = computed(() => {
  const current = managerWarehouse.value
  if (!current) {
    return []
  }
  return managersOf(current.id).filter((user) => !selectedManagerIds.value.includes(user.id))
})

async function submitManagers() {
  const warehouse = managerWarehouse.value
  if (!warehouse) {
    return
  }
  managerSubmitting.value = true
  try {
    await bindWarehouseUsers({
      warehouseId: warehouse.id,
      roleCode: R.WAREHOUSE_MANAGER,
      userIds: selectedManagerIds.value,
    })
    ElMessage.success('绑定成功，相关同事无需重新登录')
    managerDialogVisible.value = false
    managerOptions.value = await reloadManagers()
  } finally {
    managerSubmitting.value = false
  }
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card">
      <el-form inline @submit.prevent>
        <el-form-item label="仓库编码">
          <el-input v-model="query.warehouseCode" placeholder="请输入仓库编码" clearable @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="仓库名称">
          <el-input v-model="query.warehouseName" placeholder="请输入仓库名称" clearable @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="启用" :value="WAREHOUSE_STATUS.ENABLED" />
            <el-option label="停用" :value="WAREHOUSE_STATUS.DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search()">查询</el-button>
          <el-button icon="Refresh" @click="reset()">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <div class="table-toolbar">
        <span class="title">仓库列表</span>
        <div>
          <el-button v-role="[R.ADMIN]" type="primary" icon="Plus" @click="openCreate">新增</el-button>
          <el-button v-role="[R.ADMIN]" type="danger" icon="Delete" @click="handleBatchDelete">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="warehouseCode" label="仓库编码" min-width="120" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="address" label="仓库地址" min-width="180" show-overflow-tooltip />
        <el-table-column prop="longitude" label="经度" width="110" />
        <el-table-column prop="latitude" label="纬度" width="110" />
        <el-table-column label="仓管员" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ managersOf(row.id).map(displayName).join('、') || '未绑定' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="(v: string | number | boolean) => handleStatusChange(row, Number(v))"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openManagerDialog(row)">仓管员</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="仓库编码" prop="warehouseCode">
          <el-input v-model="form.warehouseCode" placeholder="请输入仓库编码" />
        </el-form-item>
        <el-form-item label="仓库名称" prop="warehouseName">
          <el-input v-model="form.warehouseName" placeholder="请输入仓库名称" />
        </el-form-item>
        <el-form-item label="仓库地址" prop="address">
          <el-input v-model="form.address" placeholder="请输入仓库地址" />
        </el-form-item>
        <el-form-item label="经度" prop="longitude">
          <el-input-number v-model="form.longitude" :min="-180" :max="180" :precision="6" :controls="false" placeholder="经度" />
        </el-form-item>
        <el-form-item label="纬度" prop="latitude">
          <el-input-number v-model="form.latitude" :min="-90" :max="90" :precision="6" :controls="false" placeholder="纬度" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="WAREHOUSE_STATUS.ENABLED">启用</el-radio>
            <el-radio :value="WAREHOUSE_STATUS.DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <div class="form-hint">
          仓库不再存「负责人」字段。人员归属在列表行的「仓管员」按钮里维护，写的就是数据权限读的「所属仓库」。
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="managerDialogVisible" :title="`仓管员 - ${managerWarehouse?.warehouseName ?? ''}`" width="560px">
      <el-form label-width="90px">
        <el-form-item label="仓管员">
          <el-select
            v-model="selectedManagerIds"
            multiple
            filterable
            clearable
            placeholder="按姓名或用户名搜索"
            style="width: 100%"
          >
            <el-option
              v-for="user in managerOptions"
              :key="user.id"
              :label="`${displayName(user)}（${user.username}）`"
              :value="user.id"
            >
              <span>{{ displayName(user) }}（{{ user.username }}）</span>
              <span class="option-extra">{{ user.warehouseId ? warehouseLabel(user.warehouseId) : '未绑定仓库' }}</span>
            </el-option>
          </el-select>
          <div class="form-hint">
            候选名单来自「系统管理-用户」里挂了仓管员角色的账号。保存即生效，被绑定的人不用重新登录。
          </div>
        </el-form-item>
      </el-form>

      <el-alert v-if="incoming.length" type="warning" show-icon :closable="false" class="binding-alert">
        <template #title>以下人员将从别的仓库改绑过来</template>
        <div v-for="user in incoming" :key="user.id">
          {{ displayName(user) }}：{{ warehouseLabel(user.warehouseId) }} → {{ managerWarehouse?.warehouseName }}
        </div>
      </el-alert>

      <el-alert v-if="outgoing.length" type="error" show-icon :closable="false" class="binding-alert">
        <template #title>以下人员将失去本仓库的数据权限</template>
        <div>{{ outgoing.map(displayName).join('、') }}</div>
      </el-alert>

      <template #footer>
        <el-button @click="managerDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="managerSubmitting" @click="submitManagers">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.option-extra {
  float: right;
  margin-left: 16px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.binding-alert {
  margin-top: 8px;
}
</style>
