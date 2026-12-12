<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'

defineProps<{ collapsed: boolean }>()
const emit = defineEmits<{ (e: 'toggle'): void }>()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const breadcrumbs = computed(() =>
  route.matched.filter((r) => r.meta?.title && r.path !== '/').map((r) => r.meta.title as string),
)

const displayName = computed(
  () => userStore.userInfo?.realName || userStore.userInfo?.username || '未登录',
)
const roleNames = computed(() =>
  (userStore.userInfo?.roleList ?? []).map((r) => r.roleName).join(' / '),
)

async function onCommand(command: string) {
  if (command === 'logout') {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    await userStore.logout()
    router.push('/login')
  }
}

function openScreen() {
  window.open('/screen', '_blank')
}
</script>

<template>
  <div class="navbar">
    <el-icon class="collapse-btn" :size="20" @click="emit('toggle')">
      <component :is="collapsed ? 'Expand' : 'Fold'" />
    </el-icon>
    <el-breadcrumb separator="/">
      <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item v-for="(title, i) in breadcrumbs" :key="i">{{ title }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div class="right">
      <el-button text @click="openScreen">
        <el-icon><DataAnalysis /></el-icon>&nbsp;数据大屏
      </el-button>
      <el-dropdown @command="onCommand">
        <span class="user-info">
          <el-avatar :size="30" class="avatar">{{ displayName.charAt(0) }}</el-avatar>
          <span class="name">{{ displayName }}</span>
          <span v-if="roleNames" class="role">{{ roleNames }}</span>
          <el-icon><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="logout" divided>
              <el-icon><SwitchButton /></el-icon>退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<style scoped>
.navbar {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
}

.collapse-btn {
  cursor: pointer;
  color: #606266;
}

.right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.avatar {
  background: #409eff;
}

.name {
  font-size: 14px;
  color: #303133;
}

.role {
  font-size: 12px;
  color: #909399;
}
</style>
