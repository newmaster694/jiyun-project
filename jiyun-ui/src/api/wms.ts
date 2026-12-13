import type { PageQuery, PageResult } from '@/types/common'
import { del, download, get, post, put } from '@/utils/request'

export type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

export const WAREHOUSE_STATUS = { DISABLED: 0, ENABLED: 1 } as const
export type WarehouseStatus = (typeof WAREHOUSE_STATUS)[keyof typeof WAREHOUSE_STATUS]
export const WAREHOUSE_STATUS_LABELS: Record<WarehouseStatus, string> = { 0: '停用', 1: '启用' }
export const WAREHOUSE_STATUS_TAG_TYPES: Record<WarehouseStatus, TagType> = { 0: 'danger', 1: 'success' }

export const LOCATION_STATUS = { FREE: 0, OCCUPIED: 1, LOCKED: 2, DISABLED: 3 } as const
export type LocationStatus = (typeof LOCATION_STATUS)[keyof typeof LOCATION_STATUS]
export const LOCATION_STATUS_LABELS: Record<LocationStatus, string> = { 0: '空闲', 1: '占用', 2: '锁定', 3: '禁用' }
export const LOCATION_STATUS_TAG_TYPES: Record<LocationStatus, TagType> = {
  0: 'success',
  1: 'primary',
  2: 'warning',
  3: 'danger',
}

export const STOCK_RECORD_TYPE = { INBOUND: 1, OUTBOUND: 2, TRANSFER: 3, ADJUST: 4 } as const
export type StockRecordType = (typeof STOCK_RECORD_TYPE)[keyof typeof STOCK_RECORD_TYPE]
export const STOCK_RECORD_TYPE_LABELS: Record<StockRecordType, string> = {
  1: '入库',
  2: '出库',
  3: '移库',
  4: '盘点调整',
}
export const STOCK_RECORD_TYPE_TAG_TYPES: Record<StockRecordType, TagType> = {
  1: 'success',
  2: 'warning',
  3: 'primary',
  4: 'info',
}

export const INBOUND_MATCH_STATUS = { UNMATCHED: 0, MATCHED: 1, WEIGHT_ABNORMAL: 2, TAG_NOT_FOUND: 3 } as const
export type InboundMatchStatus = (typeof INBOUND_MATCH_STATUS)[keyof typeof INBOUND_MATCH_STATUS]
export const INBOUND_MATCH_STATUS_LABELS: Record<InboundMatchStatus, string> = {
  0: '未匹配',
  1: '匹配成功',
  2: '重量异常',
  3: '无此标签',
}
export const INBOUND_MATCH_STATUS_TAG_TYPES: Record<InboundMatchStatus, TagType> = {
  0: 'info',
  1: 'success',
  2: 'danger',
  3: 'warning',
}

export const SORT_TASK_STATUS = {
  QUEUED: 0,
  ISSUED: 1,
  EXECUTING: 2,
  SUCCESS: 3,
  JAMMED: 4,
  INTERVENED: 5,
  CANCELED: 6,
} as const
export type SortTaskStatus = (typeof SORT_TASK_STATUS)[keyof typeof SORT_TASK_STATUS]
export const SORT_TASK_STATUS_LABELS: Record<SortTaskStatus, string> = {
  0: '排队中',
  1: '已下发',
  2: '执行中',
  3: '成功',
  4: '卡货',
  5: '人工介入',
  6: '取消',
}
export const SORT_TASK_STATUS_TAG_TYPES: Record<SortTaskStatus, TagType> = {
  0: 'info',
  1: 'primary',
  2: 'warning',
  3: 'success',
  4: 'danger',
  5: 'warning',
  6: 'info',
}

export const SORT_CHANNEL_STATUS = { DISABLED: 0, ENABLED: 1 } as const
export type SortChannelStatus = (typeof SORT_CHANNEL_STATUS)[keyof typeof SORT_CHANNEL_STATUS]
export const SORT_CHANNEL_STATUS_LABELS: Record<SortChannelStatus, string> = { 0: '停用', 1: '可用' }
export const SORT_CHANNEL_STATUS_TAG_TYPES: Record<SortChannelStatus, TagType> = { 0: 'danger', 1: 'success' }

export interface Warehouse {
  id: string
  warehouseCode: string
  warehouseName: string
  address?: string | null
  longitude?: number | null
  latitude?: number | null
  status: number
  createTime: string
  updateTime: string
}

export interface WarehouseDTO {
  id?: string
  warehouseCode: string
  warehouseName: string
  address?: string
  longitude?: number
  latitude?: number
  status?: number
}

export type QueryWarehouseDTO = {
  warehouseCode?: string
  warehouseName?: string
  status?: number
}

export function getWarehousePage(params: PageQuery & QueryWarehouseDTO): Promise<PageResult<Warehouse>> {
  return get<PageResult<Warehouse>>('/wms/warehouse/page', params)
}

export function getWarehouseEnabledList(): Promise<Warehouse[]> {
  return get<Warehouse[]>('/wms/warehouse/list')
}

export function getWarehouse(id: string): Promise<Warehouse> {
  return get<Warehouse>(`/wms/warehouse/${id}`)
}

export function createWarehouse(data: WarehouseDTO): Promise<void> {
  return post<void>('/wms/warehouse', data)
}

export function updateWarehouse(data: WarehouseDTO): Promise<void> {
  return put<void>('/wms/warehouse', data)
}

/**
 * 删除仓库。后端会先解除这些仓库下所有员工的所属仓库再删本地行。
 * @returns 被解除归属的员工数
 */
export function deleteWarehouses(ids: string[]): Promise<number> {
  return del<number>('/wms/warehouse', { ids })
}

export function changeWarehouseStatus(id: string, status: number): Promise<void> {
  return put<void>(`/wms/warehouse/${id}/status`, undefined, { params: { status } })
}

export interface Location {
  id: string
  warehouseId: string
  locationCode: string
  area: string
  rack: string
  layer: string
  capacity?: number | null
  used?: number | null
  status: number
  createTime: string
  updateTime: string
}

export interface LocationDTO {
  id?: string
  warehouseId?: string
  locationCode: string
  area: string
  rack: string
  layer: string
  capacity?: number
  status?: number
}

export type QueryLocationDTO = {
  warehouseId?: string
  locationCode?: string
  area?: string
  status?: number
}

export function getLocationPage(params: PageQuery & QueryLocationDTO): Promise<PageResult<Location>> {
  return get<PageResult<Location>>('/wms/location/page', params)
}

export function getLocation(id: string): Promise<Location> {
  return get<Location>(`/wms/location/${id}`)
}

export function createLocation(data: LocationDTO): Promise<void> {
  return post<void>('/wms/location', data)
}

export function updateLocation(data: LocationDTO): Promise<void> {
  return put<void>('/wms/location', data)
}

export function deleteLocation(id: string): Promise<void> {
  return del<void>(`/wms/location/${id}`)
}

export function changeLocationStatus(id: string, status: number): Promise<void> {
  return put<void>(`/wms/location/${id}/status`, undefined, { params: { status } })
}

export interface InventoryVO {
  id: string
  warehouseId: string
  warehouseName?: string | null
  locationId: string
  locationCode?: string | null
  skuCode: string
  skuName: string
  category?: string | null
  quantity: number
  totalWeight?: number | null
  safetyStock?: number | null
  unit?: string | null
  belowSafety?: boolean | null
  createTime: string
  updateTime: string
}

export interface InventoryDTO {
  id?: string
  locationId?: string
  skuCode: string
  skuName: string
  category?: string
  quantity?: number
  safetyStock?: number
  unit?: string
  totalWeight?: number
}

export type QueryInventoryDTO = {
  warehouseId?: string
  locationId?: string
  skuCode?: string
  skuName?: string
  category?: string
  belowSafety?: boolean
}

export interface StockChangeDTO {
  inventoryId?: string
  quantity?: number
  parcelId?: string
  remark?: string
}

export interface StockTransferDTO {
  fromInventoryId?: string
  toLocationId?: string
  quantity?: number
  remark?: string
}

export interface StockAdjustDTO {
  inventoryId?: string
  actualQuantity?: number
  remark?: string
}

export interface ImportResultVO {
  total: number
  successCount: number
  failCount: number
  errors?: string[] | null
}

export function getInventoryPage(params: PageQuery & QueryInventoryDTO): Promise<PageResult<InventoryVO>> {
  return get<PageResult<InventoryVO>>('/wms/inventory/page', params)
}

export function createInventory(data: InventoryDTO): Promise<void> {
  return post<void>('/wms/inventory', data)
}

export function updateInventory(data: InventoryDTO): Promise<void> {
  return put<void>('/wms/inventory', data)
}

export function deleteInventory(id: string): Promise<void> {
  return del<void>(`/wms/inventory/${id}`)
}

export function stockIn(data: StockChangeDTO): Promise<void> {
  return post<void>('/wms/inventory/stock-in', data)
}

export function stockOut(data: StockChangeDTO): Promise<void> {
  return post<void>('/wms/inventory/stock-out', data)
}

export function transferStock(data: StockTransferDTO): Promise<void> {
  return post<void>('/wms/inventory/transfer', data)
}

export function adjustStock(data: StockAdjustDTO): Promise<void> {
  return post<void>('/wms/inventory/adjust', data)
}

export function getSafetyAlerts(warehouseId?: string): Promise<InventoryVO[]> {
  return get<InventoryVO[]>('/wms/inventory/alerts', { warehouseId })
}

export function importInventory(data: FormData): Promise<ImportResultVO> {
  return post<ImportResultVO>('/wms/inventory/import', data)
}

export function downloadInventoryTemplate(): Promise<void> {
  return download('/wms/inventory/import/template', '库存导入模板.xlsx')
}

export interface StockRecord {
  id: string
  warehouseId?: string | null
  locationId?: string | null
  skuCode?: string | null
  parcelId?: string | null
  type: number
  quantity: number
  beforeQty?: number | null
  afterQty?: number | null
  operatorId?: string | null
  deviceId?: string | null
  remark?: string | null
  createTime: string
}

export type QueryStockRecordDTO = {
  warehouseId?: string
  locationId?: string
  skuCode?: string
  parcelId?: string
  type?: number
  beginTime?: string
  endTime?: string
}

export function getStockRecordPage(params: PageQuery & QueryStockRecordDTO): Promise<PageResult<StockRecord>> {
  return get<PageResult<StockRecord>>('/wms/stock-record/page', params)
}

export interface InboundRecordVO {
  id: string
  deviceId?: string | null
  rfidTag: string
  weight?: number | null
  parcelId?: string | null
  orderId?: string | null
  matchStatus: number
  matchStatusDesc?: string | null
  weightDeviation?: number | null
  deviceTime?: string | null
  createTime: string
}

export interface InboundMatchDTO {
  parcelId?: string
  orderId?: string
  declaredWeight?: number
}

export type QueryInboundDTO = {
  rfidTag?: string
  matchStatus?: number
  deviceId?: string
  parcelId?: string
  beginTime?: string
  endTime?: string
}

export function getInboundPage(params: PageQuery & QueryInboundDTO): Promise<PageResult<InboundRecordVO>> {
  return get<PageResult<InboundRecordVO>>('/wms/inbound/page', params)
}

export function getInboundDetails(id: string): Promise<InboundRecordVO> {
  return get<InboundRecordVO>(`/wms/inbound/${id}`)
}

export function matchInbound(id: string, data: InboundMatchDTO): Promise<void> {
  return put<void>(`/wms/inbound/${id}/match`, data)
}

export interface SortTaskVO {
  id: string
  taskNo: string
  parcelId?: string | null
  deviceId?: string | null
  channelNo?: number | null
  channelName?: string | null
  cmdTopic?: string | null
  cmdPayload?: string | null
  status: number
  statusDesc?: string | null
  issuedAt?: string | null
  finishedAt?: string | null
  resultTopic?: string | null
  failReason?: string | null
  interveneUserId?: string | null
  createTime: string
}

export interface SortTaskCreateDTO {
  parcelId?: string
  deviceId?: string
  channelNo?: number
}

export interface HandleSortTaskDTO {
  taskId?: string
  reason?: string
}

export type QuerySortTaskDTO = {
  taskNo?: string
  parcelId?: string
  deviceId?: string
  status?: number
  beginTime?: string
  endTime?: string
}

export function getSortTaskPage(params: PageQuery & QuerySortTaskDTO): Promise<PageResult<SortTaskVO>> {
  return get<PageResult<SortTaskVO>>('/wms/sort/task/page', params)
}

export function getSortTaskDetails(id: string): Promise<SortTaskVO> {
  return get<SortTaskVO>(`/wms/sort/task/${id}`)
}

export function createSortTask(data: SortTaskCreateDTO): Promise<string> {
  return post<string>('/wms/sort/task', data)
}

export function issueSortTask(data: HandleSortTaskDTO): Promise<void> {
  return put<void>('/wms/sort/task/issue', data)
}

export function interveneSortTask(data: HandleSortTaskDTO): Promise<void> {
  return put<void>('/wms/sort/task/intervene', data)
}

export function cancelSortTask(data: HandleSortTaskDTO): Promise<void> {
  return put<void>('/wms/sort/task/cancel', data)
}

export interface SortChannel {
  id: string
  deviceId: string
  channelNo: number
  channelName: string
  destRule?: string | null
  status: number
  createTime: string
  updateTime: string
}

export interface SortChannelDTO {
  id?: string
  deviceId?: string
  channelNo?: number
  channelName: string
  destRule?: string
  status?: number
}

export function getSortChannelList(deviceId: string): Promise<SortChannel[]> {
  return get<SortChannel[]>('/wms/sort/channel/list', { deviceId })
}

export function getSortChannel(id: string): Promise<SortChannel> {
  return get<SortChannel>(`/wms/sort/channel/${id}`)
}

export function createSortChannel(data: SortChannelDTO): Promise<void> {
  return post<void>('/wms/sort/channel', data)
}

export function updateSortChannel(data: SortChannelDTO): Promise<void> {
  return put<void>('/wms/sort/channel', data)
}

export function deleteSortChannels(ids: string[]): Promise<void> {
  return del<void>('/wms/sort/channel', { ids })
}

export function changeSortChannelStatus(id: string, status: number): Promise<void> {
  return put<void>(`/wms/sort/channel/${id}/status`, undefined, { params: { status } })
}
