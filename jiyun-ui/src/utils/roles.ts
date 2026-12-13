/**
 * 角色码常量，与后端 com.jiyun.common.security.RoleCodes 一一对应。
 * 两边必须同步：后端的 @SaCheckRole 用的是编译期常量，这里只是用来控制菜单和按钮的显示，
 * 真正的准入判定在后端——前端隐藏只是少弹一次 403，不能当安全边界。
 */
export const ROLE_CODES = {
  ADMIN: 'admin',
  WAREHOUSE_MANAGER: 'warehouse_manager',
  DEVICE_OPS: 'device_ops',
  CUSTOMER_SERVICE: 'customer_service',
  /** 下单方本人，与客服（customer_service）是两个完全不同的角色 */
  CUSTOMER: 'customer',
} as const

export type RoleCode = (typeof ROLE_CODES)[keyof typeof ROLE_CODES]

export const ROLE_LABELS: Record<string, string> = {
  admin: '系统管理员',
  warehouse_manager: '仓管员',
  device_ops: '设备运维',
  customer_service: '客服',
  customer: '客户',
}

/**
 * required 为空表示该入口对所有登录员工开放；否则命中任一角色即可（OR，与后端多角色的
 * SaMode.OR 保持一致）。纯客户账号即使角色匹配，也先会被网关挡在管理端路由之外。
 */
export function hasAnyRole(required: string[] | undefined, owned: string[]): boolean {
  if (!required || required.length === 0) {
    return true
  }
  return required.some((code) => owned.includes(code))
}
