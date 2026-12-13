import type { PageQuery, PageResult } from '@/types/common'
import { del, download, get, post, put } from '@/utils/request'

export type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

export interface StatusOption {
  value: number
  label: string
  tag: TagType
}

export interface DictItem {
  value: number | string
  label: string
  tag?: TagType
}

export interface OrderItemDTO {
  goodsName?: string
  category?: string
  declaredWeight?: number
  rfidTag?: string
}

export interface OrderDTO {
  id?: string
  customerId?: string
  warehouseId?: string
  receiverName?: string
  receiverPhone?: string
  receiverAddress?: string
  receiverLng?: number
  receiverLat?: number
  declaredWeight?: number
  totalAmount?: number
  remark?: string
  items?: OrderItemDTO[]
}

export interface AuditOrderDTO {
  orderId: string
  pass: boolean
  remark?: string
}

export interface AuditOrderForm {
  orderId: string
  pass: boolean | string | number | undefined
  remark: string
}

export type QueryOrderDTO = {
  orderNo?: string
  customerId?: string
  status?: number
  warehouseId?: string
  beginTime?: string
  endTime?: string
}

export interface OrderVO {
  id: string
  orderNo: string
  customerId: string
  warehouseId?: string
  receiverName: string
  receiverPhone: string
  receiverAddress: string
  receiverLng?: number
  receiverLat?: number
  declaredWeight?: number
  totalAmount?: number
  status: number
  statusDesc: string
  parcelCount: number
  auditUserId?: string
  auditTime?: string
  signTime?: string
  remark?: string
  createTime: string
  updateTime: string
}

export interface ParcelVO {
  id: string
  parcelNo: string
  orderId: string
  rfidTag?: string
  declaredWeight?: number
  actualWeight?: number
  weightDeviation?: number
  weightAbnormal?: boolean
  goodsName?: string
  category?: string
  status: number
  statusDesc: string
  locationId?: string
  sortChannel?: number
  createTime: string
  updateTime: string
}

export interface OrderDetailsVO extends OrderVO {
  parcels?: ParcelVO[]
}

export interface ParcelDTO {
  id?: string
  orderId?: string
  rfidTag?: string
  declaredWeight?: number
  goodsName?: string
  category?: string
}

export interface ParcelBindRfidDTO {
  parcelId: string
  rfidTag: string
}

export type QueryParcelDTO = {
  parcelNo?: string
  orderId?: string
  rfidTag?: string
  status?: number
  category?: string
  weightAbnormal?: boolean
}

export interface ImportResultVO {
  total: number
  successCount: number
  failCount: number
  errors: string[]
}

export const ORDER_STATUS = {
  PENDING_AUDIT: 0,
  AUDITED: 1,
  WAREHOUSED: 2,
  SORTING: 3,
  DISPATCHED: 4,
  IN_TRANSIT: 5,
  SIGNED: 6,
  CANCELED: 7,
} as const

export const ORDER_STATUS_OPTIONS: StatusOption[] = [
  { value: 0, label: '待审核', tag: 'warning' },
  { value: 1, label: '已审核', tag: 'primary' },
  { value: 2, label: '已入库', tag: 'primary' },
  { value: 3, label: '分拣中', tag: 'warning' },
  { value: 4, label: '已出库', tag: 'primary' },
  { value: 5, label: '运输中', tag: 'warning' },
  { value: 6, label: '已签收', tag: 'success' },
  { value: 7, label: '已取消', tag: 'info' },
]

export const PARCEL_STATUS = {
  PENDING_INBOUND: 0,
  INBOUNDED: 1,
  WEIGH_DONE: 2,
  PENDING_SORT: 3,
  SORTING: 4,
  SORTED: 5,
  DISPATCHED: 6,
  IN_TRANSIT: 7,
  SIGNED: 8,
} as const

export const PARCEL_STATUS_OPTIONS: StatusOption[] = [
  { value: 0, label: '待入库', tag: 'info' },
  { value: 1, label: '已入库', tag: 'primary' },
  { value: 2, label: '称重完成', tag: 'primary' },
  { value: 3, label: '待分拣', tag: 'warning' },
  { value: 4, label: '分拣中', tag: 'warning' },
  { value: 5, label: '已分拣', tag: 'primary' },
  { value: 6, label: '已出库', tag: 'primary' },
  { value: 7, label: '运输中', tag: 'warning' },
  { value: 8, label: '已签收', tag: 'success' },
]

export const UNKNOWN_STATUS_OPTION: StatusOption = { value: -1, label: '未知', tag: 'info' }

export function orderStatusOption(status?: number): StatusOption {
  return ORDER_STATUS_OPTIONS.find((item) => item.value === status) ?? UNKNOWN_STATUS_OPTION
}

export function parcelStatusOption(status?: number): StatusOption {
  return PARCEL_STATUS_OPTIONS.find((item) => item.value === status) ?? UNKNOWN_STATUS_OPTION
}

export function createOrder(data: OrderDTO): Promise<string> {
  return post<string>('/order', data)
}

export function updateOrder(data: OrderDTO): Promise<void> {
  return put<void>('/order', data)
}

export function deleteOrders(ids: string[]): Promise<void> {
  return del<void>('/order', { ids })
}

export function auditOrder(data: AuditOrderDTO): Promise<void> {
  return put<void>('/order/audit', data)
}

export function cancelOrder(id: string, remark?: string): Promise<void> {
  return put<void>(`/order/${id}/cancel`, undefined, { params: { remark } })
}

export function getOrderPage(params: PageQuery & QueryOrderDTO): Promise<PageResult<OrderVO>> {
  return get<PageResult<OrderVO>>('/order/page', params)
}

export function getOrderDetails(id: string): Promise<OrderDetailsVO> {
  return get<OrderDetailsVO>(`/order/${id}`)
}

export function importOrders(file: File): Promise<ImportResultVO> {
  const formData = new FormData()
  formData.append('file', file)
  return post<ImportResultVO>('/order/import', formData)
}

export function downloadOrderTemplate(): Promise<void> {
  return download('/order/import/template', '订单导入模板.xlsx')
}

export function createParcel(data: ParcelDTO): Promise<string> {
  return post<string>('/order/parcel', data)
}

export function updateParcel(data: ParcelDTO): Promise<void> {
  return put<void>('/order/parcel', data)
}

export function bindParcelRfid(data: ParcelBindRfidDTO): Promise<void> {
  return put<void>('/order/parcel/rfid', data)
}

export function getParcelPage(params: PageQuery & QueryParcelDTO): Promise<PageResult<ParcelVO>> {
  return get<PageResult<ParcelVO>>('/order/parcel/page', params)
}

export function getParcelDetails(id: string): Promise<ParcelVO> {
  return get<ParcelVO>(`/order/parcel/${id}`)
}

/** 对应后端 OrderBriefVO */
export interface OrderBrief {
  id: string
  orderNo: string
  customerId?: string
  warehouseId?: string
  status?: number
}

/** 对应后端 ParcelBriefVO */
export interface ParcelBrief {
  id: string
  parcelNo: string
  orderId?: string
  goodsName?: string
}

/**
 * 按 id 批量取订单简报，把其它表里的 orderId 主键翻成订单号。
 * 单次上限 200，且受数据权限过滤：查不到的 id 需要调用方回退显示原主键。
 */
export function getOrderBrief(ids: string[]): Promise<OrderBrief[]> {
  return post<OrderBrief[]>('/order/brief', { ids })
}

/** 按 id 批量取包裹简报，把 parcelId 翻成包裹编号 */
export function getParcelBrief(ids: string[]): Promise<ParcelBrief[]> {
  return post<ParcelBrief[]>('/order/parcel/brief', { ids })
}
