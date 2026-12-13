<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadUserFile } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  adjustStock,
  createInventory,
  deleteInventory,
  downloadInventoryTemplate,
  getLocationPage,
  getInventoryPage,
  getSafetyAlerts,
  getWarehouseEnabledList,
  importInventory,
  stockIn,
  stockOut,
  transferStock,
  updateInventory,
  type ImportResultVO,
  type InventoryDTO,
  type InventoryVO,
  type Location,
  type QueryInventoryDTO,
  type Warehouse,
} from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
import { getParcelPage, type ParcelVO } from '@/api/order'
const { loading, records, total, query, load, search, reset } = usePage<InventoryVO, QueryInventoryDTO>(
  getInventoryPage,
  { warehouseId: undefined, skuCode: '', skuName: '', category: '', belowSafety: undefined },
)

const warehouses = ref<Warehouse[]>([])

onMounted(async () => {
  warehouses.value = await getWarehouseEnabledList()
})

async function fetchLocations(warehouseId?: string): Promise<Location[]> {
  const res = await getLocationPage({ number: 1, limit: 100, warehouseId })
  return res.records
}

const archiveVisible = ref(false)
const archiveTitle = ref('')
const archiveSubmitting = ref(false)
const archiveFormRef = ref<FormInstance>()
const archiveWarehouseId = ref<string>()
const archiveLocationOptions = ref<Location[]>([])
const isEdit = ref(false)

function emptyArchiveForm(): InventoryDTO {
  return {
    id: undefined,
    locationId: undefined,
    skuCode: '',
    skuName: '',
    category: '',
    quantity: 0,
    safetyStock: 0,
    unit: '',
    totalWeight: undefined,
  }
}

const archiveForm = reactive<InventoryDTO>(emptyArchiveForm())

const archiveRules: FormRules<InventoryDTO> = {
  locationId: [{ required: true, message: '请选择库位', trigger: 'change' }],
  skuCode: [
    { required: true, message: '请输入SKU编码', trigger: 'blur' },
    { max: 50, message: 'SKU编码最大支持50个字符', trigger: 'blur' },
  ],
  skuName: [
    { required: true, message: '请输入SKU名称', trigger: 'blur' },
    { max: 100, message: 'SKU名称最大支持100个字符', trigger: 'blur' },
  ],
  category: [{ max: 50, message: '品类最大支持50个字符', trigger: 'blur' }],
  unit: [{ max: 10, message: '单位最大支持10个字符', trigger: 'blur' }],
}

async function handleArchiveWarehouseChange(warehouseId?: string) {
  archiveForm.locationId = undefined
  archiveLocationOptions.value = warehouseId ? await fetchLocations(warehouseId) : []
}

function openCreate() {
  isEdit.value = false
  Object.assign(archiveForm, emptyArchiveForm())
  archiveWarehouseId.value = undefined
  archiveLocationOptions.value = []
  archiveTitle.value = '库存建档'
  archiveVisible.value = true
  archiveFormRef.value?.clearValidate()
}

function openEdit(row: InventoryVO) {
  isEdit.value = true
  Object.assign(archiveForm, {
    id: row.id,
    locationId: row.locationId,
    skuCode: row.skuCode,
    skuName: row.skuName,
    category: row.category ?? '',
    quantity: row.quantity,
    safetyStock: row.safetyStock ?? 0,
    unit: row.unit ?? '',
    totalWeight: row.totalWeight ?? undefined,
  })
  archiveWarehouseId.value = row.warehouseId
  archiveLocationOptions.value = []
  fetchLocations(row.warehouseId).then((list) => {
    archiveLocationOptions.value = list
  })
  archiveTitle.value = '编辑库存档案'
  archiveVisible.value = true
  archiveFormRef.value?.clearValidate()
}

async function handleArchiveSubmit() {
  const valid = await archiveFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  archiveSubmitting.value = true
  try {
    if (isEdit.value) {
      await updateInventory(archiveForm)
      ElMessage.success('更新成功')
    } else {
      await createInventory(archiveForm)
      ElMessage.success('建档成功')
    }
    archiveVisible.value = false
    load()
  } finally {
    archiveSubmitting.value = false
  }
}

async function handleDelete(row: InventoryVO) {
  try {
    await ElMessageBox.confirm(`确认删除库存档案【${row.skuName}】吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteInventory(row.id)
  ElMessage.success('删除成功')
  load()
}

const changeVisible = ref(false)
const changeSubmitting = ref(false)
const changeFormRef = ref<FormInstance>()
const changeMode = ref<'in' | 'out'>('in')
const changeCurrent = ref<InventoryVO>()

const changeForm = reactive({
  inventoryId: undefined as string | undefined,
  quantity: 1,
  parcelId: '',
  remark: '',
})

/** 关联包裹是选填项，按包裹编号远程搜索而不是手填主键 */
const parcelOptions = ref<ParcelVO[]>([])
const parcelLoading = ref(false)

function searchParcels(keyword: string) {
  parcelLoading.value = true
  getParcelPage({ number: 1, limit: 50, parcelNo: keyword || undefined })
    .then((page) => {
      parcelOptions.value = page.records
    })
    .catch(() => {
      parcelOptions.value = []
    })
    .finally(() => {
      parcelLoading.value = false
    })
}

const changeRules: FormRules = {
  quantity: [{ required: true, type: 'number', min: 1, message: '数量最小为1', trigger: 'blur' }],
}

function openChange(row: InventoryVO, mode: 'in' | 'out') {
  changeMode.value = mode
  changeCurrent.value = row
  Object.assign(changeForm, { inventoryId: row.id, quantity: 1, parcelId: '', remark: '' })
  searchParcels('')
  changeVisible.value = true
  changeFormRef.value?.clearValidate()
}

async function handleChangeSubmit() {
  const valid = await changeFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  changeSubmitting.value = true
  try {
    const data = {
      inventoryId: changeForm.inventoryId,
      quantity: changeForm.quantity,
      parcelId: changeForm.parcelId || undefined,
      remark: changeForm.remark || undefined,
    }
    if (changeMode.value === 'in') {
      await stockIn(data)
      ElMessage.success('入库成功')
    } else {
      await stockOut(data)
      ElMessage.success('出库成功')
    }
    changeVisible.value = false
    load()
  } finally {
    changeSubmitting.value = false
  }
}

const transferVisible = ref(false)
const transferSubmitting = ref(false)
const transferFormRef = ref<FormInstance>()
const transferCurrent = ref<InventoryVO>()
const transferWarehouseId = ref<string>()
const transferLocationOptions = ref<Location[]>([])

const transferForm = reactive({
  fromInventoryId: undefined as string | undefined,
  toLocationId: undefined as string | undefined,
  quantity: 1,
  remark: '',
})

const transferRules: FormRules = {
  toLocationId: [{ required: true, message: '请选择目标库位', trigger: 'change' }],
  quantity: [{ required: true, type: 'number', min: 1, message: '数量最小为1', trigger: 'blur' }],
}

function openTransfer(row: InventoryVO) {
  transferCurrent.value = row
  transferWarehouseId.value = row.warehouseId
  Object.assign(transferForm, { fromInventoryId: row.id, toLocationId: undefined, quantity: 1, remark: '' })
  transferLocationOptions.value = []
  fetchLocations(row.warehouseId).then((list) => {
    transferLocationOptions.value = list.filter((item) => item.id !== row.locationId)
  })
  transferVisible.value = true
  transferFormRef.value?.clearValidate()
}

async function handleTransferWarehouseChange(warehouseId?: string) {
  transferForm.toLocationId = undefined
  const list = warehouseId ? await fetchLocations(warehouseId) : []
  transferLocationOptions.value = transferCurrent.value
    ? list.filter((item) => item.id !== transferCurrent.value?.locationId)
    : list
}

async function handleTransferSubmit() {
  const valid = await transferFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  transferSubmitting.value = true
  try {
    await transferStock({
      fromInventoryId: transferForm.fromInventoryId,
      toLocationId: transferForm.toLocationId,
      quantity: transferForm.quantity,
      remark: transferForm.remark || undefined,
    })
    ElMessage.success('移库成功')
    transferVisible.value = false
    load()
  } finally {
    transferSubmitting.value = false
  }
}

const adjustVisible = ref(false)
const adjustSubmitting = ref(false)
const adjustFormRef = ref<FormInstance>()
const adjustCurrent = ref<InventoryVO>()

const adjustForm = reactive({
  inventoryId: undefined as string | undefined,
  actualQuantity: 0,
  remark: '',
})

const adjustRules: FormRules = {
  actualQuantity: [{ required: true, type: 'number', min: 0, message: '实盘数量不能为负数', trigger: 'blur' }],
}

function openAdjust(row: InventoryVO) {
  adjustCurrent.value = row
  Object.assign(adjustForm, { inventoryId: row.id, actualQuantity: row.quantity, remark: '' })
  adjustVisible.value = true
  adjustFormRef.value?.clearValidate()
}

async function handleAdjustSubmit() {
  const valid = await adjustFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  adjustSubmitting.value = true
  try {
    await adjustStock({
      inventoryId: adjustForm.inventoryId,
      actualQuantity: adjustForm.actualQuantity,
      remark: adjustForm.remark || undefined,
    })
    ElMessage.success('盘点调整成功')
    adjustVisible.value = false
    load()
  } finally {
    adjustSubmitting.value = false
  }
}

const importVisible = ref(false)
const importSubmitting = ref(false)
const fileList = ref<UploadUserFile[]>([])
const importResult = ref<ImportResultVO>()

function openImport() {
  fileList.value = []
  importResult.value = undefined
  importVisible.value = true
}

function handleTemplateDownload() {
  downloadInventoryTemplate()
}

async function handleImportSubmit() {
  const raw = fileList.value[0]?.raw
  if (!raw) {
    ElMessage.warning('请先选择要导入的Excel文件')
    return
  }
  const formData = new FormData()
  formData.append('file', raw)
  importSubmitting.value = true
  try {
    importResult.value = await importInventory(formData)
    ElMessage.success('导入完成')
    load()
  } finally {
    importSubmitting.value = false
  }
}

const alertVisible = ref(false)
const alertLoading = ref(false)
const alertWarehouseId = ref<string>()
const alertRecords = ref<InventoryVO[]>([])

async function loadAlerts() {
  alertLoading.value = true
  try {
    alertRecords.value = await getSafetyAlerts(alertWarehouseId.value || undefined)
  } finally {
    alertLoading.value = false
  }
}

function openAlerts() {
  alertWarehouseId.value = undefined
  alertVisible.value = true
  loadAlerts()
}

function handleAlertReplenish(row: InventoryVO) {
  alertVisible.value = false
  openChange(row, 'in')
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
        <el-form-item label="SKU编码">
          <el-input v-model="query.skuCode" placeholder="请输入SKU编码" clearable @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="SKU名称">
          <el-input v-model="query.skuName" placeholder="请输入SKU名称" clearable @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="品类">
          <el-input v-model="query.category" placeholder="请输入品类" clearable style="width: 130px" @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="安全库存">
          <el-select v-model="query.belowSafety" placeholder="全部" clearable style="width: 140px">
            <el-option label="低于安全库存" :value="true" />
            <el-option label="不低于安全库存" :value="false" />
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
        <span class="title">库存列表</span>
        <div>
          <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" icon="Plus" @click="openCreate">库存建档</el-button>
          <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="warning" icon="Upload" @click="openImport">Excel导入</el-button>
          <el-button type="danger" icon="Bell" @click="openAlerts">安全库存告警</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="warehouseName" label="仓库" min-width="120" show-overflow-tooltip />
        <el-table-column prop="locationCode" label="库位" min-width="110" show-overflow-tooltip />
        <el-table-column prop="skuCode" label="SKU编码" min-width="120" show-overflow-tooltip />
        <el-table-column prop="skuName" label="SKU名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="category" label="品类" width="100" show-overflow-tooltip />
        <el-table-column prop="quantity" label="库存数量" width="90" />
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column prop="totalWeight" label="总重(kg)" width="100" />
        <el-table-column prop="safetyStock" label="安全库存" width="90" />
        <el-table-column label="库存状态" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.belowSafety" type="danger">低于安全库存</el-tag>
            <el-tag v-else type="success">正常</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" width="170" />
        <el-table-column label="操作" width="290" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openChange(row, 'in')">入库</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openChange(row, 'out')">出库</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openTransfer(row)">移库</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openAdjust(row)">盘点</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="archiveVisible" :title="archiveTitle" width="560px" destroy-on-close>
      <el-form ref="archiveFormRef" :model="archiveForm" :rules="archiveRules" label-width="100px">
        <el-form-item label="所属仓库">
          <el-select
            v-model="archiveWarehouseId"
            placeholder="请选择仓库"
            clearable
            filterable
            style="width: 100%"
            :disabled="isEdit"
            @change="handleArchiveWarehouseChange"
          >
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="库位" prop="locationId">
          <el-select
            v-model="archiveForm.locationId"
            placeholder="请先选择仓库再选择库位"
            filterable
            style="width: 100%"
            :disabled="isEdit"
          >
            <el-option v-for="item in archiveLocationOptions" :key="item.id" :label="item.locationCode" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="SKU编码" prop="skuCode">
          <el-input v-model="archiveForm.skuCode" placeholder="请输入SKU编码" />
        </el-form-item>
        <el-form-item label="SKU名称" prop="skuName">
          <el-input v-model="archiveForm.skuName" placeholder="请输入SKU名称" />
        </el-form-item>
        <el-form-item label="品类" prop="category">
          <el-input v-model="archiveForm.category" placeholder="请输入品类" />
        </el-form-item>
        <el-form-item label="库存数量" prop="quantity">
          <el-input-number v-model="archiveForm.quantity" :min="0" :precision="0" style="width: 100%" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="安全库存" prop="safetyStock">
          <el-input-number v-model="archiveForm.safetyStock" :min="0" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="单位" prop="unit">
          <el-input v-model="archiveForm.unit" placeholder="如 件/箱/kg" />
        </el-form-item>
        <el-form-item label="总重(kg)" prop="totalWeight">
          <el-input-number v-model="archiveForm.totalWeight" :min="0" :precision="3" :controls="false" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="archiveVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="archiveSubmitting" @click="handleArchiveSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="changeVisible"
      :title="changeMode === 'in' ? '入库' : '出库'"
      width="480px"
      destroy-on-close
    >
      <el-descriptions v-if="changeCurrent" :column="1" border class="change-desc">
        <el-descriptions-item label="SKU">{{ changeCurrent.skuCode }} / {{ changeCurrent.skuName }}</el-descriptions-item>
        <el-descriptions-item label="当前库存">{{ changeCurrent.quantity }} {{ changeCurrent.unit ?? '' }}</el-descriptions-item>
      </el-descriptions>
      <el-form ref="changeFormRef" :model="changeForm" :rules="changeRules" label-width="90px">
        <el-form-item label="数量" prop="quantity">
          <el-input-number v-model="changeForm.quantity" :min="1" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="关联包裹" prop="parcelId">
          <el-select
            v-model="changeForm.parcelId"
            placeholder="选填，搜索包裹编号"
            filterable
            remote
            clearable
            :remote-method="searchParcels"
            :loading="parcelLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in parcelOptions"
              :key="item.id"
              :label="item.goodsName ? `${item.parcelNo} · ${item.goodsName}` : item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="changeForm.remark" type="textarea" :rows="2" maxlength="255" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="changeVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="changeSubmitting" @click="handleChangeSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="transferVisible" title="移库" width="480px" destroy-on-close>
      <el-descriptions v-if="transferCurrent" :column="1" border class="change-desc">
        <el-descriptions-item label="SKU">{{ transferCurrent.skuCode }} / {{ transferCurrent.skuName }}</el-descriptions-item>
        <el-descriptions-item label="当前库位">{{ transferCurrent.locationCode ?? transferCurrent.locationId }}</el-descriptions-item>
        <el-descriptions-item label="当前库存">{{ transferCurrent.quantity }} {{ transferCurrent.unit ?? '' }}</el-descriptions-item>
      </el-descriptions>
      <el-form ref="transferFormRef" :model="transferForm" :rules="transferRules" label-width="90px">
        <el-form-item label="目标仓库">
          <el-select
            v-model="transferWarehouseId"
            placeholder="请选择目标仓库"
            clearable
            filterable
            style="width: 100%"
            @change="handleTransferWarehouseChange"
          >
            <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标库位" prop="toLocationId">
          <el-select v-model="transferForm.toLocationId" placeholder="请先选择目标仓库" filterable style="width: 100%">
            <el-option v-for="item in transferLocationOptions" :key="item.id" :label="item.locationCode" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="数量" prop="quantity">
          <el-input-number v-model="transferForm.quantity" :min="1" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="transferForm.remark" type="textarea" :rows="2" maxlength="255" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="transferSubmitting" @click="handleTransferSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="adjustVisible" title="盘点调整" width="480px" destroy-on-close>
      <el-descriptions v-if="adjustCurrent" :column="1" border class="change-desc">
        <el-descriptions-item label="SKU">{{ adjustCurrent.skuCode }} / {{ adjustCurrent.skuName }}</el-descriptions-item>
        <el-descriptions-item label="账面库存">{{ adjustCurrent.quantity }} {{ adjustCurrent.unit ?? '' }}</el-descriptions-item>
      </el-descriptions>
      <el-form ref="adjustFormRef" :model="adjustForm" :rules="adjustRules" label-width="90px">
        <el-form-item label="实盘数量" prop="actualQuantity">
          <el-input-number v-model="adjustForm.actualQuantity" :min="0" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="adjustForm.remark" type="textarea" :rows="2" maxlength="255" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="adjustSubmitting" @click="handleAdjustSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importVisible" title="Excel导入库存" width="520px" destroy-on-close>
      <el-upload drag :auto-upload="false" :limit="1" accept=".xlsx,.xls" v-model:file-list="fileList">
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip">仅支持 .xlsx / .xls 文件，一次上传一个</div>
        </template>
      </el-upload>
      <el-alert v-if="importResult" :closable="false" class="import-result" type="info">
        <template #title>
          总行数 {{ importResult.total }}，成功 {{ importResult.successCount }} 行，失败 {{ importResult.failCount }} 行
        </template>
      </el-alert>
      <div v-if="importResult?.errors?.length" class="import-errors">
        <p v-for="(err, index) in importResult.errors" :key="index">{{ err }}</p>
      </div>
      <template #footer>
        <el-button icon="Download" @click="handleTemplateDownload">下载模板</el-button>
        <el-button @click="importVisible = false">关闭</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="importSubmitting" @click="handleImportSubmit">开始导入</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="alertVisible" title="安全库存告警" width="900px" destroy-on-close>
      <div class="alert-filter">
        <el-select v-model="alertWarehouseId" placeholder="全部仓库" clearable filterable style="width: 200px">
          <el-option v-for="item in warehouses" :key="item.id" :label="item.warehouseName" :value="item.id" />
        </el-select>
        <el-button type="primary" icon="Search" @click="loadAlerts">查询</el-button>
      </div>
      <el-table v-loading="alertLoading" :data="alertRecords" stripe max-height="420">
        <el-table-column prop="warehouseName" label="仓库" min-width="120" show-overflow-tooltip />
        <el-table-column prop="locationCode" label="库位" min-width="100" show-overflow-tooltip />
        <el-table-column prop="skuCode" label="SKU编码" min-width="110" show-overflow-tooltip />
        <el-table-column prop="skuName" label="SKU名称" min-width="130" show-overflow-tooltip />
        <el-table-column prop="quantity" label="库存数量" width="90" />
        <el-table-column prop="safetyStock" label="安全库存" width="90" />
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="handleAlertReplenish(row)">入库补货</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped>
.change-desc {
  margin-bottom: 16px;
}

.import-result {
  margin-top: 12px;
}

.import-errors {
  margin-top: 8px;
  max-height: 160px;
  overflow-y: auto;
  font-size: 12px;
  color: #f56c6c;
}

.alert-filter {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}
</style>
