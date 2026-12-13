<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  changeSortChannelStatus,
  createSortChannel,
  deleteSortChannels,
  getSortChannelList,
  SORT_CHANNEL_STATUS,
  updateSortChannel,
  type SortChannel,
  type SortChannelDTO,
} from '@/api/wms'
import { getDevice, getDevicePage, type IotDevice } from '@/api/iot'
import { ROLE_CODES as R } from '@/utils/roles'
/** iot_device.device_type：3 = 分拣执行，也就是挂分拣通道的那台 STM32 */
const SORT_DEVICE_TYPE = 3

const deviceId = ref('')
const loading = ref(false)
const records = ref<SortChannel[]>([])
const queried = ref(false)

/** 分拣设备一次性拉 100 条，页面只让选不让填主键 */
const sortDevices = ref<IotDevice[]>([])
/** 不在这一百条里的设备 id 单独补查后缓存，null 表示设备已经不存在了 */
const deviceCache = reactive<Record<string, IotDevice | null>>({})

onMounted(async () => {
  sortDevices.value = await getDevicePage({ deviceType: SORT_DEVICE_TYPE, number: 1, limit: 100 }).then(
    (res) => res.records,
    () => [],
  )
})

function deviceLabel(id?: string) {
  if (!id) {
    return '-'
  }
  const device = sortDevices.value.find((item) => item.id === id) ?? deviceCache[id] ?? undefined
  return device ? `${device.deviceName}（${device.deviceCode}）` : id
}

/** 已选中但没加载到列表里的设备要补进选项，否则选择器只显示主键 */
function deviceOptionsFor(selectedId?: string) {
  const options = sortDevices.value.map((item) => ({
    id: item.id,
    label: `${item.deviceName}（${item.deviceCode}）`,
  }))
  if (selectedId && !options.some((item) => item.id === selectedId)) {
    options.unshift({ id: selectedId, label: deviceLabel(selectedId) })
  }
  return options
}

/** 按当前出现过的 id 补查设备名并缓存，避免逐行请求；查过的 id（含查不到的）不再重复请求 */
async function resolveDevices(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter(
    (id) => !(id in deviceCache) && !sortDevices.value.some((item) => item.id === id),
  )
  await Promise.all(
    pending.map((id) =>
      getDevice(id).then(
        (device) => {
          deviceCache[id] = device
        },
        () => {
          deviceCache[id] = null
        },
      ),
    ),
  )
}

async function search() {
  if (!deviceId.value) {
    ElMessage.warning('请先选择分拣设备')
    return
  }
  loading.value = true
  try {
    records.value = await getSortChannelList(deviceId.value)
    queried.value = true
  } finally {
    loading.value = false
  }
}

const selection = ref<SortChannel[]>([])

function handleSelectionChange(rows: SortChannel[]) {
  selection.value = rows
}

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()

function emptyForm(): SortChannelDTO {
  return {
    id: undefined,
    deviceId: deviceId.value || undefined,
    channelNo: undefined,
    channelName: '',
    destRule: '',
    status: SORT_CHANNEL_STATUS.ENABLED,
  }
}

const form = reactive<SortChannelDTO>(emptyForm())

watch(records, (rows) => resolveDevices(rows.map((row) => row.deviceId)))
watch([deviceId, () => form.deviceId], ([searchId, bindId]) => resolveDevices([searchId, bindId]))

const rules: FormRules<SortChannelDTO> = {
  deviceId: [{ required: true, message: '请选择分拣设备', trigger: 'change' }],
  channelNo: [{ required: true, message: '请选择通道号', trigger: 'change' }],
  channelName: [
    { required: true, message: '请输入通道名称', trigger: 'blur' },
    { max: 50, message: '通道名称最大支持50个字符', trigger: 'blur' },
  ],
  destRule: [{ max: 255, message: '分拣规则最大支持255个字符', trigger: 'blur' }],
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialogTitle.value = '新增分拣通道'
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: SortChannel) {
  Object.assign(form, {
    id: row.id,
    deviceId: row.deviceId,
    channelNo: row.channelNo,
    channelName: row.channelName,
    destRule: row.destRule ?? '',
    status: row.status,
  })
  dialogTitle.value = '编辑分拣通道'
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
      await updateSortChannel(form)
      ElMessage.success('更新成功')
    } else {
      await createSortChannel(form)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    if (queried.value) {
      search()
    }
  } finally {
    submitting.value = false
  }
}

async function handleStatusChange(row: SortChannel, status: number) {
  const previous = status === SORT_CHANNEL_STATUS.ENABLED ? SORT_CHANNEL_STATUS.DISABLED : SORT_CHANNEL_STATUS.ENABLED
  try {
    await ElMessageBox.confirm(
      `确认${status === SORT_CHANNEL_STATUS.ENABLED ? '启用' : '停用'}通道【${row.channelName}】吗？`,
      '提示',
      { type: 'warning' },
    )
    await changeSortChannelStatus(row.id, status)
    ElMessage.success('操作成功')
    search()
  } catch {
    row.status = previous
  }
}

async function handleDelete(row: SortChannel) {
  try {
    await ElMessageBox.confirm(`确认删除通道【${row.channelName}】吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteSortChannels([row.id])
  ElMessage.success('删除成功')
  search()
}

async function handleBatchDelete() {
  if (selection.value.length === 0) {
    ElMessage.warning('请先勾选要删除的通道')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除选中的 ${selection.value.length} 个通道吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteSortChannels(selection.value.map((item) => item.id))
  ElMessage.success('删除成功')
  search()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card">
      <el-form inline @submit.prevent>
        <el-form-item label="分拣设备">
          <el-select v-model="deviceId" placeholder="请选择分拣设备" filterable clearable style="width: 240px">
            <el-option v-for="item in deviceOptionsFor(deviceId)" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search()">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <div class="table-toolbar">
        <span class="title">分拣通道列表</span>
        <div>
          <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" icon="Plus" @click="openCreate">新增</el-button>
          <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="danger" icon="Delete" @click="handleBatchDelete">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column label="设备" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceLabel(row.deviceId) }}</template>
        </el-table-column>
        <el-table-column prop="channelNo" label="通道号" width="80" />
        <el-table-column prop="channelName" label="通道名称" min-width="130" show-overflow-tooltip />
        <el-table-column prop="destRule" label="分拣规则" min-width="180" show-overflow-tooltip />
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
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="分拣设备" prop="deviceId">
          <el-select v-model="form.deviceId" placeholder="请选择分拣设备" filterable clearable style="width: 100%">
            <el-option v-for="item in deviceOptionsFor(form.deviceId)" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="通道号" prop="channelNo">
          <el-select v-model="form.channelNo" placeholder="请选择通道号" style="width: 100%">
            <el-option label="1号通道" :value="1" />
            <el-option label="2号通道" :value="2" />
            <el-option label="3号通道" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="通道名称" prop="channelName">
          <el-input v-model="form.channelName" placeholder="请输入通道名称" />
        </el-form-item>
        <el-form-item label="分拣规则" prop="destRule">
          <el-input v-model="form.destRule" type="textarea" :rows="3" maxlength="255" placeholder="目的地/品类匹配说明" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="SORT_CHANNEL_STATUS.ENABLED">可用</el-radio>
            <el-radio :value="SORT_CHANNEL_STATUS.DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
