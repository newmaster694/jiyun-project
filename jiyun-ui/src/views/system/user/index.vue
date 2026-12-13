<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { usePage } from '@/composables/usePage'
import Pagination from '@/components/Pagination.vue'
import {
  createUser,
  getRoleList,
  getUserDetails,
  getUserPage,
  removeUsers,
  updateUser,
  type QuerySysUserParams,
  type SysRoleItem,
  type SysUserDetails,
  type SysUserForm,
  type SysUserItem,
} from '@/api/system'
import { getWarehouseEnabledList, type Warehouse } from '@/api/wms'
import { ROLE_CODES as R } from '@/utils/roles'
const { loading, records, total, query, load, search, reset } = usePage<SysUserItem, QuerySysUserParams>(
  getUserPage,
  { username: '', roleId: undefined },
)

const roleList = ref<SysRoleItem[]>([])
const warehouseList = ref<Warehouse[]>([])

onMounted(async () => {
  roleList.value = await getRoleList()
  // 数据权限按仓库隔离，非管理员拿到的列表本身就只有自己那个仓库，这里不做额外过滤
  warehouseList.value = await getWarehouseEnabledList().catch(() => [])
})

function warehouseName(id?: string) {
  if (!id) {
    return '-'
  }
  return warehouseList.value.find((item) => item.id === id)?.warehouseName ?? id
}

const selectionIds = ref<string[]>([])

function handleSelectionChange(rows: SysUserItem[]) {
  selectionIds.value = rows.map((row) => row.id)
}

const dialogVisible = ref(false)
const dialogTitle = ref('')
const submitting = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()

function emptyForm(): SysUserForm {
  return {
    id: undefined,
    username: '',
    password: '',
    realName: '',
    idCard: '',
    phone: '',
    email: '',
    warehouseId: undefined,
    remark: '',
    roles: [],
  }
}

const form = ref<SysUserForm>(emptyForm())

const rules = reactive<FormRules<SysUserForm>>({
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
  dialogTitle.value = '新增用户'
  form.value = emptyForm()
  dialogVisible.value = true
}

async function openEdit(row: SysUserItem) {
  const details = await getUserDetails(row.id)
  isEdit.value = true
  dialogTitle.value = '编辑用户'
  form.value = {
    id: details.id,
    username: details.username,
    password: '',
    realName: details.realName ?? '',
    idCard: details.idCard ?? '',
    phone: details.phone ?? '',
    email: details.email ?? '',
    warehouseId: details.warehouseId,
    remark: '',
    roles: (details.roleList ?? []).map((role) => ({ id: role.id })),
  }
  dialogVisible.value = true
}

const selectedRoleIds = ref<string[]>([])

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const data: SysUserForm = { ...form.value, roles: selectedRoleIds.value.map((id) => ({ id })) }
    if (!data.password) {
      delete data.password
    }
    if (isEdit.value) {
      await updateUser(data)
    } else {
      await createUser(data)
    }
    ElMessage.success('操作成功')
    dialogVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: SysUserItem) {
  const ok = await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await removeUsers([row.id])
  ElMessage.success('删除成功')
  load()
}

async function handleBatchDelete() {
  if (selectionIds.value.length === 0) {
    ElMessage.warning('请先选择要删除的用户')
    return
  }
  const ok = await ElMessageBox.confirm(`确定删除选中的 ${selectionIds.value.length} 个用户吗？`, '提示', { type: 'warning' }).catch(() => false)
  if (!ok) {
    return
  }
  await removeUsers(selectionIds.value)
  ElMessage.success('删除成功')
  load()
}

const detailsVisible = ref(false)
const details = ref<SysUserDetails>()

async function openDetails(row: SysUserItem) {
  details.value = await getUserDetails(row.id)
  detailsVisible.value = true
}

function handleDialogOpen() {
  selectedRoleIds.value = (form.value.roles ?? []).map((role) => role.id)
}
</script>

<template>
  <div class="page-container">
    <el-card class="search-card" shadow="never">
      <el-form inline @submit.prevent>
        <el-form-item label="用户名">
          <el-input v-model="query.username" placeholder="请输入用户名" clearable style="width: 180px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="query.roleId" placeholder="请选择角色" clearable style="width: 180px">
            <el-option v-for="role in roleList" :key="role.id" :label="role.roleName" :value="role.id" />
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
        <span class="title">用户列表</span>
        <div>
          <el-button v-role="[R.ADMIN]" type="primary" :icon="'Plus'" @click="openCreate">新增</el-button>
          <el-button v-role="[R.ADMIN]" type="danger" :icon="'Delete'" @click="handleBatchDelete">批量删除</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="records" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="realName" label="姓名" min-width="100" />
        <el-table-column prop="idCard" label="身份证号" min-width="170" />
        <el-table-column prop="phone" label="手机号" min-width="120" />
        <el-table-column prop="email" label="邮箱" min-width="160" />
        <el-table-column label="所属仓库" min-width="120">
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column prop="createAt" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetails(row)">详情</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-role="[R.ADMIN]" link type="primary" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.number" v-model:limit="query.limit" :total="total" @change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px" @open="handleDialogOpen">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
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
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="form.idCard" placeholder="员工岗位填写，客户账号留空" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="所属仓库" prop="warehouseId">
          <el-select v-model="form.warehouseId" placeholder="不选表示不绑定仓库" clearable style="width: 100%">
            <el-option
              v-for="item in warehouseList"
              :key="item.id"
              :label="`${item.warehouseName}（${item.warehouseCode}）`"
              :value="item.id"
            />
          </el-select>
          <div class="form-hint">
            该用户挂「所属仓库」范围角色时，只能看到这个仓库的数据；不绑定仓库则这些列表全为空。
          </div>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="selectedRoleIds" multiple placeholder="请选择角色" style="width: 100%">
            <el-option v-for="role in roleList" :key="role.id" :label="role.roleName" :value="role.id" />
          </el-select>
          <div class="form-hint">
            开通客户账号只需勾选「客户」，身份证号和所属仓库留空；客户不是独立表，与员工共用同一套登录入口。
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-role="[R.ADMIN]" type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailsVisible" title="用户详情" width="560px">
      <el-descriptions v-if="details" :column="1" border>
        <el-descriptions-item label="用户名">{{ details.username }}</el-descriptions-item>
        <el-descriptions-item label="姓名">{{ details.realName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="身份证号">{{ details.idCard || '-' }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ details.phone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ details.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="所属仓库">{{ warehouseName(details.warehouseId) }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ details.createAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ details.updateAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="角色">
          <el-tag v-for="role in details.roleList ?? []" :key="role.id" class="role-tag">{{ role.roleName }}</el-tag>
          <span v-if="!details.roleList || details.roleList.length === 0">-</span>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailsVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.role-tag {
  margin-right: 6px;
}
</style>
