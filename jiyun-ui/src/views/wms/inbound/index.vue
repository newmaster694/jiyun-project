<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import Pagination from '@/components/Pagination.vue'
import { usePage } from '@/composables/usePage'
import {
  getInboundDetails,
  getInboundPage,
  INBOUND_MATCH_STATUS,
  INBOUND_MATCH_STATUS_LABELS,
  INBOUND_MATCH_STATUS_TAG_TYPES,
  matchInbound,
  type InboundMatchStatus,
  type InboundRecordVO,
  type QueryInboundDTO,
} from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<InboundRecordVO, QueryInboundDTO>(
  getInboundPage,
  {
    rfidTag: '',
    matchStatus: undefined,
    deviceId: undefined,
    parcelId: undefined,
    beginTime: undefined,
    endTime: undefined,
  },
)

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<InboundRecordVO>()

async function openDetail(row: InboundRecordVO) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getInboundDetails(row.id)
  } finally {
    detailLoading.value = false
  }
}

const matchVisible = ref(false)
const matchSubmitting = ref(false)
const matchCurrent = ref<InboundRecordVO>()

const matchForm = reactive({
  parcelId: '',
  orderId: '',
  declaredWeight: undefined as number | undefined,
})

function openMatch(row: InboundRecordVO) {
  matchCurrent.value = row
  Object.assign(matchForm, { parcelId: '', orderId: '', declaredWeight: undefined })
  matchVisible.value = true
}

async function handleMatchSubmit() {
  if (!matchCurrent.value) {
    return
  }
  matchSubmitting.value = true
  try {
    await matchInbound(matchCurrent.value.id, {
      parcelId: matchForm.parcelId || undefined,
      orderId: matchForm.orderId || undefined,
      declaredWeight: matchForm.declaredWeight,
    })
    ElMessage.success('匹配成功')
    matchVisible.value = false
    load()
  } finally {
    matchSubmitting.value = false
  }
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card">
      <el-form inline @submit.prevent>
        <el-form-item label="RFID标签">
          <el-input v-model="query.rfidTag" placeholder="请输入RFID标签" clearable @keyup.enter="search()" />
        </el-form-item>
        <el-form-item label="匹配状态">
          <el-select v-model="query.matchStatus" placeholder="全部" clearable style="width: 130px">
            <el-option
              v-for="(label, value) in INBOUND_MATCH_STATUS_LABELS"
              :key="value"
              :label="label"
              :value="Number(value)"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="设备ID">
          <el-input v-model="query.deviceId" placeholder="请输入设备ID" clearable style="width: 170px" />
        </el-form-item>
        <el-form-item label="包裹ID">
          <el-input v-model="query.parcelId" placeholder="请输入包裹ID" clearable style="width: 170px" />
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
        <span class="title">入库质检记录</span>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="id" label="记录ID" width="90" />
        <el-table-column prop="rfidTag" label="RFID标签" min-width="150" show-overflow-tooltip />
        <el-table-column prop="deviceId" label="称重设备ID" min-width="150" show-overflow-tooltip />
        <el-table-column prop="weight" label="实测重量(kg)" width="120" />
        <el-table-column label="重量偏差" width="100">
          <template #default="{ row }">
            <span v-if="row.weightDeviation != null">{{ row.weightDeviation }}%</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="parcelId" label="包裹ID" min-width="150" show-overflow-tooltip />
        <el-table-column prop="orderId" label="订单ID" min-width="150" show-overflow-tooltip />
        <el-table-column label="匹配状态" width="100">
          <template #default="{ row }">
            <el-tag :type="INBOUND_MATCH_STATUS_TAG_TYPES[row.matchStatus as InboundMatchStatus]">
              {{ INBOUND_MATCH_STATUS_LABELS[row.matchStatus as InboundMatchStatus] ?? row.matchStatusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="deviceTime" label="设备采集时间" width="170" />
        <el-table-column prop="createTime" label="入库时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button
              v-if="row.matchStatus === INBOUND_MATCH_STATUS.UNMATCHED"
              link
              type="primary"
              @click="openMatch(row)"
            >
              人工匹配
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="detailVisible" title="入库质检详情" width="640px" destroy-on-close>
      <el-descriptions v-loading="detailLoading" :column="2" border>
        <el-descriptions-item label="记录ID">{{ detail?.id }}</el-descriptions-item>
        <el-descriptions-item label="RFID标签">{{ detail?.rfidTag }}</el-descriptions-item>
        <el-descriptions-item label="称重设备ID">{{ detail?.deviceId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="实测重量(kg)">{{ detail?.weight ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="重量偏差">
          {{ detail?.weightDeviation != null ? detail.weightDeviation + '%' : '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="匹配状态">
          <el-tag v-if="detail" :type="INBOUND_MATCH_STATUS_TAG_TYPES[detail.matchStatus as InboundMatchStatus]">
            {{ detail.matchStatusDesc ?? INBOUND_MATCH_STATUS_LABELS[detail.matchStatus as InboundMatchStatus] }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="包裹ID">{{ detail?.parcelId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="订单ID">{{ detail?.orderId ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="设备采集时间">{{ detail?.deviceTime ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="入库时间">{{ detail?.createTime ?? '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="matchVisible" title="人工匹配" width="480px" destroy-on-close>
      <el-descriptions v-if="matchCurrent" :column="1" border class="match-desc">
        <el-descriptions-item label="RFID标签">{{ matchCurrent.rfidTag }}</el-descriptions-item>
        <el-descriptions-item label="实测重量(kg)">{{ matchCurrent.weight ?? '-' }}</el-descriptions-item>
      </el-descriptions>
      <el-alert
        type="info"
        :closable="false"
        title="包裹ID留空并提交，表示确认无此标签"
        class="match-tip"
      />
      <el-form :model="matchForm" label-width="110px">
        <el-form-item label="包裹ID" prop="parcelId">
          <el-input v-model="matchForm.parcelId" placeholder="请输入匹配到的包裹ID" />
        </el-form-item>
        <el-form-item label="订单ID" prop="orderId">
          <el-input v-model="matchForm.orderId" placeholder="选填，匹配到的订单ID" />
        </el-form-item>
        <el-form-item label="申报重量(kg)" prop="declaredWeight">
          <el-input-number
            v-model="matchForm.declaredWeight"
            :min="0"
            :precision="3"
            :controls="false"
            style="width: 100%"
            placeholder="选填，用于计算重量偏差"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="matchVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.WAREHOUSE_MANAGER]" type="primary" :loading="matchSubmitting" @click="handleMatchSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.match-desc {
  margin-bottom: 12px;
}

.match-tip {
  margin-bottom: 12px;
}
</style>
