<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { filterMenus, layoutRoute } from '@/router'
import { useUserStore } from '@/stores/user'
import type { RouteRecordRaw } from 'vue-router'

defineProps<{ collapsed: boolean }>()

const route = useRoute()
const userStore = useUserStore()

/** 按当前员工角色裁剪：没配 roles 的入口全员可见，子项全被裁掉的分组成组隐藏 */
const menuRoutes = computed(() =>
  filterMenus((layoutRoute.children ?? []) as RouteRecordRaw[], userStore.roleCodes),
)

function groupPath(group: RouteRecordRaw, child: RouteRecordRaw): string {
  return `/${group.path}/${child.path}`
}

function isGroup(item: RouteRecordRaw): boolean {
  return !!(item.children && item.children.length)
}
</script>

<template>
  <div class="sidebar">
    <div class="logo">
      <el-icon :size="26" color="#409eff"><Van /></el-icon>
      <span v-show="!collapsed" class="logo-text">极运物流平台</span>
    </div>
    <el-scrollbar class="menu-scroll">
      <el-menu
        :default-active="route.path"
        :collapse="collapsed"
        :collapse-transition="false"
        router
        background-color="#161d31"
        text-color="#a7adc0"
        active-text-color="#ffffff"
      >
        <template v-for="item in menuRoutes" :key="item.path">
          <el-menu-item v-if="!isGroup(item)" :index="`/${item.path}`">
            <el-icon><component :is="item.meta?.icon" /></el-icon>
            <template #title>{{ item.meta?.title }}</template>
          </el-menu-item>
          <el-sub-menu v-else :index="`/${item.path}`">
            <template #title>
              <el-icon><component :is="item.meta?.icon" /></el-icon>
              <span>{{ item.meta?.title }}</span>
            </template>
            <el-menu-item
              v-for="child in item.children"
              :key="child.path"
              :index="groupPath(item, child)"
            >
              {{ child.meta?.title }}
            </el-menu-item>
          </el-sub-menu>
        </template>
      </el-menu>
    </el-scrollbar>
  </div>
</template>

<style scoped>
.sidebar {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.logo {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 56px;
  flex-shrink: 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.logo-text {
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
}

.menu-scroll {
  flex: 1;
}

.sidebar :deep(.el-menu) {
  border-right: none;
}

.sidebar :deep(.el-menu-item.is-active) {
  background-color: #409eff;
}
</style>
