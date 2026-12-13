<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  RIDER_WORK_STATUS_OPTIONS,
  changeRiderWorkStatus,
  createRider,
  deleteRiders,
  getRiderPage,
  getVehiclePage,
  reportRiderLocation,
  riderWorkStatusOption,
  updateRider,
  type QueryRiderDTO,
  type RiderDTO,
  type RiderForm,
  type RiderLocationForm,
  type RiderVO,
  type VehicleVO,
} from '@/api/logistics'
import { getWarehouseEnabledList, type Warehouse } from '@/api/wms'
import { getUserBrief, getUserOptions, type UserOption } from '@/api/system'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<RiderVO, QueryRiderDTO>(getRiderPage, {
  riderName: undefined,
  phone: undefined,
  warehouseId: undefined,
  workStatus: undefined,
})

const vehicleOptions = ref<VehicleVO[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const selection = ref<RiderVO[]>([])

const statusVisible = ref(false)
const statusSubmitting = ref(false)
const statusTarget = ref<RiderVO>()
const statusValue = ref<string | number | boolean | undefined>(0)

const locationVisible = ref(false)
const locationSubmitting = ref(false)
const locationFormRef = ref<FormInstance>()
const locationForm = reactive<RiderLocationForm>({ riderId: '', lng: 0, lat: 0 })

const form = reactive<RiderForm>({
  id: undefined,
  userId: '',
  riderName: '',
  phone: '',
  vehicleId: undefined,
  warehouseId: '',
  workStatus: 0,
})

const rules: FormRules<RiderForm> = {
  riderName: [
    { required: true, message: '请输入骑手姓名', trigger: 'blur' },
    { max: 50, message: '骑手姓名最大支持50个字符', trigger: 'blur' },
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
}

const locationRules: FormRules<RiderLocationForm> = {
  lng: [{ required: true, message: '请输入经度', trigger: 'blur' }],
  lat: [{ required: true, message: '请输入纬度', trigger: 'blur' }],
}

/** 仓库列表不分页，取一次本地翻名，避免逐行请求 */
const warehouseList = ref<Warehouse[]>([])

function warehouseName(id?: string) {
  if (!id) {
    return '-'
  }
  return warehouseList.value.find((item) => item.id === id)?.warehouseName ?? id
}

/** 骑手账号通常同时是仓管员，候选量可能很大，选择器走远程搜索而不是把名册全拉下来 */
const managerOptions = ref<UserOption[]>([])
const managerLoading = ref(false)
/** 已选中但不在搜索结果里的账号要补进选项，否则选择器只显示主键 */
const boundManager = ref<UserOption>()

function searchManagers(keyword: string) {
  managerLoading.value = true
  getUserOptions(R.WAREHOUSE_MANAGER, keyword || undefined)
    .then((list) => {
      managerOptions.value = list
    })
    .catch(() => {
      managerOptions.value = []
    })
    .finally(() => {
      managerLoading.value = false
    })
}

function managerOptionsFor() {
  const bound = boundManager.value
  if (!bound || managerOptions.value.some((item) => item.id === bound.id)) {
    return managerOptions.value
  }
  return [bound, ...managerOptions.value]
}

async function loadBoundManager(userId?: string) {
  boundManager.value = undefined
  if (!userId) {
    return
  }
  const list = await getUserBrief([userId]).catch(() => [])
  boundManager.value = list[0]
}

onMounted(async () => {
  const res = await getVehiclePage({ number: 1, limit: 100 }).catch(() => undefined)
  vehicleOptions.value = res?.records ?? []
  warehouseList.value = await getWarehouseEnabledList().catch(() => [])
})

function handleSelectionChange(rows: RiderVO[]) {
  selection.value = rows
}

function openCreate() {
  dialogTitle.value = '新增骑手'
  Object.assign(form, {
    id: undefined,
    userId: '',
    riderName: '',
    phone: '',
    vehicleId: undefined,
    warehouseId: '',
    workStatus: 0,
  })
  boundManager.value = undefined
  searchManagers('')
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: RiderVO) {
  dialogTitle.value = '编辑骑手'
  Object.assign(form, {
    id: row.id,
    userId: row.userId ?? '',
    riderName: row.riderName,
    phone: row.phone,
    vehicleId: row.vehicleId,
    warehouseId: row.warehouseId ?? '',
    workStatus: row.workStatus,
  })
  searchManagers('')
  loadBoundManager(row.userId)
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
    const payload: RiderDTO = {
      id: form.id,
      userId: form.userId || undefined,
      riderName: form.riderName,
      phone: form.phone,
      vehicleId: form.vehicleId || undefined,
      warehouseId: form.warehouseId || undefined,
      workStatus: Number(form.workStatus),
    }
    if (payload.id) {
      await updateRider(payload)
      ElMessage.success('更新成功')
    } else {
      await createRider(payload)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

function openStatus(row: RiderVO) {
  statusTarget.value = row
  statusValue.value = row.workStatus
  statusVisible.value = true
}

async function submitStatus() {
  if (!statusTarget.value) {
    return
  }
  statusSubmitting.value = true
  try {
    await changeRiderWorkStatus(statusTarget.value.id, Number(statusValue.value))
    ElMessage.success('操作成功')
    statusVisible.value = false
    load()
  } finally {
    statusSubmitting.value = false
  }
}

function openLocation(row: RiderVO) {
  Object.assign(locationForm, { riderId: row.id, lng: row.curLng ?? 0, lat: row.curLat ?? 0 })
  locationVisible.value = true
  locationFormRef.value?.clearValidate()
}

async function submitLocation() {
  const valid = await locationFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  locationSubmitting.value = true
  try {
    await reportRiderLocation({
      riderId: locationForm.riderId,
      lng: Number(locationForm.lng),
      lat: Number(locationForm.lat),
    })
    ElMessage.success('位置已更新')
    locationVisible.value = false
    load()
  } finally {
    locationSubmitting.value = false
  }
}

async function removeOne(row: RiderVO) {
  await ElMessageBox.confirm(`确认删除骑手【${row.riderName}】吗？`, '提示', { type: 'warning' })
  await deleteRiders([row.id])
  ElMessage.success('删除成功')
  load()
}

async function removeBatch() {
  if (selection.value.length === 0) {
    ElMessage.warning('请先选择要删除的骑手')
    return
  }
  await ElMessageBox.confirm(`确认删除选中的 ${selection.value.length} 名骑手吗？`, '提示', { type: 'warning' })
  await deleteRiders(selection.value.map((item) => item.id))
  ElMessage.success('删除成功')
  load()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form :model="query" inline @submit.prevent>
        <el-form-item label="骑手姓名">
          <el-input v-model="query.riderName" placeholder="请输入骑手姓名" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="query.phone" placeholder="请输入手机号" clearable style="width: 150px" />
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
        <el-form-item label="工作状态">
          <el-select v-model="query.workStatus" placeholder="全部" clearable style="width: 130px">
            <el-option
              v-for="item in RIDER_WORK_STATUS_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">骑手列表</span>
        <div>
          <el-button type="primary" @click="openCreate">
            <el-icon><Plus /></el-icon>新增骑手
          </el-button>
          <el-button type="danger" plain @click="removeBatch">
            <el-icon><Delete /></el-icon>批量删除
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="45" />
        <el-table-column prop="id" label="骑手ID" width="90" />
        <el-table-column prop="riderName" label="姓名" min-width="100" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="绑定车辆" min-width="120">
          <template #default="{ row }">
            {{ vehicleOptions.find((item) => item.id === row.vehicleId)?.plateNo ?? row.vehicleId ?? '-' }}
          </template>
        </el-table-column>
        <el-table-column label="所属仓库" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column label="当前位置(经/纬)" width="180">
          <template #default="{ row }">
            {{ row.curLng ?? '-' }} , {{ row.curLat ?? '-' }}
          </template>
        </el-table-column>
        <el-table-column label="工作状态" width="100">
          <template #default="{ row }">
            <el-tag :type="riderWorkStatusOption(row.workStatus).tag">
              {{ riderWorkStatusOption(row.workStatus).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openStatus(row)">变更状态</el-button>
            <el-button link type="primary" @click="openLocation(row)">位置上报</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="removeOne(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="骑手姓名" prop="riderName">
          <el-input v-model="form.riderName" placeholder="请输入骑手姓名" maxlength="50" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="关联用户" prop="userId">
          <el-select
            v-model="form.userId"
            placeholder="搜索用户名或姓名，可空"
            filterable
            remote
            clearable
            :remote-method="searchManagers"
            :loading="managerLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in managerOptionsFor()"
              :key="item.id"
              :label="`${item.realName || item.username}（${item.username}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="绑定车辆" prop="vehicleId">
          <el-select v-model="form.vehicleId" placeholder="请选择车辆" clearable style="width: 100%">
            <el-option v-for="item in vehicleOptions" :key="item.id" :label="item.plateNo" :value="item.id" />
          </el-select>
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
        <el-form-item label="工作状态" prop="workStatus">
          <el-radio-group v-model="form.workStatus">
            <el-radio v-for="item in RIDER_WORK_STATUS_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="statusVisible" title="变更工作状态" width="420px">
      <el-form label-width="90px">
        <el-form-item label="骑手">
          <span>{{ statusTarget?.riderName }}</span>
        </el-form-item>
        <el-form-item label="工作状态">
          <el-radio-group v-model="statusValue">
            <el-radio v-for="item in RIDER_WORK_STATUS_OPTIONS" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="statusSubmitting" @click="submitStatus">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="locationVisible" title="骑手位置上报" width="420px">
      <el-form ref="locationFormRef" :model="locationForm" :rules="locationRules" label-width="90px">
        <el-form-item label="经度" prop="lng">
          <el-input-number v-model="locationForm.lng" :min="-180" :max="180" :precision="6" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="纬度" prop="lat">
          <el-input-number v-model="locationForm.lat" :min="-90" :max="90" :precision="6" :controls="false" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="locationVisible = false">取消</el-button>
        <el-button type="primary" :loading="locationSubmitting" @click="submitLocation">上报</el-button>
      </template>
    </el-dialog>
  </div>
</template>
