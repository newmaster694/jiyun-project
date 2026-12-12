/** 雪花ID经后端 Jackson 定制统一序列化为 string，前端一律按 string 处理 */
export interface SysRole {
  id: string
  roleCode: string
  roleName: string
  /** 数据范围：ALL 全部 / WAREHOUSE 所属仓库 / SELF 仅本人相关 */
  dataScope?: string
  remark?: string
  createAt?: string
}

export interface SysUserVO {
  id: string
  username: string
  realName?: string
  idCard?: string
  phone?: string
  email?: string
  /** 所属仓库，决定该员工在 WAREHOUSE 数据范围下能看到哪些行 */
  warehouseId?: string
  createAt?: string
  updateAt?: string
}

export interface SysUserDetails extends SysUserVO {
  roleList?: SysRole[]
}
