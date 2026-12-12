import type { PageQuery, PageResult } from '@/types/common'
import type { DictItem, StatusOption } from '@/api/order'
import { UNKNOWN_STATUS_OPTION } from '@/api/order'
import { del, get, post, put } from '@/utils/request'

export interface VehicleDTO {
  id?: string
  plateNo?: string
  vehicleType?: number
  maxLoad?: number
  maxVolume?: number
  warehouseId?: string
  status?: number
}

export type QueryVehicleDTO = {
  plateNo?: string
  vehicleType?: number
  warehouseId?: string
  status?: number
}

export interface VehicleVO {
  id: string
  plateNo: string
  vehicleType?: number
  maxLoad?: number
  maxVolume?: number
  warehouseId?: string
  status?: number
  createTime: string
  updateTime: string
}

export interface RiderDTO {
  id?: string
  userId?: string
  riderName?: string
  phone?: string
  vehicleId?: string
  warehouseId?: string
  workStatus?: number
}

export type QueryRiderDTO = {
  riderName?: string
  phone?: string
  warehouseId?: string
  workStatus?: number
}

export interface RiderVO {
  id: string
  userId?: string
  riderName: string
  phone: string
  vehicleId?: string
  warehouseId?: string
  curLng?: number
  curLat?: number
  workStatus: number
  createTime: string
  updateTime: string
}

export interface RiderLocationDTO {
  riderId: string
  lng: number
  lat: number
}

export interface RiderLocationForm {
  riderId: string
  lng?: number
  lat?: number
}

export interface RiderForm {
  id?: string
  userId: string
  riderName: string
  phone: string
  vehicleId?: string
  warehouseId: string
  workStatus: string | number | boolean | undefined
}

export interface RouteStopItemDTO {
  orderId: string
  address: string
  longitude: number
  latitude: number
  weight?: number
}

export interface RoutePlanCreateDTO {
  warehouseId: string
  warehouseLng: number
  warehouseLat: number
  riderId?: string
  vehicleId?: string
  algorithm?: string
  triggerSource?: number
  deviceId?: string
  stops: RouteStopItemDTO[]
}

export interface RoutePlanForm {
  warehouseId: string
  warehouseLng?: number
  warehouseLat?: number
  riderId?: string
  vehicleId?: string
  algorithm: string
  triggerSource: string | number | boolean | undefined
  deviceId?: string
  stops: RouteStopItemDTO[]
}

export interface AssignRouteDTO {
  planId: string
  riderId?: string
  vehicleId?: string
}

export interface ReorderStopsDTO {
  planId: string
  warehouseLng: number
  warehouseLat: number
  stopIds: string[]
}

export interface StopActionDTO {
  stopId: string
  remark?: string
}

export type QueryRoutePlanDTO = {
  planNo?: string
  warehouseId?: string
  riderId?: string
  status?: number
  beginTime?: string
  endTime?: string
}

export interface RouteStopVO {
  id: string
  planId: string
  seq: number
  orderId: string
  address: string
  longitude: number
  latitude: number
  distance?: number
  eta?: string
  actualArriveAt?: string
  status: number
  statusDesc: string
}

export interface RoutePlanVO {
  id: string
  planNo: string
  warehouseId: string
  riderId?: string
  riderName?: string
  vehicleId?: string
  vehiclePlateNo?: string
  algorithm?: string
  triggerSource?: number
  deviceId?: string
  totalDistance?: number
  totalDuration?: number
  totalWeight?: number
  status: number
  statusDesc: string
  stopCount: number
  startedAt?: string
  finishedAt?: string
  createTime: string
}

export interface RoutePlanDetailsVO extends RoutePlanVO {
  stops?: RouteStopVO[]
}

export type QueryTrackDTO = {
  parcelId?: string
  orderId?: string
  node?: string
  beginTime?: string
  endTime?: string
}

export interface TrackVO {
  id: string
  parcelId: string
  orderId: string
  node: string
  nodeDesc?: string
  warehouseId?: string
  deviceId?: string
  operatorId?: string
  operatorName?: string
  locationDesc?: string
  trackTime: string
  createTime: string
}

export interface WaybillCreateDTO {
  parcelId: string
  orderId: string
}

export interface WaybillOledPushDTO {
  waybillId: string
  oledDeviceId: string
}

export type QueryWaybillDTO = {
  waybillNo?: string
  parcelId?: string
  orderId?: string
  oledPushStatus?: number
}

export interface WaybillVO {
  id: string
  waybillNo: string
  parcelId: string
  orderId: string
  pdfUrl?: string
  qrContent?: string
  antiFakeCode?: string
  oledDeviceId?: string
  oledPushStatus?: number
  printCount?: number
  expireTime?: string
  createTime: string
  updateTime: string
}

export interface WaybillPrintVO {
  id: string
  waybillNo: string
  parcelId: string
  orderId: string
  qrContent?: string
  antiFakeCode?: string
  expireTime?: string
  printCount?: number
  pdfUrl?: string
}

export interface WaybillVerifyVO {
  id: string
  waybillId: string
  verifyCode?: string
  verifyResult: number
  verifyIp?: string
  verifySource?: string
  createTime: string
}

export const VEHICLE_TYPE_OPTIONS: DictItem[] = [
  { value: 1, label: '电动车' },
  { value: 2, label: '面包车' },
  { value: 3, label: '货车' },
]

export const VEHICLE_STATUS_OPTIONS: StatusOption[] = [
  { value: 1, label: '可用', tag: 'success' },
  { value: 0, label: '停用', tag: 'info' },
]

export const RIDER_WORK_STATUS = {
  FREE: 0,
  DELIVERING: 1,
  RESTING: 2,
} as const

export const RIDER_WORK_STATUS_OPTIONS: StatusOption[] = [
  { value: 0, label: '空闲', tag: 'success' },
  { value: 1, label: '配送中', tag: 'warning' },
  { value: 2, label: '休息', tag: 'info' },
]

export const ROUTE_PLAN_STATUS = {
  GENERATED: 0,
  DELIVERING: 1,
  FINISHED: 2,
  CANCELED: 3,
} as const

export const ROUTE_PLAN_STATUS_OPTIONS: StatusOption[] = [
  { value: 0, label: '已生成', tag: 'warning' },
  { value: 1, label: '配送中', tag: 'primary' },
  { value: 2, label: '已完成', tag: 'success' },
  { value: 3, label: '已取消', tag: 'info' },
]

export const ROUTE_STOP_STATUS = {
  PENDING: 0,
  ARRIVED: 1,
  SIGNED: 2,
  ABNORMAL: 3,
} as const

export const ROUTE_STOP_STATUS_OPTIONS: StatusOption[] = [
  { value: 0, label: '待配送', tag: 'info' },
  { value: 1, label: '已到达', tag: 'primary' },
  { value: 2, label: '已签收', tag: 'success' },
  { value: 3, label: '异常', tag: 'danger' },
]

export interface AlgorithmOption {
  value: string
  label: string
  implemented: boolean
}

export const ROUTE_ALGORITHM_OPTIONS: AlgorithmOption[] = [
  { value: 'GREEDY', label: '顺序规划（GREEDY）', implemented: true },
  { value: 'NN', label: '最近邻启发式（NN）', implemented: true },
  { value: 'GA', label: '遗传算法（GA）', implemented: true },
  { value: 'ACO', label: '蚁群算法（ACO，未实现）', implemented: false },
  { value: 'MAP_API', label: '地图API（MAP_API，未实现）', implemented: false },
]

export const TRIGGER_SOURCE_OPTIONS: DictItem[] = [
  { value: 1, label: '硬件按键' },
  { value: 2, label: '后台手动' },
]

export const TRACK_NODE_OPTIONS: DictItem[] = [
  { value: 'INBOUND', label: '入库' },
  { value: 'WEIGH', label: '称重质检' },
  { value: 'SORT', label: '分拣' },
  { value: 'OUTBOUND', label: '出库' },
  { value: 'TRANSPORT', label: '运输' },
  { value: 'SIGN', label: '签收' },
]

export const OLED_PUSH_STATUS_OPTIONS: StatusOption[] = [
  { value: 0, label: '未下发', tag: 'info' },
  { value: 1, label: '已下发', tag: 'warning' },
  { value: 2, label: '显示确认', tag: 'success' },
]

export const VERIFY_RESULT_OPTIONS: StatusOption[] = [
  { value: 1, label: '真', tag: 'success' },
  { value: 2, label: '假（解密失败/不匹配）', tag: 'danger' },
  { value: 3, label: '已过期', tag: 'warning' },
]

export function dictLabel(options: DictItem[], value?: number | string): string {
  return options.find((item) => item.value === value)?.label ?? '-'
}

export function statusOption(options: StatusOption[], status?: number): StatusOption {
  return options.find((item) => item.value === status) ?? UNKNOWN_STATUS_OPTION
}

export function vehicleStatusOption(status?: number): StatusOption {
  return statusOption(VEHICLE_STATUS_OPTIONS, status)
}

export function riderWorkStatusOption(status?: number): StatusOption {
  return statusOption(RIDER_WORK_STATUS_OPTIONS, status)
}

export function routePlanStatusOption(status?: number): StatusOption {
  return statusOption(ROUTE_PLAN_STATUS_OPTIONS, status)
}

export function routeStopStatusOption(status?: number): StatusOption {
  return statusOption(ROUTE_STOP_STATUS_OPTIONS, status)
}

export function oledPushStatusOption(status?: number): StatusOption {
  return statusOption(OLED_PUSH_STATUS_OPTIONS, status)
}

export function verifyResultOption(result?: number): StatusOption {
  return statusOption(VERIFY_RESULT_OPTIONS, result)
}

export function createVehicle(data: VehicleDTO): Promise<void> {
  return post<void>('/logistics/vehicle', data)
}

export function updateVehicle(data: VehicleDTO): Promise<void> {
  return put<void>('/logistics/vehicle', data)
}

export function deleteVehicles(ids: string[]): Promise<void> {
  return del<void>('/logistics/vehicle', { ids })
}

export function changeVehicleStatus(id: string, status: number): Promise<void> {
  return put<void>(`/logistics/vehicle/${id}/status`, undefined, { params: { status } })
}

export function getVehiclePage(params: PageQuery & QueryVehicleDTO): Promise<PageResult<VehicleVO>> {
  return get<PageResult<VehicleVO>>('/logistics/vehicle/page', params)
}

export function getVehicleDetails(id: string): Promise<VehicleVO> {
  return get<VehicleVO>(`/logistics/vehicle/${id}`)
}

export function createRider(data: RiderDTO): Promise<void> {
  return post<void>('/logistics/rider', data)
}

export function updateRider(data: RiderDTO): Promise<void> {
  return put<void>('/logistics/rider', data)
}

export function deleteRiders(ids: string[]): Promise<void> {
  return del<void>('/logistics/rider', { ids })
}

export function changeRiderWorkStatus(id: string, workStatus: number): Promise<void> {
  return put<void>(`/logistics/rider/${id}/work-status`, undefined, { params: { workStatus } })
}

export function reportRiderLocation(data: RiderLocationDTO): Promise<void> {
  return put<void>('/logistics/rider/location', data)
}

export function getRiderPage(params: PageQuery & QueryRiderDTO): Promise<PageResult<RiderVO>> {
  return get<PageResult<RiderVO>>('/logistics/rider/page', params)
}

export function getRiderDetails(id: string): Promise<RiderVO> {
  return get<RiderVO>(`/logistics/rider/${id}`)
}

export function createRoutePlan(data: RoutePlanCreateDTO): Promise<string> {
  return post<string>('/logistics/route', data)
}

export function assignRoute(data: AssignRouteDTO): Promise<void> {
  return put<void>('/logistics/route/assign', data)
}

export function reorderRouteStops(data: ReorderStopsDTO): Promise<void> {
  return put<void>('/logistics/route/reorder', data)
}

export function startRoutePlan(id: string): Promise<void> {
  return put<void>(`/logistics/route/${id}/start`)
}

export function cancelRoutePlan(id: string): Promise<void> {
  return put<void>(`/logistics/route/${id}/cancel`)
}

export function getRoutePlanPage(params: PageQuery & QueryRoutePlanDTO): Promise<PageResult<RoutePlanVO>> {
  return get<PageResult<RoutePlanVO>>('/logistics/route/page', params)
}

export function getRoutePlanDetails(id: string): Promise<RoutePlanDetailsVO> {
  return get<RoutePlanDetailsVO>(`/logistics/route/${id}`)
}

export function listRouteStops(id: string): Promise<RouteStopVO[]> {
  return get<RouteStopVO[]>(`/logistics/route/${id}/stops`)
}

export function arriveStop(data: StopActionDTO): Promise<void> {
  return put<void>('/logistics/route/stop/arrive', data)
}

export function signStop(data: StopActionDTO): Promise<void> {
  return put<void>('/logistics/route/stop/sign', data)
}

export function abnormalStop(data: StopActionDTO): Promise<void> {
  return put<void>('/logistics/route/stop/abnormal', data)
}

export function getTrackByParcel(parcelId: string): Promise<TrackVO[]> {
  return get<TrackVO[]>(`/logistics/track/parcel/${parcelId}`)
}

export function getTrackByOrder(orderId: string): Promise<TrackVO[]> {
  return get<TrackVO[]>(`/logistics/track/order/${orderId}`)
}

export function getTrackPage(params: PageQuery & QueryTrackDTO): Promise<PageResult<TrackVO>> {
  return get<PageResult<TrackVO>>('/logistics/track/page', params)
}

export function createWaybill(data: WaybillCreateDTO): Promise<string> {
  return post<string>('/logistics/waybill', data)
}

export function pushWaybillToOled(data: WaybillOledPushDTO): Promise<void> {
  return post<void>('/logistics/waybill/oled-push', data)
}

export function confirmWaybillOled(id: string): Promise<void> {
  return put<void>(`/logistics/waybill/${id}/oled-confirm`)
}

export function printWaybill(id: string): Promise<void> {
  return put<void>(`/logistics/waybill/${id}/print`)
}

export function getWaybillPrintData(id: string): Promise<WaybillPrintVO> {
  return get<WaybillPrintVO>(`/logistics/waybill/${id}/print-data`)
}

export function getWaybillPage(params: PageQuery & QueryWaybillDTO): Promise<PageResult<WaybillVO>> {
  return get<PageResult<WaybillVO>>('/logistics/waybill/page', params)
}

export function listWaybillVerifyRecords(id: string): Promise<WaybillVerifyVO[]> {
  return get<WaybillVerifyVO[]>(`/logistics/waybill/${id}/verify-records`)
}
