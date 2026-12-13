<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  PARCEL_STATUS,
  PARCEL_STATUS_OPTIONS,
  bindParcelRfid,
  createParcel,
  getOrderBrief,
  getOrderPage,
  getParcelPage,
  parcelStatusOption,
  updateParcel,
  type OrderBrief,
  type OrderVO,
  type ParcelDTO,
  type ParcelVO,
  type QueryParcelDTO,
} from '@/api/order'
import { getLocationPage, type Location } from '@/api/wms'
import { TRACK_NODE_OPTIONS, dictLabel, getTrackByParcel, type TrackVO } from '@/api/logistics'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<ParcelVO, QueryParcelDTO>(getParcelPage, {
  parcelNo: undefined,
  orderId: undefined,
  rfidTag: undefined,
  status: undefined,
  category: undefined,
  weightAbnormal: undefined,
})

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<ParcelDTO>({
  id: undefined,
  orderId: '',
  rfidTag: '',
  declaredWeight: undefined,
  goodsName: '',
  category: '',
})

const rules: FormRules<ParcelDTO> = {
  orderId: [{ required: true, message: '请选择所属订单', trigger: 'change' }],
  rfidTag: [{ max: 64, message: 'RFID标签最大支持64个字符', trigger: 'blur' }],
  goodsName: [{ max: 100, message: '货品名称最大支持100个字符', trigger: 'blur' }],
  category: [{ max: 50, message: '品类最大支持50个字符', trigger: 'blur' }],
}

/**
 * 包裹表只存 orderId / locationId 主键，单号和库位编码要回订单库与仓库库批量取。
 * 按当前页出现过的 id 解析一次并缓存，避免逐行请求。
 */
const orderCache = reactive<Record<string, OrderBrief>>({})
const orderOptions = ref<OrderVO[]>([])
const orderLoading = ref(false)
const locationCodes = reactive<Record<string, string>>({})

async function resolveOrders(ids: Array<string | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in orderCache))
  if (pending.length === 0) {
    return
  }
  
  const list = await getOrderBrief(pending).catch(() => [])
  list.forEach((order) => {
    orderCache[order.id] = order
  })
  // 查不到的（越权或已删）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    orderCache[id] ??= { id, orderNo: '' }
  })
}

watch(
  records,
  (rows) => resolveOrders(rows.map((row) => row.orderId)),
  { immediate: true },
)

function orderNo(id?: string) {
  if (!id) {
    return '-'
  }
  return orderCache[id]?.orderNo || id
}

function locationCode(id?: string) {
  if (!id) {
    return '-'
  }
  return locationCodes[id] || id
}

onMounted(async () => {
  const page = await getLocationPage({ number: 1, limit: 100 }).catch(() => undefined)
  ;(page?.records ?? []).forEach((item: Location) => {
    locationCodes[item.id] = item.locationCode
  })
})

/** 订单量大，选择器走订单号远程搜索而不是整表下拉 */
async function searchOrders(keyword: string) {
  orderLoading.value = true
  try {
    const page = await getOrderPage({ number: 1, limit: 50, orderNo: keyword || undefined })
    orderOptions.value = page.records
  } catch {
    orderOptions.value = []
  } finally {
    orderLoading.value = false
  }
}

/** 已选中但不在搜索结果里的订单要补进选项，否则选择器只显示主键 */
function orderOptionsFor(selectedId?: string) {
  const cached = selectedId ? orderCache[selectedId] : undefined
  if (!cached || !cached.orderNo || orderOptions.value.some((item) => item.id === cached.id)) {
    return orderOptions.value
  }
  return [{ id: cached.id, orderNo: cached.orderNo } as OrderVO, ...orderOptions.value]
}

const rfidVisible = ref(false)
const rfidSubmitting = ref(false)
const rfidFormRef = ref<FormInstance>()
const rfidForm = reactive({ parcelId: '', parcelNo: '', rfidTag: '' })
const rfidRules: FormRules<typeof rfidForm> = {
  rfidTag: [{ required: true, message: '请输入RFID标签', trigger: 'blur' }],
}

const detailsVisible = ref(false)
const details = ref<ParcelVO>()
const trackLoading = ref(false)
const trackList = ref<TrackVO[]>([])

function openCreate() {
  dialogTitle.value = '包裹建档'
  Object.assign(form, {
    id: undefined,
    orderId: '',
    rfidTag: '',
    declaredWeight: undefined,
    goodsName: '',
    category: '',
  })
  searchOrders('')
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row: ParcelVO) {
  dialogTitle.value = '编辑包裹'
  Object.assign(form, {
    id: row.id,
    orderId: row.orderId,
    rfidTag: row.rfidTag ?? '',
    declaredWeight: row.declaredWeight,
    goodsName: row.goodsName ?? '',
    category: row.category ?? '',
  })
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
    const payload: ParcelDTO = { ...form, rfidTag: form.rfidTag || undefined, goodsName: form.goodsName || undefined }
    if (payload.id) {
      await updateParcel(payload)
      ElMessage.success('更新成功')
    } else {
      await createParcel(payload)
      ElMessage.success('建档成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

function openRfid(row: ParcelVO) {
  Object.assign(rfidForm, { parcelId: row.id, parcelNo: row.parcelNo, rfidTag: row.rfidTag ?? '' })
  rfidVisible.value = true
  rfidFormRef.value?.clearValidate()
}

async function submitRfid() {
  const valid = await rfidFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  rfidSubmitting.value = true
  try {
    await bindParcelRfid({ parcelId: rfidForm.parcelId, rfidTag: rfidForm.rfidTag })
    ElMessage.success('绑定成功')
    rfidVisible.value = false
    load()
  } finally {
    rfidSubmitting.value = false
  }
}

async function openDetails(row: ParcelVO) {
  details.value = row
  detailsVisible.value = true
  trackLoading.value = true
  trackList.value = []
  try {
    trackList.value = await getTrackByParcel(row.id)
  } finally {
    trackLoading.value = false
  }
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form :model="query" inline @submit.prevent>
        <el-form-item label="包裹编号">
          <el-input v-model="query.parcelNo" placeholder="请输入包裹编号" clearable style="width: 170px" />
        </el-form-item>
        <el-form-item label="所属订单">
          <el-select
            v-model="query.orderId"
            placeholder="搜索订单号"
            filterable
            remote
            clearable
            :remote-method="searchOrders"
            :loading="orderLoading"
            style="width: 200px"
          >
            <el-option
              v-for="item in orderOptionsFor(query.orderId)"
              :key="item.id"
              :label="item.orderNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="RFID标签">
          <el-input v-model="query.rfidTag" placeholder="请输入RFID标签" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="品类">
          <el-input v-model="query.category" placeholder="请输入品类" clearable style="width: 130px" />
        </el-form-item>
        <el-form-item label="包裹状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="item in PARCEL_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="重量异常">
          <el-select v-model="query.weightAbnormal" placeholder="全部" clearable style="width: 110px">
            <el-option label="异常" :value="true" />
            <el-option label="正常" :value="false" />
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
        <span class="title">包裹列表</span>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>包裹建档
        </el-button>
      </div>

      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="parcelNo" label="包裹编号" min-width="170" />
        <el-table-column label="所属订单" min-width="170" show-overflow-tooltip>
          <template #default="{ row }">{{ orderNo(row.orderId) }}</template>
        </el-table-column>
        <el-table-column prop="rfidTag" label="RFID标签" width="140" />
        <el-table-column prop="goodsName" label="货品名称" min-width="120" show-overflow-tooltip />
        <el-table-column prop="category" label="品类" width="90" />
        <el-table-column prop="declaredWeight" label="申报(kg)" width="90" />
        <el-table-column prop="actualWeight" label="实测(kg)" width="90" />
        <el-table-column label="偏差(%)" width="90">
          <template #default="{ row }">{{ row.weightDeviation ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="重量校验" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.weightAbnormal" type="danger">异常</el-tag>
            <el-tag v-else type="success">正常</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="parcelStatusOption(row.status).tag">{{ parcelStatusOption(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetails(row)">详情</el-button>
            <el-button v-if="row.status === PARCEL_STATUS.PENDING_INBOUND" link type="primary" @click="openEdit(row)">
              编辑
            </el-button>
            <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" link type="primary" @click="openRfid(row)">绑定RFID</el-button>
          </template>
        </el-table-column>
      </el-table>

      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="所属订单" prop="orderId">
          <el-select
            v-model="form.orderId"
            placeholder="搜索订单号"
            filterable
            remote
            :remote-method="searchOrders"
            :loading="orderLoading"
            :disabled="!!form.id"
            style="width: 100%"
          >
            <el-option
              v-for="item in orderOptionsFor(form.orderId)"
              :key="item.id"
              :label="item.orderNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="货品名称" prop="goodsName">
          <el-input v-model="form.goodsName" placeholder="请输入货品名称" maxlength="100" />
        </el-form-item>
        <el-form-item label="品类" prop="category">
          <el-input v-model="form.category" placeholder="分拣依据，如：食品/电子/服装" maxlength="50" />
        </el-form-item>
        <el-form-item label="申报重量(kg)" prop="declaredWeight">
          <el-input-number
            v-model="form.declaredWeight"
            :min="0"
            :precision="2"
            :controls="false"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="RFID标签" prop="rfidTag">
          <el-input v-model="form.rfidTag" placeholder="可后补绑定" maxlength="64" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rfidVisible" title="绑定 / 换绑 RFID 标签" width="460px">
      <el-form ref="rfidFormRef" :model="rfidForm" :rules="rfidRules" label-width="100px">
        <el-form-item label="包裹编号">
          <span>{{ rfidForm.parcelNo }}</span>
        </el-form-item>
        <el-form-item label="RFID标签" prop="rfidTag">
          <el-input v-model="rfidForm.rfidTag" placeholder="RC522 现场写卡后登记的标签号" maxlength="64" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rfidVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="rfidSubmitting" @click="submitRfid">确定绑定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailsVisible" title="包裹详情" width="680px">
      <el-descriptions v-if="details" :column="2" border>
        <el-descriptions-item label="包裹编号">{{ details.parcelNo }}</el-descriptions-item>
        <el-descriptions-item label="所属订单">{{ orderNo(details.orderId) }}</el-descriptions-item>
        <el-descriptions-item label="RFID标签">{{ details.rfidTag ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="parcelStatusOption(details.status).tag">
            {{ parcelStatusOption(details.status).label }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="货品名称">{{ details.goodsName ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="品类">{{ details.category ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="申报重量(kg)">{{ details.declaredWeight ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="实测重量(kg)">{{ details.actualWeight ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="重量偏差(%)">{{ details.weightDeviation ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="重量校验">
          <el-tag v-if="details.weightAbnormal" type="danger">异常</el-tag>
          <el-tag v-else type="success">正常</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="当前库位">{{ locationCode(details.locationId) }}</el-descriptions-item>
        <el-descriptions-item label="分拣通道">{{ details.sortChannel ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ details.createTime }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ details.updateTime }}</el-descriptions-item>
      </el-descriptions>

      <div style="margin: 16px 0 8px; font-weight: 600">物流轨迹</div>
      <div v-loading="trackLoading">
        <el-empty v-if="!trackLoading && trackList.length === 0" description="暂无轨迹数据" />
        <el-timeline v-else>
          <el-timeline-item
            v-for="item in trackList"
            :key="item.id"
            :timestamp="item.trackTime"
            placement="top"
            type="primary"
          >
            <div style="font-weight: 600">{{ dictLabel(TRACK_NODE_OPTIONS, item.node) }}</div>
            <div>{{ item.nodeDesc || '-' }}</div>
            <div style="color: #909399; font-size: 12px">
              操作人：{{ item.operatorName || '系统自动' }}　地点：{{ item.locationDesc || '-' }}
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-dialog>
  </div>
</template>
