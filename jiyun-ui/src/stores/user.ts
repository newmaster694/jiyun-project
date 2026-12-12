import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import * as authApi from '@/api/auth'
import type { SysUserDetails } from '@/types/system'
import { clearToken, getToken, setToken } from '@/utils/auth'
import { hasAnyRole } from '@/utils/roles'

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const userInfo = ref<SysUserDetails | null>(null)

  /** 当前员工持有的角色码，来自 /sys/user/me 的 roleList */
  const roleCodes = computed(() => (userInfo.value?.roleList ?? []).map((role) => role.roleCode))

  function hasRole(required?: string[]) {
    return hasAnyRole(required, roleCodes.value)
  }

  async function login(username: string, password: string) {
    const t = await authApi.login(username, password)
    token.value = t
    setToken(t)
  }

  async function loadUserInfo() {
    userInfo.value = await authApi.getMe()
  }

  async function logout() {
    try {
      await authApi.logout()
    } finally {
      token.value = ''
      userInfo.value = null
      clearToken()
    }
  }

  return { token, userInfo, roleCodes, hasRole, login, loadUserInfo, logout }
})
