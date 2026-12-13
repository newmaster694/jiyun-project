<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  getLocation,
  getLocationPage,
  getStockRecordPage,
  getWarehouseEnabledList,
  STOCK_RECORD_TYPE_LABELS,
  STOCK_RECORD_TYPE_TAG_TYPES,
  type Location,
  type QueryStockRecordDTO,
  type StockRecord,
  type StockRecordType,
  type Warehouse,
} from '@/api/wms'
import { getDevice, getDevicePage, type IotDevice } from '@/api/iot'
import { getParcelBrief, getParcelPage, type ParcelBrief, type ParcelVO } from '@/api/order'
import { getUserBrief, type UserOption } from '@/api/system'
/** 选择器只用到 id 与包裹编号，补选项时无需构造完整 ParcelVO */
type ParcelOption = Pick<ParcelVO, 'id' | 'parcelNo'>
const { loading, records, total, query, load, search, reset } = usePage<StockRecord, QueryStockRecordDTO>(
  getStockRecordPage,
  {
    warehouseId: undefined,
    locationId: undefined,
    skuCode: '',
    parcelId: undefined,
    type: undefined,
    beginTime: undefined,
    endTime: undefined,
  },
)

const warehouses = ref<Warehouse[]>([])
/** 库位一次拉 100 条，流水里的库位主键统一翻成库位编码 */
const locations = ref<Location[]>([])
const locationCache = reactive<Record<string, Location | null>>({})
/** 来源设备可能是称重也可能是分拣，所以不按设备类型过滤，同样一次拉 100 条 */
const devices = ref<IotDevice[]>([])
const deviceCache = reactive<Record<string, IotDevice | null>>({})
/** 操作人姓名按当前页出现过的 id 批量取一次并缓存 */
const userCache = reactive<Record<string, UserOption>>({})

onMounted(async () => {
  const [warehouseList, locationRecords, deviceRecords] = await Promise.all([
    getWarehouseEnabledList().catch(() => []),
    getLocationPage({ number: 1, limit: 100 }).then((res) => res.records, () => []),
    getDevicePage({ number: 1, limit: 100 }).then((res) => res.records, () => []),
  ])
  warehouses.value = warehouseList
  locations.value = locationRecords
  devices.value = deviceRecords
})

function warehouseName(id?: string | null) {
  if (!id) {
    return '-'
  }
  return warehouses.value.find((item) => item.id === id)?.warehouseName ?? id
}

function locationLabel(id?: string | null) {
  if (!id) {
    return '-'
  }
  const location = locations.value.find((item) => item.id === id) ?? locationCache[id] ?? undefined
  return location?.locationCode ?? id
}

/** 已选中但没加载到列表里的库位要补进选项，否则选择器只显示主键 */
function locationOptionsFor(selectedId?: string) {
  const options = locations.value.map((item) => ({ id: item.id, label: item.locationCode }))
  if (selectedId && !options.some((item) => item.id === selectedId)) {
    options.unshift({ id: selectedId, label: locationLabel(selectedId) })
  }
  return options
}

function deviceLabel(id?: string | null) {
  if (!id) {
    return '-'
  }
  const device = devices.value.find((item) => item.id === id) ?? deviceCache[id] ?? undefined
  return device ? `${device.deviceName}（${device.deviceCode}）` : id
}

function userName(id?: string | null) {
  if (!id) {
    return '-'
  }
  const user = userCache[id]
  return (user && (user.realName || user.username)) || id
}

/** 库位/设备按当前页出现过的 id 单独补查并缓存，查不到的也占位，避免每次翻页重复请求 */
async function resolveLocations(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter(
    (id) => !(id in locationCache) && !locations.value.some((item) => item.id === id),
  )
  await Promise.all(
    pending.map((id) =>
      getLocation(id).then(
        (location) => {
          locationCache[id] = location
        },
        () => {
          locationCache[id] = null
        },
      ),
    ),
  )
}

async function resolveDevices(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter(
    (id) => !(id in deviceCache) && !devices.value.some((item) => item.id === id),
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

async function resolveUsers(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in userCache))
  if (pending.length === 0) {
    return
  }

  const list = await getUserBrief(pending).catch(() => [])
  list.forEach((user) => {
    userCache[user.id] = user
  })
  // 查不到的（账号已注销）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    userCache[id] ??= { id, username: '' }
  })
}

/**
 * 流水表只存 parcelId 主键，包裹编号要回订单库批量取。
 * 同样按当前页出现过的 id 解析一次并缓存，避免逐行请求。
 */
const parcelCache = reactive<Record<string, ParcelBrief>>({})

async function resolveParcels(ids: Array<string | null | undefined>) {
  const pending = [...new Set(ids.filter((id): id is string => !!id))].filter((id) => !(id in parcelCache))
  if (pending.length === 0) {
    return
  }

  const list = await getParcelBrief(pending).catch(() => [])
  list.forEach((parcel) => {
    parcelCache[parcel.id] = parcel
  })
  // 查不到的（越权或已删）也占位，否则每次翻页都会重复请求同一批 id
  pending.forEach((id) => {
    parcelCache[id] ??= { id, parcelNo: '' }
  })
}

function parcelNo(id?: string | null) {
  if (!id) {
    return '-'
  }
  return parcelCache[id]?.parcelNo || id
}

/** 包裹可能上千，搜索栏的包裹走编号远程搜索而不是整表下拉 */
const parcelOptions = ref<ParcelOption[]>([])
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

/** 已选中但不在搜索结果里的包裹要补进选项，否则选择器只显示主键 */
function parcelOptionsFor(selectedId?: string | null) {
  const cached = selectedId ? parcelCache[selectedId] : undefined
  if (!cached || !cached.parcelNo || parcelOptions.value.some((item) => item.id === cached.id)) {
    return parcelOptions.value
  }
  return [{ id: cached.id, parcelNo: cached.parcelNo }, ...parcelOptions.value]
}

/** 当前页出现过的库位、设备、操作人、包裹 id 批量解析并缓存，避免逐行请求 */
watch(
  records,
  (rows) => {
    resolveLocations(rows.map((row) => row.locationId))
    resolveDevices(rows.map((row) => row.deviceId))
    resolveUsers(rows.map((row) => row.operatorId))
    resolveParcels(rows.map((row) => row.parcelId))
  },
  { immediate: true },
)
watch(() => query.locationId, (id) => resolveLocations([id]))
watch(() => query.parcelId, (id) => resolveParcels([id]))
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
        <el-form-item label="库位">
          <el-select v-model="query.locationId" placeholder="全部" filterable clearable style="width: 200px">
            <el-option
              v-for="item in locationOptionsFor(query.locationId)"
              :key="item.id"
              :label="item.label"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="SKU编码">
          <el-input v-model="query.skuCode" placeholder="请输入SKU编码" clearable style="width: 150px" @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="包裹">
          <el-select
            v-model="query.parcelId"
            placeholder="搜索包裹编号"
            filterable
            remote
            clearable
            :remote-method="searchParcels"
            :loading="parcelLoading"
            style="width: 200px"
          >
            <el-option
              v-for="item in parcelOptionsFor(query.parcelId)"
              :key="item.id"
              :label="item.parcelNo"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="流水类型">
          <el-select v-model="query.type" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="(label, value) in STOCK_RECORD_TYPE_LABELS" :key="value" :label="label" :value="Number(value)" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="query.beginTime"
            type="datetime"
            placeholder="开始时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 190px"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="query.endTime"
            type="datetime"
            placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 190px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="search()">查询</el-button>
          <el-button icon="Refresh" @click="reset()">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <div class="table-toolbar">
        <span class="title">出入库流水</span>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="id" label="流水ID" width="90" />
        <el-table-column label="仓库" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column label="库位" min-width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ locationLabel(row.locationId) }}</template>
        </el-table-column>
        <el-table-column prop="skuCode" label="SKU编码" min-width="120" show-overflow-tooltip />
        <el-table-column label="包裹" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ parcelNo(row.parcelId) }}</template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="STOCK_RECORD_TYPE_TAG_TYPES[row.type as StockRecordType]">
              {{ STOCK_RECORD_TYPE_LABELS[row.type as StockRecordType] ?? row.type }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column prop="beforeQty" label="变动前库存" width="100" />
        <el-table-column prop="afterQty" label="变动后库存" width="100" />
        <el-table-column label="操作人" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ userName(row.operatorId) }}</template>
        </el-table-column>
        <el-table-column label="来源设备" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ deviceLabel(row.deviceId) }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column prop="createTime" label="发生时间" width="170" />
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>
  </div>
</template>
