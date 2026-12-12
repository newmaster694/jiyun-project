<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  changeLocationStatus,
  createLocation,
  deleteLocation,
  getLocationPage,
  getWarehouseEnabledList,
  LOCATION_STATUS,
  LOCATION_STATUS_LABELS,
  LOCATION_STATUS_TAG_TYPES,
  updateLocation,
  type Location,
  type LocationDTO,
  type QueryLocationDTO,
  type Warehouse,
} from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<Location, QueryLocationDTO>(
  getLocationPage,
  { warehouseId: undefined, locationCode: '', area: '', status: undefined },
)

const warehouses = ref<Warehouse[]>([])
const warehouseNameMap = computed(() => {
  const map = new Map<string, string>()
  warehouses.value.forEach((item) => map.set(item.id, item.warehouseName))
  return map
})

function warehouseName(id: string) {
  return warehouseNameMap.value.get(id) ?? id
}

onMounted(async () => {
  warehouses.value = await getWarehouseEnabledList()
})

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()

function emptyForm(): LocationDTO {
  return {
    id: undefined,
    warehouseId: undefined,
    locationCode: '',
    area: '',
    rack: '',
    layer: '',
    capacity: undefined,
    status: LOCATION_STATUS.FREE,
  }
}

const form = reactive<LocationDTO>(emptyForm())

const rules: FormRules<LocationDTO> = {
  warehouseId: [{ required: true, message: '请选择所属仓库', trigger: 'change' }],
  locationCode: [
    { required: true, message: '请输入库位编码', trigger: 'blur' },
    { max: 50, message: '库位编码最大支持50个字符', trigger: 'blur' },
  ],
  area: [
    { required: true, message: '请输入库区', trigger: 'blur' },
    { max: 10, message: '库区最大支持10个字符', trigger: 'blur' },
  ],
  rack: [{ required: true, message: '请输入架号', trigger: 'blur' }],
  layer: [{ required: true, message: '请输入层号', trigger: 'blur' }],
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialogTitle.value = '新增库位'
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: Location) {
  Object.assign(form, {
    id: row.id,
    warehouseId: row.warehouseId,
    locationCode: row.locationCode,
    area: row.area,
    rack: row.rack,
    layer: row.layer,
    capacity: row.capacity ?? undefined,
    status: row.status,
  })
  dialogTitle.value = '编辑库位'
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
      await updateLocation(form)
      ElMessage.success('更新成功')
    } else {
      await createLocation(form)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function handleStatusChange(row: Location, status: number) {
  if (row.status === status) {
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认将库位【${row.locationCode}】状态变更为【${LOCATION_STATUS_LABELS[status as LocationStatusKey]}】吗？`,
      '提示',
      { type: 'warning' },
    )
  } catch {
    return
  }
  await changeLocationStatus(row.id, status)
  ElMessage.success('操作成功')
  load()
}

type LocationStatusKey = keyof typeof LOCATION_STATUS_LABELS

async function handleDelete(row: Location) {
  try {
    await ElMessageBox.confirm(`确认删除库位【${row.locationCode}】吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteLocation(row.id)
  ElMessage.success('删除成功')
  load()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card">
      <el-form inline @submit.prevent>
        <el-form-item label="所属仓库">
          <el-select v-model="query.warehouseId" placeholder="全部" clearable filterable style="width: 180px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="库位编码">
          <el-input v-model="query.locationCode" placeholder="请输入库位编码" clearable @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="库区">
          <el-input v-model="query.area" placeholder="请输入库区" clearable style="width: 120px" @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="(label, value) in LOCATION_STATUS_LABELS" :key="value" :label="label" :value="Number(value)" />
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
        <span class="title">库位列表</span>
        <div>
          <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" icon="Plus" @click="openCreate">新增</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="locationCode" label="库位编码" min-width="130" show-overflow-tooltip />
        <el-table-column label="所属仓库" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column prop="area" label="库区" width="80" />
        <el-table-column prop="rack" label="架号" width="80" />
        <el-table-column prop="layer" label="层号" width="80" />
        <el-table-column prop="capacity" label="容量(kg)" width="100" />
        <el-table-column prop="used" label="已用(kg)" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="LOCATION_STATUS_TAG_TYPES[row.status as LocationStatusKey]">
              {{ LOCATION_STATUS_LABELS[row.status as LocationStatusKey] ?? row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-dropdown @command="(status: string | number) => handleStatusChange(row, Number(status))">
              <el-button link type="primary">状态<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                    v-for="(label, value) in LOCATION_STATUS_LABELS"
                    :key="value"
                    :command="Number(value)"
                    :disabled="Number(value) === row.status"
                  >
                    {{ label }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属仓库" prop="warehouseId">
          <el-select v-model="form.warehouseId" placeholder="请选择仓库" filterable style="width: 100%">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="库位编码" prop="locationCode">
          <el-input v-model="form.locationCode" placeholder="如 A-01-03" />
        </el-form-item>
        <el-form-item label="库区" prop="area">
          <el-input v-model="form.area" placeholder="如 A" />
        </el-form-item>
        <el-form-item label="架号" prop="rack">
          <el-input v-model="form.rack" placeholder="如 01" />
        </el-form-item>
        <el-form-item label="层号" prop="layer">
          <el-input v-model="form.layer" placeholder="如 03" />
        </el-form-item>
        <el-form-item label="容量(kg)" prop="capacity">
          <el-input-number v-model="form.capacity" :min="0" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="(label, value) in LOCATION_STATUS_LABELS" :key="value" :label="label" :value="Number(value)" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
