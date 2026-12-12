<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  changeWarehouseStatus,
  createWarehouse,
  deleteWarehouses,
  getWarehousePage,
  updateWarehouse,
  WAREHOUSE_STATUS,
  type QueryWarehouseDTO,
  type Warehouse,
  type WarehouseDTO,
} from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<Warehouse, QueryWarehouseDTO>(
  getWarehousePage,
  { warehouseCode: '', warehouseName: '', status: undefined },
)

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
    managerId: undefined,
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
    managerId: row.managerId ?? undefined,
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
  try {
    await ElMessageBox.confirm(`确认删除仓库【${row.warehouseName}】吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteWarehouses([row.id])
  ElMessage.success('删除成功')
  load()
}

async function handleBatchDelete() {
  if (selection.value.length === 0) {
    ElMessage.warning('请先勾选要删除的仓库')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除选中的 ${selection.value.length} 个仓库吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteWarehouses(selection.value.map((item) => item.id))
  ElMessage.success('删除成功')
  load()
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
        <el-table-column prop="managerId" label="负责人ID" width="150" show-overflow-tooltip />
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
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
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
        <el-form-item label="负责人ID" prop="managerId">
          <el-input v-model="form.managerId" placeholder="请输入仓管员用户ID" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="WAREHOUSE_STATUS.ENABLED">启用</el-radio>
            <el-radio :value="WAREHOUSE_STATUS.DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
