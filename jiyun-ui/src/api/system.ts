import { del, get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'

/** 与后端 com.jiyun.common.security.DataScope 对齐；多角色时取范围最大的 */
export const DATA_SCOPE = {
  ALL: 'ALL',
  WAREHOUSE: 'WAREHOUSE',
  SELF: 'SELF',
} as const

export type DataScope = (typeof DATA_SCOPE)[keyof typeof DATA_SCOPE]

export const DATA_SCOPE_LABELS: Record<DataScope, string> = {
  ALL: '全部数据',
  WAREHOUSE: '所属仓库',
  SELF: '仅本人相关',
}

export const DATA_SCOPE_HINTS: Record<DataScope, string> = {
  ALL: '可以看到所有仓库的数据',
  WAREHOUSE: '只能看到该用户「所属仓库」的数据；未绑定仓库时查不到任何数据',
  SELF: '只能看到与自己直接相关的记录（如指派给我的工单）',
}

export const DATA_SCOPE_OPTIONS: Array<{ value: DataScope; label: string; hint: string }> = [
  { value: DATA_SCOPE.ALL, label: DATA_SCOPE_LABELS.ALL, hint: DATA_SCOPE_HINTS.ALL },
  { value: DATA_SCOPE.WAREHOUSE, label: DATA_SCOPE_LABELS.WAREHOUSE, hint: DATA_SCOPE_HINTS.WAREHOUSE },
  { value: DATA_SCOPE.SELF, label: DATA_SCOPE_LABELS.SELF, hint: DATA_SCOPE_HINTS.SELF },
]

export const DATA_SCOPE_TAG_TYPES: Record<DataScope, 'success' | 'warning' | 'info'> = {
  ALL: 'success',
  WAREHOUSE: 'warning',
  SELF: 'info',
}

export interface SysRoleForm {
  id?: string
  roleCode: string
  roleName: string
  dataScope?: DataScope
  remark?: string
}

export interface SysRoleItem {
  id: string
  roleCode: string
  roleName: string
  dataScope?: DataScope
  remark?: string
  createAt?: string
}

export interface SysUserItem {
  id: string
  username: string
  realName?: string
  idCard?: string
  phone?: string
  email?: string
  warehouseId?: string
  createAt?: string
  updateAt?: string
}

export interface SysUserDetails extends SysUserItem {
  roleList?: SysRoleItem[]
}

/**
 * 下拉选择器用的精简用户信息，对应后端 UserOptionVO。
 * 后端刻意不返回身份证/手机号/邮箱：这个接口是登录级而不是管理员级。
 */
export interface UserOption {
  id: string
  username: string
  realName?: string
  warehouseId?: string
}

export interface SysUserForm {
  id?: string
  username: string
  password?: string
  realName?: string
  idCard?: string
  phone?: string
  email?: string
  warehouseId?: string
  remark?: string
  roles?: Array<{ id: string }>
}

export type QuerySysUserParams = {
  username?: string
  roleId?: string
}

export interface SysOperLog {
  id: string
  userId?: string
  username?: string
  module?: string
  operType?: string
  operContent?: string
  method?: string
  requestUrl?: string
  requestParam?: string
  ip?: string
  status?: boolean
  errorMsg?: string
  createTime?: string
}

export type QueryOperLogParams = {
  userId?: string
  username?: string
  module?: string
  operType?: string
  status?: boolean
  beginTime?: string
  endTime?: string
}

export function getUserPage(params: { number: number; limit: number } & QuerySysUserParams) {
  return get<PageResult<SysUserItem>>('/sys/user/page', params)
}

export function getUserDetails(id: string) {
  return get<SysUserDetails>(`/sys/user/${id}`)
}

/**
 * 按角色码取选择器用的用户列表。
 * 比 getUserPage 松（登录级、不分页），供仓库页展示与换绑仓管员使用。
 */
export function getUserOptions(roleCode: string) {
  return get<UserOption[]>('/sys/user/options', { roleCode })
}

/**
 * 全量替换某仓库下该角色的成员：多选里的人绑到该仓库，被移出的清空所属仓库。
 * 写的是 sys_user.warehouse_id，也就是数据权限读的那一列，改完即时生效。
 */
export function bindWarehouseUsers(data: { warehouseId: string; roleCode: string; userIds: string[] }) {
  return put<void>('/sys/user/warehouse-binding', data)
}

export function createUser(data: SysUserForm) {
  return post<void>('/sys/user', data)
}

export function updateUser(data: SysUserForm) {
  return put<void>('/sys/user', data)
}

export function removeUsers(ids: string[]) {
  return del<void>('/sys/user', { ids })
}

export function getRoleList() {
  return get<SysRoleItem[]>('/sys/role/list')
}

export function getRoleDetails(id: string) {
  return get<SysRoleItem>(`/sys/role/${id}`)
}

export function createRole(data: SysRoleForm) {
  return post<void>('/sys/role', data)
}

export function updateRole(data: SysRoleForm) {
  return put<void>('/sys/role', data)
}

export function removeRoles(ids: string[]) {
  return del<void>('/sys/role', { ids })
}

export function getOperLogPage(params: { number: number; limit: number } & QueryOperLogParams) {
  return get<PageResult<SysOperLog>>('/sys/operlog/page', params)
}
