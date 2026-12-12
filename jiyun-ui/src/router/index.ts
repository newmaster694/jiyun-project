import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'
import Layout from '@/layout/index.vue'
import { useUserStore } from '@/stores/user'
import { getToken } from '@/utils/auth'
import { hasAnyRole, ROLE_CODES as R } from '@/utils/roles'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    icon?: string
    /** 可见/可访问所需角色，省略即对所有登录员工开放；命中任一角色即可（OR） */
    roles?: string[]
  }
}

/** Layout 下的子路由即侧边栏菜单：无 component 的分组节点渲染其 children */
export const layoutRoute: RouteRecordRaw = {
  path: '/',
  component: Layout,
  redirect: '/dashboard',
  children: [
    {
      path: 'dashboard',
      component: () => import('@/views/dashboard/index.vue'),
      meta: { title: '首页概览', icon: 'Odometer' },
    },
    {
      path: 'system',
      meta: { title: '系统管理', icon: 'Setting' },
      children: [
        { path: 'user', component: () => import('@/views/system/user/index.vue'), meta: { title: '用户管理', roles: [R.ADMIN] } },
        { path: 'role', component: () => import('@/views/system/role/index.vue'), meta: { title: '角色管理', roles: [R.ADMIN] } },
        { path: 'customer', component: () => import('@/views/system/customer/index.vue'), meta: { title: '客户管理', roles: [R.ADMIN, R.CUSTOMER_SERVICE] } },
        { path: 'operlog', component: () => import('@/views/system/operlog/index.vue'), meta: { title: '操作日志', roles: [R.ADMIN] } },
      ],
    },
    {
      path: 'order',
      meta: { title: '订单管理', icon: 'List' },
      children: [
        { path: 'list', component: () => import('@/views/order/list/index.vue'), meta: { title: '订单列表', roles: [R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER] } },
        { path: 'parcel', component: () => import('@/views/order/parcel/index.vue'), meta: { title: '包裹管理', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
      ],
    },
    {
      path: 'wms',
      meta: { title: '仓储管理', icon: 'House' },
      children: [
        { path: 'warehouse', component: () => import('@/views/wms/warehouse/index.vue'), meta: { title: '仓库管理', roles: [R.ADMIN] } },
        { path: 'location', component: () => import('@/views/wms/location/index.vue'), meta: { title: '库位管理', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
        { path: 'inventory', component: () => import('@/views/wms/inventory/index.vue'), meta: { title: '库存管理', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
        { path: 'stock-record', component: () => import('@/views/wms/stock-record/index.vue'), meta: { title: '出入库流水', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
        { path: 'inbound', component: () => import('@/views/wms/inbound/index.vue'), meta: { title: '入库质检', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
        { path: 'sort-task', component: () => import('@/views/wms/sort-task/index.vue'), meta: { title: '分拣任务', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
        { path: 'sort-channel', component: () => import('@/views/wms/sort-channel/index.vue'), meta: { title: '分拣通道', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
      ],
    },
    {
      path: 'iot',
      meta: { title: '物联网监测', icon: 'Cpu' },
      children: [
        { path: 'device', component: () => import('@/views/iot/device/index.vue'), meta: { title: '设备管理', roles: [R.ADMIN, R.DEVICE_OPS] } },
        { path: 'ota', component: () => import('@/views/iot/ota/index.vue'), meta: { title: 'OTA 升级', roles: [R.ADMIN, R.DEVICE_OPS] } },
        { path: 'env', component: () => import('@/views/iot/env/index.vue'), meta: { title: '环境监测' } },
        { path: 'control-log', component: () => import('@/views/iot/control-log/index.vue'), meta: { title: '联动控制日志' } },
        { path: 'alarm-rule', component: () => import('@/views/iot/alarm-rule/index.vue'), meta: { title: '告警规则', roles: [R.ADMIN] } },
        { path: 'alarm-record', component: () => import('@/views/iot/alarm-record/index.vue'), meta: { title: '告警中心', roles: [R.ADMIN, R.DEVICE_OPS, R.WAREHOUSE_MANAGER] } },
        { path: 'notify', component: () => import('@/views/iot/notify/index.vue'), meta: { title: '站内信' } },
      ],
    },
    {
      path: 'logistics',
      meta: { title: '物流配送', icon: 'Van' },
      children: [
        { path: 'vehicle', component: () => import('@/views/logistics/vehicle/index.vue'), meta: { title: '车辆管理', roles: [R.ADMIN] } },
        { path: 'rider', component: () => import('@/views/logistics/rider/index.vue'), meta: { title: '骑手管理', roles: [R.ADMIN] } },
        { path: 'route', component: () => import('@/views/logistics/route/index.vue'), meta: { title: '配送方案', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
        { path: 'track', component: () => import('@/views/logistics/track/index.vue'), meta: { title: '物流轨迹' } },
        { path: 'waybill', component: () => import('@/views/logistics/waybill/index.vue'), meta: { title: '电子面单', roles: [R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER] } },
      ],
    },
    {
      path: 'work',
      meta: { title: '异常工单', icon: 'Tickets' },
      children: [
        { path: 'order', component: () => import('@/views/work/order/index.vue'), meta: { title: '工单管理', roles: [R.ADMIN, R.CUSTOMER_SERVICE, R.WAREHOUSE_MANAGER, R.DEVICE_OPS] } },
        { path: 'rule', component: () => import('@/views/work/rule/index.vue'), meta: { title: '工单规则', roles: [R.ADMIN] } },
      ],
    },
    {
      path: 'performance',
      meta: { title: '绩效分析', icon: 'TrendCharts' },
      children: [
        { path: 'board', component: () => import('@/views/performance/board/index.vue'), meta: { title: '绩效看板', roles: [R.ADMIN, R.WAREHOUSE_MANAGER] } },
        { path: 'rule', component: () => import('@/views/performance/rule/index.vue'), meta: { title: '绩效规则', roles: [R.ADMIN] } },
      ],
    },
  ],
}

/**
 * 按角色裁剪菜单树：叶子看自身 meta.roles，分组的子项全被过滤掉时整组隐藏。
 * 这里只是「看不见」，真正的准入在后端；直接输 URL 由下面的路由守卫兜住。
 */
export function filterMenus(items: RouteRecordRaw[], owned: string[]): RouteRecordRaw[] {
  const result: RouteRecordRaw[] = []
  for (const item of items) {
    if (item.children && item.children.length) {
      const children = filterMenus(item.children, owned)
      if (children.length) {
        result.push({ ...item, children })
      }
      continue
    }
    if (hasAnyRole(item.meta?.roles, owned)) {
      result.push(item)
    }
  }
  return result
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: () => import('@/views/login/index.vue'), meta: { title: '登录' } },
    { path: '/screen', component: () => import('@/views/screen/index.vue'), meta: { title: '数据大屏' } },
    layoutRoute,
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
  ],
})

router.beforeEach(async (to) => {
  if (to.path === '/login') {
    return getToken() ? '/' : true
  }
  if (!getToken()) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const store = useUserStore()
  if (!store.userInfo) {
    try {
      await store.loadUserInfo()
    } catch {
      // 拉取用户信息失败不阻断导航（如网关未启动），页面内接口会各自提示
    }
  }
  // 角色未知（上面加载失败）时不做拦截，避免后端不可用反把用户弹回首页
  if (store.userInfo && !hasAnyRole(to.meta.roles, store.roleCodes)) {
    ElMessage.warning(`「${to.meta.title ?? to.path}」需要相应角色，请联系管理员分配`)
    return { path: '/dashboard' }
  }
  return true
})

export default router
