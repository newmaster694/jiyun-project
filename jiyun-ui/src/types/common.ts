/** 后端统一返回结构（成功 2001 有数据 / 2002 纯操作成功，业务失败 5001） */
export interface Result<T = unknown> {
  code: number
  msg: string
  data: T
}

/**
 * 与 jiyun-common 的 Result 常量对齐。
 * 4011 表示凭证失效（未登录 / 会话缺数据范围快照）→ 清 token 跳登录；
 * 4031 表示角色不足 → 只提示，不踢出登录。
 */
export const RESULT_CODE = {
  SUCCESS_DATA: 2001,
  SUCCESS_OP: 2002,
  RELOGIN: 4011,
  FORBIDDEN: 4031,
  FAIL: 5001,
} as const

/** 分页返回结构（无 current/size，页码由前端自行维护） */
export interface PageResult<T> {
  records: T[]
  total: number
}

/** 分页请求参数（query 平铺：number 页码 / limit 每页大小） */
export interface PageQuery {
  number: number
  limit: number
}
