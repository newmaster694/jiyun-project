<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  getStockRecordPage,
  getWarehouseEnabledList,
  STOCK_RECORD_TYPE_LABELS,
  STOCK_RECORD_TYPE_TAG_TYPES,
  type QueryStockRecordDTO,
  type StockRecord,
  type StockRecordType,
  type Warehouse,
} from '@/api/wms'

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

onMounted(async () => {
  warehouses.value = await getWarehouseEnabledList()
})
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
        <el-form-item label="库位ID">
          <el-input v-model="query.locationId" placeholder="请输入库位ID" clearable style="width: 170px" />
        </el-form-item>
        <el-form-item label="SKU编码">
          <el-input v-model="query.skuCode" placeholder="请输入SKU编码" clearable style="width: 150px" @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="包裹ID">
          <el-input v-model="query.parcelId" placeholder="请输入包裹ID" clearable style="width: 170px" />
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
        <el-table-column prop="warehouseId" label="仓库ID" min-width="150" show-overflow-tooltip />
        <el-table-column prop="locationId" label="库位ID" min-width="150" show-overflow-tooltip />
        <el-table-column prop="skuCode" label="SKU编码" min-width="120" show-overflow-tooltip />
        <el-table-column prop="parcelId" label="包裹ID" min-width="150" show-overflow-tooltip />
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
        <el-table-column prop="operatorId" label="操作人ID" min-width="150" show-overflow-tooltip />
        <el-table-column prop="deviceId" label="来源设备ID" min-width="150" show-overflow-tooltip />
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column prop="createTime" label="发生时间" width="170" />
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>
  </div>
</template>
