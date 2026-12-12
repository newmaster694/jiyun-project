<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  changeRunStatus,
  createDevice,
  deleteDevices,
  DEVICE_TYPE_OPTIONS,
  dictLabel,
  dictTag,
  getDevicePage,
  getWarehouseOptions,
  ONLINE_STATUS_OPTIONS,
  RUN_STATUS_OPTIONS,
  updateDevice,
  type DeviceDTO,
  type IotDevice,
  type QueryDeviceDTO,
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

const { loading, records, total, query, load, search, reset } = usePage<IotDevice, QueryDeviceDTO>(getDevicePage, {
  deviceCode: '',
  deviceName: '',
  deviceType: null,
  warehouseId: null,
  onlineStatus: null,
  runStatus: null,
})

const selection = ref<IotDevice[]>([])

const dialogVisible = ref(false)
const dialogTitle = ref('')
const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<DeviceDTO>({
  id: undefined,
  deviceCode: '',
  deviceName: '',
  deviceType: null,
  warehouseId: null,
  locationDesc: '',
  mcuModel: '',
  firmwareVer: '',
  ipAddress: '',
  mqttClientId: '',
  runStatus: 1,
  remark: '',
})

const rules: FormRules<DeviceDTO> = {
  deviceCode: [
    { required: true, message: '请输入设备编号', trigger: 'blur' },
    { max: 50, message: '设备编号最大支持50个字符', trigger: 'blur' },
  ],
  deviceName: [
    { required: true, message: '请输入设备名称', trigger: 'blur' },
    { max: 100, message: '设备名称最大支持100个字符', trigger: 'blur' },
  ],
  deviceType: [{ required: true, message: '请选择设备类型', trigger: 'change' }],
}

function openCreate() {
  dialogTitle.value = '登记设备'
  Object.assign(form, {
    id: undefined,
    deviceCode: '',
    deviceName: '',
    deviceType: null,
    warehouseId: null,
    locationDesc: '',
    mcuModel: '',
    firmwareVer: '',
    ipAddress: '',
    mqttClientId: '',
    runStatus: 1,
    remark: '',
  })
  dialogVisible.value = true
}

function openEdit(row: IotDevice) {
  dialogTitle.value = '编辑设备'
  Object.assign(form, {
    id: row.id,
    deviceCode: row.deviceCode,
    deviceName: row.deviceName,
    deviceType: row.deviceType,
    warehouseId: row.warehouseId,
    locationDesc: row.locationDesc ?? '',
    mcuModel: row.mcuModel ?? '',
    firmwareVer: row.firmwareVer ?? '',
    ipAddress: row.ipAddress ?? '',
    mqttClientId: row.mqttClientId ?? '',
    runStatus: row.runStatus,
    remark: row.remark ?? '',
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
      await updateDevice(form)
    } else {
      await createDevice(form)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row: IotDevice) {
  await ElMessageBox.confirm(`确认删除设备【${row.deviceName}】吗？`, '提示', { type: 'warning' })
  await deleteDevices([row.id])
  ElMessage.success('删除成功')
  load()
}

async function removeBatch() {
  const ids = selection.value.map((item) => item.id)
  await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 台设备吗？`, '提示', { type: 'warning' })
  await deleteDevices(ids)
  ElMessage.success('删除成功')
  load()
}

async function changeStatus(row: IotDevice, runStatus: number) {
  const label = dictLabel(RUN_STATUS_OPTIONS, runStatus)
  await ElMessageBox.confirm(`确认将设备【${row.deviceName}】运行状态变更为【${label}】吗？`, '提示', { type: 'warning' })
  await changeRunStatus(row.id, runStatus)
  ElMessage.success('操作成功')
  load()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent="search">
        <el-form-item label="设备编号">
          <el-input v-model="query.deviceCode" placeholder="请输入设备编号" clearable style="width: 160px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="设备名称">
          <el-input v-model="query.deviceName" placeholder="请输入设备名称" clearable style="width: 160px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="设备类型">
          <el-select v-model="query.deviceType" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="item in DEVICE_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属仓库">
          <el-select v-model="query.warehouseId" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="在线状态">
          <el-select v-model="query.onlineStatus" placeholder="全部" clearable style="width: 110px">
            <el-option v-for="item in ONLINE_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="运行状态">
          <el-select v-model="query.runStatus" placeholder="全部" clearable style="width: 110px">
            <el-option v-for="item in RUN_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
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
        <span class="title">设备列表</span>
        <div>
          <el-button v-role="[R.ADMIN, R.DEVICE_OPS]" type="primary" icon="Plus" @click="openCreate">登记设备</el-button>
          <el-button v-role="[R.ADMIN, R.DEVICE_OPS]" type="danger" icon="Delete" :disabled="selection.length === 0" @click="removeBatch">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="(rows: IotDevice[]) => (selection = rows)">
        <el-table-column type="selection" width="46" />
        <el-table-column prop="deviceCode" label="设备编号" min-width="110" />
        <el-table-column prop="deviceName" label="设备名称" min-width="130" show-overflow-tooltip />
        <el-table-column label="设备类型" width="100">
          <template #default="{ row }">{{ dictLabel(DEVICE_TYPE_OPTIONS, row.deviceType) }}</template>
        </el-table-column>
        <el-table-column label="所属仓库" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column prop="locationDesc" label="安装位置" min-width="130" show-overflow-tooltip />
        <el-table-column prop="firmwareVer" label="固件版本" width="100" />
        <el-table-column label="在线状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="dictTag(ONLINE_STATUS_OPTIONS, row.onlineStatus)">{{ dictLabel(ONLINE_STATUS_OPTIONS, row.onlineStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastOnlineAt" label="最后在线时间" width="165" />
        <el-table-column label="运行状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="dictTag(RUN_STATUS_OPTIONS, row.runStatus)">{{ dictLabel(RUN_STATUS_OPTIONS, row.runStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN, R.DEVICE_OPS]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-dropdown style="margin-left: 4px" @click.stop>
              <el-button link type="primary">
                变更运行状态<el-icon><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-for="item in RUN_STATUS_OPTIONS" :key="item.value" :disabled="item.value === row.runStatus" @click="changeStatus(row, item.value)">
                    {{ item.label }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-button v-role="[R.ADMIN, R.DEVICE_OPS]" link type="primary" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="640px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="设备编号" prop="deviceCode">
              <el-input v-model="form.deviceCode" placeholder="如 DEV-001" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设备名称" prop="deviceName">
              <el-input v-model="form.deviceName" placeholder="请输入设备名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设备类型" prop="deviceType">
              <el-select v-model="form.deviceType" placeholder="请选择设备类型" style="width: 100%">
                <el-option v-for="item in DEVICE_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属仓库" prop="warehouseId">
              <el-select v-model="form.warehouseId" placeholder="请选择仓库" clearable style="width: 100%">
                <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="MCU型号" prop="mcuModel">
              <el-input v-model="form.mcuModel" placeholder="如 STM32F103" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="固件版本" prop="firmwareVer">
              <el-input v-model="form.firmwareVer" placeholder="如 1.0.0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="IP地址" prop="ipAddress">
              <el-input v-model="form.ipAddress" placeholder="请输入IP地址" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="MQTT ClientId" prop="mqttClientId">
              <el-input v-model="form.mqttClientId" placeholder="请输入MQTT ClientId" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="运行状态" prop="runStatus">
              <el-select v-model="form.runStatus" placeholder="请选择运行状态" style="width: 100%">
                <el-option v-for="item in RUN_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="安装位置" prop="locationDesc">
              <el-input v-model="form.locationDesc" placeholder="请输入安装位置描述" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.DEVICE_OPS]" type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
