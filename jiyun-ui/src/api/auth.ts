import axios from 'axios'
import type { Result } from '@/types/common'
import type { SysUserDetails } from '@/types/system'
import { deepCamelKeys, deepSnakeKeys } from '@/utils/case'
import { get, post } from '@/utils/request'

/**
 * 员工登录：token 不在 body 中，由 Sa-Token 写入响应头 Authorization。
 * 因此这里绕开统一拦截器，使用裸 axios 拿完整响应。
 */
export async function login(username: string, password: string): Promise<string> {
  const resp = await axios.post<Result<void>>(
    '/api/sys/user/login/username',
    deepSnakeKeys({
      principal: username,
      certificate: password,
      extra: {},
    }),
  )
  const body = deepCamelKeys(resp.data) as Result<void>
  if (body.code !== 2001 && body.code !== 2002) {
    throw new Error(body.msg || '登录失败')
  }
  const token = resp.headers['authorization'] as string | undefined
  if (!token) {
    throw new Error('登录失败：响应头未返回 token')
  }
  return token
}

export function getMe(): Promise<SysUserDetails> {
  return get<SysUserDetails>('/sys/user/me')
}

export function logout(): Promise<void> {
  return post<void>('/sys/user/logout')
}
