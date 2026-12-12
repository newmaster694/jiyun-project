import type { App, Directive } from 'vue'
import { useUserStore } from '@/stores/user'

/**
 * v-role="['admin']" —— 当前员工不含任一指定角色时隐藏该元素。
 *
 * 用 display:none 而不是把节点从 DOM 里摘掉：表格操作列的按钮会随分页/刷新重渲染，
 * 直接 removeChild 会让 Vue 的补丁锚点错位，偶发「按钮整列消失」。
 *
 * 这只是少弹一次 403，不是安全边界——准入判定在后端的 @SaCheckRole。
 */
const roleDirective: Directive<HTMLElement, string | string[]> = {
  mounted(el, binding) {
    const codes = Array.isArray(binding.value) ? binding.value : [binding.value]
    if (!useUserStore().hasRole(codes)) {
      el.style.display = 'none'
    }
  },
}

export function setupRoleDirective(app: App) {
  app.directive('role', roleDirective)
}
