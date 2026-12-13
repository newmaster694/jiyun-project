<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  VEHICLE_STATUS_OPTIONS,
  VEHICLE_TYPE_OPTIONS,
  changeVehicleStatus,
  createVehicle,
  deleteVehicles,
  dictLabel,
  getVehiclePage,
  updateVehicle,
  vehicleStatusOption,
  type QueryVehicleDTO,
  type VehicleDTO,
  type VehicleVO,
} from '@/api/logistics'
import { getWarehouseEnabledList, type Warehouse } from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<VehicleVO, QueryVehicleDTO>(
  getVehiclePage,
  {
    plateNo: undefined,
    vehicleType: undefined,
    warehouseId: undefined,
    status: undefined,
  },
)

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const selection = ref<VehicleVO[]>([])
const statusModel = ref<string | number | boolean | undefined>(1)
const form = reactive<VehicleDTO>({
  id: undefined,
  plateNo: '',
  vehicleType: 1,
  maxLoad: undefined,
  maxVolume: undefined,
  warehouseId: '',
  status: 1,
})

const rules: FormRules<VehicleDTO> = {
  plateNo: [
    { required: true, message: '请输入车牌号', trigger: 'blur' },
    { max: 20, message: '车牌号最大支持20个字符', trigger: 'blur' },
  ],
  maxLoad: [{ required: true, message: '请输入最大载重', trigger: 'blur' }],
}

/** 仓库列表不分页，取一次本地翻名，避免逐行请求 */
const warehouseList = ref<Warehouse[]>([])

onMounted(async () => {
  warehouseList.value = await getWarehouseEnabledList().catch(() => [])
})

function warehouseName(id?: string) {
  if (!id) {
    return '-'
  }
  return warehouseList.value.find((item) => item.id === id)?.warehouseName ?? id
}

function handleSelectionChange(rows: VehicleVO[]) {
  selection.value = rows
}

function openCreate() {
  dialogTitle.value = '新增车辆'
  Object.assign(form, {
    id: undefined,
    plateNo: '',
    vehicleType: 1,
    maxLoad: undefined,
    maxVolume: undefined,
    warehouseId: '',
    status: 1,
  })
  statusModel.value = 1
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: VehicleVO) {
  dialogTitle.value = '编辑车辆'
  Object.assign(form, {
    id: row.id,
    plateNo: row.plateNo,
    vehicleType: row.vehicleType ?? 1,
    maxLoad: row.maxLoad,
    maxVolume: row.maxVolume,
    warehouseId: row.warehouseId ?? '',
    status: row.status ?? 1,
  })
  statusModel.value = row.status ?? 1
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const payload: VehicleDTO = {
      ...form,
      warehouseId: form.warehouseId || undefined,
      status: Number(statusModel.value),
    }
    if (payload.id) {
      await updateVehicle(payload)
      ElMessage.success('更新成功')
    } else {
      await createVehicle(payload)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(row: VehicleVO) {
  const target = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(`确认${target === 1 ? '启用' : '停用'}车辆【${row.plateNo}】吗？`, '提示', {
    type: 'warning',
  })
  await changeVehicleStatus(row.id, target)
  ElMessage.success('操作成功')
  load()
}

async function removeOne(row: VehicleVO) {
  await ElMessageBox.confirm(`确认删除车辆【${row.plateNo}】吗？`, '提示', { type: 'warning' })
  await deleteVehicles([row.id])
  ElMessage.success('删除成功')
  load()
}

async function removeBatch() {
  if (selection.value.length === 0) {
    ElMessage.warning('请先选择要删除的车辆')
    return
  }
  await ElMessageBox.confirm(`确认删除选中的 ${selection.value.length} 条车辆吗？`, '提示', { type: 'warning' })
  await deleteVehicles(selection.value.map((item) => item.id))
  ElMessage.success('删除成功')
  load()
}

function handleReset() {
  reset()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form :model="query" inline @submit.prevent>
        <el-form-item label="车牌号">
          <el-input v-model="query.plateNo" placeholder="请输入车牌号" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="车辆类型">
          <el-select v-model="query.vehicleType" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="item in VEHICLE_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属仓库">
          <el-select v-model="query.warehouseId" placeholder="全部" filterable clearable style="width: 180px">
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="`${item.warehouseName}（${item.warehouseCode}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="item in VEHICLE_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">车辆列表</span>
        <div>
          <el-button type="primary" @click="openCreate">
            <el-icon><Plus /></el-icon>新增车辆
          </el-button>
          <el-button type="danger" plain @click="removeBatch">
            <el-icon><Delete /></el-icon>批量删除
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="45" />
        <el-table-column prop="id" label="车辆ID" width="90" />
        <el-table-column prop="plateNo" label="车牌号" min-width="120" />
        <el-table-column label="车辆类型" width="110">
          <template #default="{ row }">{{ dictLabel(VEHICLE_TYPE_OPTIONS, row.vehicleType) }}</template>
        </el-table-column>
        <el-table-column prop="maxLoad" label="最大载重(kg)" width="120" />
        <el-table-column prop="maxVolume" label="最大容积(m³)" width="120" />
        <el-table-column label="所属仓库" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="vehicleStatusOption(row.status).tag">{{ vehicleStatusOption(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="toggleStatus(row)">{{ row.status === 1 ? '停用' : '启用' }}</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="removeOne(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px" @closed="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="车牌号" prop="plateNo">
          <el-input v-model="form.plateNo" placeholder="请输入车牌号" maxlength="20" />
        </el-form-item>
        <el-form-item label="车辆类型" prop="vehicleType">
          <el-select v-model="form.vehicleType" placeholder="请选择车辆类型" style="width: 100%">
            <el-option v-for="item in VEHICLE_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="最大载重(kg)" prop="maxLoad">
          <el-input-number v-model="form.maxLoad" :min="0" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="最大容积(m³)" prop="maxVolume">
          <el-input-number v-model="form.maxVolume" :min="0" :precision="2" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="所属仓库" prop="warehouseId">
          <el-select v-model="form.warehouseId" placeholder="请选择所属仓库" filterable clearable style="width: 100%">
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="`${item.warehouseName}（${item.warehouseCode}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="statusModel">
            <el-radio v-for="item in VEHICLE_STATUS_OPTIONS" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
