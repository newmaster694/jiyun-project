<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { usePage } from '@/composables/usePage'
import Pagination from '@/components/Pagination.vue'
import {
  createCustomer,
  getCustomerPage,
  removeCustomers,
  updateCustomer,
  type CustomerForm,
  type CustomerItem,
  type QueryCustomerParams,
} from '@/api/system'
import { ROLE_CODES as R } from '@/utils/roles'
const customerRoleMap: Record<string, { label: string; type: 'info' | 'primary' | 'warning' | 'success' }> = {
  个人: { label: '个人', type: 'info' },
  学生: { label: '学生', type: 'primary' },
  商家: { label: '商家', type: 'warning' },
}

const customerRoleOptions = Object.keys(customerRoleMap)

const { loading, records, total, query, load, search, reset } = usePage<CustomerItem, QueryCustomerParams>(
  getCustomerPage,
  { username: '', phone: '', role: undefined },
)

const selectionIds = ref<string[]>([])

function handleSelectionChange(rows: CustomerItem[]) {
  selectionIds.value = rows.map((row) => row.id)
}

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()

function emptyForm(): CustomerForm {
  return {
    id: undefined,
    username: '',
    password: '',
    phone: '',
    email: '',
    wechatUnionid: '',
    role: '个人',
    avatar: '',
    birthday: undefined,
    remark: '',
  }
}

const form = ref<CustomerForm>(emptyForm())

const rules = reactive<FormRules<CustomerForm>>({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { max: 32, message: '用户名最大支持32个字符', trigger: 'blur' },
  ],
  password: [
    {
      validator: (_rule, value: string, callback) => {
        if (!isEdit.value && !value) {
          callback(new Error('请输入密码'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
  email: [{ type: 'email', message: '不受支持的邮箱格式', trigger: 'blur' }],
})

function openCreate() {
  isEdit.value = false
  dialogTitle.value = '新增客户'
  form.value = emptyForm()
  dialogVisible.value = true
}

function openEdit(row: CustomerItem) {
  isEdit.value = true
  dialogTitle.value = '编辑客户'
  form.value = {
    id: row.id,
    username: row.username,
    password: '',
    phone: row.phone ?? '',
    email: row.email ?? '',
    wechatUnionid: row.wechatUnionid ?? '',
    role: row.role ?? '个人',
    avatar: row.avatar ?? '',
    birthday: row.birthday ?? undefined,
    remark: row.remark ?? '',
  }
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const data = { ...form.value }
    if (!data.password) {
      delete data.password
    }
    if (isEdit.value) {
      await updateCustomer(data)
    } else {
      await createCustomer(data)
    }
    ElMessage.success('操作成功')
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: CustomerItem) {
  const ok = await ElMessageBox.confirm(`确定删除客户「${row.username}」吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await removeCustomers([row.id])
  ElMessage.success('删除成功')
  load()
}

async function handleBatchDelete() {
  if (selectionIds.value.length === 0) {
    ElMessage.warning('请先选择要删除的客户')
    return
  }
  const ok = await ElMessageBox.confirm(`确定删除选中的 ${selectionIds.value.length} 个客户吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await removeCustomers(selectionIds.value)
  ElMessage.success('删除成功')
  load()
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent>
        <el-form-item label="用户名">
          <el-input v-model="query.username" placeholder="请输入用户名" clearable style="width: 180px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="query.phone" placeholder="请输入手机号" clearable style="width: 180px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="客户角色">
          <el-select v-model="query.role" placeholder="请选择客户角色" clearable style="width: 160px">
            <el-option v-for="item in customerRoleOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="'Search'" @click="search">查询</el-button>
          <el-button :icon="'Refresh'" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div class="table-toolbar">
        <span class="title">客户列表</span>
        <div>
          <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" type="primary" :icon="'Plus'" @click="openCreate">新增</el-button>
          <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" type="danger" :icon="'Delete'" @click="handleBatchDelete">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="phone" label="手机号" min-width="120" />
        <el-table-column prop="email" label="邮箱" min-width="160" />
        <el-table-column label="客户角色" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.role" :type="customerRoleMap[row.role]?.type ?? 'info'">
              {{ customerRoleMap[row.role]?.label ?? row.role }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="birthday" label="生日" width="120" />
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column prop="createAt" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" link type="primary" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="isEdit ? '留空表示不修改密码' : '请输入密码'"
          />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="微信UnionID" prop="wechatUnionid">
          <el-input v-model="form.wechatUnionid" placeholder="请输入微信 UnionID" />
        </el-form-item>
        <el-form-item label="客户角色" prop="role">
          <el-select v-model="form.role" placeholder="请选择客户角色" style="width: 100%">
            <el-option v-for="item in customerRoleOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="头像地址" prop="avatar">
          <el-input v-model="form.avatar" placeholder="请输入头像 URL" />
        </el-form-item>
        <el-form-item label="生日" prop="birthday">
          <el-date-picker
            v-model="form.birthday"
            type="date"
            placeholder="请选择生日"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN, R.CUSTOMER_SERVICE]" type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
