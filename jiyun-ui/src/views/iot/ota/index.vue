<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  createOta,
  dictLabel,
  dictTag,
  getDevicePage,
  getOtaDetails,
  getOtaPage,
  issueOta,
  OTA_PENDING,
  OTA_STATUS_OPTIONS,
  type IotDevice,
  type IotDeviceOta,
  type OtaCreateDTO,
  type QueryOtaDTO,
} from '@/api/iot'
import { ROLE_CODES as R } from '@/utils/roles'
const devices = ref<IotDevice[]>([])

onMounted(async () => {
  const res = await getDevicePage({ number: 1, limit: 100 })
  devices.value = res.records
})

function deviceLabel(id: string | null): string {
  const device = devices.value.find((item) => item.id === id)
  return device ? `${device.deviceName}（${device.deviceCode}）` : String(id ?? '-')
}

const { loading, records, total, query, load, search, reset } = usePage<IotDeviceOta, QueryOtaDTO>(getOtaPage, {
  deviceId: null,
  status: null,
})

const createVisible = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<OtaCreateDTO>({
  deviceId: null,
  targetVer: '',
  firmwareUrl: '',
})

const rules: FormRules<OtaCreateDTO> = {
  deviceId: [{ required: true, message: '请选择设备', trigger: 'change' }],
  targetVer: [
    { required: true, message: '请输入目标固件版本', trigger: 'blur' },
    { max: 30, message: '固件版本最大支持30个字符', trigger: 'blur' },
  ],
  firmwareUrl: [
    { required: true, message: '请输入固件包地址', trigger: 'blur' },
    { max: 255, message: '固件包地址最大支持255个字符', trigger: 'blur' },
  ],
}

function openCreate() {
  Object.assign(form, { deviceId: null, targetVer: '', firmwareUrl: '' })
  createVisible.value = true
}

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    await createOta(form)
    ElMessage.success('创建成功')
    createVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function issue(row: IotDeviceOta) {
  await ElMessageBox.confirm(`确认向设备【${deviceLabel(row.deviceId)}】下发升级到版本【${row.targetVer}】的指令吗？`, '提示', { type: 'warning' })
  await issueOta(row.id)
  ElMessage.success('下发成功')
  load()
}

const detailVisible = ref(false)
const detail = ref<IotDeviceOta | null>(null)
const detailLoading = ref(false)

async function openDetail(row: IotDeviceOta) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getOtaDetails(row.id)
  } finally {
    detailLoading.value = false
  }
}

const detailDeviceLabel = computed(() => (detail.value ? deviceLabel(detail.value.deviceId) : '-'))
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent="search">
        <el-form-item label="设备">
          <el-select v-model="query.deviceId" placeholder="全部" clearable filterable style="width: 220px">
            <el-option v-for="item in devices" :key="item.id" :label="`${item.deviceName}（${item.deviceCode}）`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="升级状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="item in OTA_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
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
        <span class="title">OTA 升级任务</span>
        <el-button v-role="[R.ADMIN, R.DEVICE_OPS]" type="primary" icon="Plus" @click="openCreate">创建升级任务</el-button>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="id" label="任务ID" width="90" />
        <el-table-column label="目标设备" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceLabel(row.deviceId) }}</template>
        </el-table-column>
        <el-table-column prop="targetVer" label="目标固件版本" width="120" />
        <el-table-column prop="firmwareUrl" label="固件包地址" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="dictTag(OTA_STATUS_OPTIONS, row.status)">{{ dictLabel(OTA_STATUS_OPTIONS, row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="issuedAt" label="下发时间" width="165" />
        <el-table-column prop="finishedAt" label="完成时间" width="165" />
        <el-table-column prop="failReason" label="失败原因" min-width="140" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="165" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN, R.DEVICE_OPS]" v-if="row.status === OTA_PENDING" link type="primary" @click="issue(row)">下发</el-button>
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="createVisible" title="创建升级任务" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="目标设备" prop="deviceId">
          <el-select v-model="form.deviceId" placeholder="请选择设备" filterable style="width: 100%">
            <el-option v-for="item in devices" :key="item.id" :label="`${item.deviceName}（${item.deviceCode}）`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标固件版本" prop="targetVer">
          <el-input v-model="form.targetVer" placeholder="如 1.1.0" />
        </el-form-item>
        <el-form-item label="固件包地址" prop="firmwareUrl">
          <el-input v-model="form.firmwareUrl" placeholder="请输入固件包下载地址" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.DEVICE_OPS]" type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="升级任务详情" width="620px">
      <el-descriptions v-loading="detailLoading" :column="2" border>
        <el-descriptions-item label="任务ID">{{ detail?.id ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="目标设备">{{ detailDeviceLabel }}</el-descriptions-item>
        <el-descriptions-item label="目标固件版本">{{ detail?.targetVer ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag v-if="detail" :type="dictTag(OTA_STATUS_OPTIONS, detail.status)">{{ dictLabel(OTA_STATUS_OPTIONS, detail.status) }}</el-tag>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="固件包地址" :span="2">{{ detail?.firmwareUrl ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="下发MQTT主题" :span="2">{{ detail?.cmdTopic ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="下发时间">{{ detail?.issuedAt ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="完成时间">{{ detail?.finishedAt ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="失败原因" :span="2">{{ detail?.failReason ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ detail?.createTime ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ detail?.updateTime ?? '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>
