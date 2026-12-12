import { del, get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'

export interface DictOption {
  value: number
  label: string
  tag?: 'primary' | 'success' | 'info' | 'warning' | 'danger'
}

export const DEVICE_TYPE_OPTIONS: DictOption[] = [
  { value: 1, label: '环境监测' },
  { value: 2, label: '称重RFID' },
  { value: 3, label: '分拣执行' },
  { value: 4, label: '路径按键' },
  { value: 5, label: '串口终端' },
  { value: 6, label: 'OLED面单' },
]

export const ONLINE_STATUS_OPTIONS: DictOption[] = [
  { value: 0, label: '离线', tag: 'info' },
  { value: 1, label: '在线', tag: 'success' },
]

export const RUN_STATUS_OPTIONS: DictOption[] = [
  { value: 1, label: '正常', tag: 'success' },
  { value: 2, label: '故障', tag: 'danger' },
  { value: 3, label: '维护', tag: 'warning' },
]

export const OTA_STATUS_OPTIONS: DictOption[] = [
  { value: 0, label: '待下发', tag: 'info' },
  { value: 1, label: '已下发', tag: 'primary' },
  { value: 2, label: '升级中', tag: 'warning' },
  { value: 3, label: '成功', tag: 'success' },
  { value: 4, label: '失败', tag: 'danger' },
]

export const OTA_PENDING = 0

export const ALARM_SOURCE_OPTIONS: DictOption[] = [
  { value: 1, label: '环境' },
  { value: 2, label: '称重' },
  { value: 3, label: '分拣' },
  { value: 4, label: '库存' },
  { value: 5, label: '设备离线' },
  { value: 6, label: '绩效' },
]

export const ALARM_LEVEL_OPTIONS: DictOption[] = [
  { value: 1, label: '紧急', tag: 'danger' },
  { value: 2, label: '重要', tag: 'warning' },
  { value: 3, label: '提示', tag: 'info' },
]

export const ALARM_STATUS_OPTIONS: DictOption[] = [
  { value: 0, label: '未处理', tag: 'danger' },
  { value: 1, label: '处理中', tag: 'warning' },
  { value: 2, label: '已处理', tag: 'success' },
  { value: 3, label: '已忽略', tag: 'info' },
]

export const CONTROL_TYPE_OPTIONS: DictOption[] = [
  { value: 1, label: '开排风扇', tag: 'success' },
  { value: 2, label: '关排风扇', tag: 'info' },
  { value: 3, label: '声光报警', tag: 'danger' },
  { value: 4, label: '解除报警', tag: 'primary' },
]

export const NOTIFY_CHANNEL_OPTIONS = [
  { value: 'SITE', label: '站内信' },
  { value: 'EMAIL', label: '邮件' },
  { value: 'SMS', label: '短信' },
  { value: 'BUZZER', label: '声光报警' },
]

export const COMPARE_OP_OPTIONS = ['>', '>=', '<', '<=', '=']

export function dictLabel(options: DictOption[], value: number | null | undefined): string {
  return options.find((item) => item.value === value)?.label ?? '-'
}

export function dictTag(options: DictOption[], value: number | null | undefined): 'primary' | 'success' | 'info' | 'warning' | 'danger' {
  return options.find((item) => item.value === value)?.tag ?? 'info'
}

export function channelLabel(channel: string): string {
  return NOTIFY_CHANNEL_OPTIONS.find((item) => item.value === channel)?.label ?? channel
}

export interface WarehouseOption {
  id: string
  warehouseCode: string
  warehouseName: string
}

export function getWarehouseOptions(): Promise<WarehouseOption[]> {
  return get<WarehouseOption[]>('/wms/warehouse/list')
}

export interface IotDevice {
  id: string
  deviceCode: string
  deviceName: string
  deviceType: number
  warehouseId: string | null
  locationDesc: string | null
  mcuModel: string | null
  firmwareVer: string | null
  ipAddress: string | null
  mqttClientId: string | null
  onlineStatus: number
  lastOnlineAt: string | null
  runStatus: number
  remark: string | null
  createTime: string
  updateTime: string
}

export interface DeviceDTO {
  id?: string
  deviceCode: string
  deviceName: string
  deviceType: number | null
  warehouseId?: string | null
  locationDesc?: string
  mcuModel?: string
  firmwareVer?: string
  ipAddress?: string
  mqttClientId?: string
  runStatus?: number | null
  remark?: string
}

export type QueryDeviceDTO = {
  deviceCode?: string | null
  deviceName?: string | null
  deviceType?: number | null
  warehouseId?: string | null
  onlineStatus?: number | null
  runStatus?: number | null
}

export function getDevicePage(params: QueryDeviceDTO & { number: number; limit: number }): Promise<PageResult<IotDevice>> {
  return get<PageResult<IotDevice>>('/iot/device/page', params)
}

export function getDevice(id: string): Promise<IotDevice> {
  return get<IotDevice>(`/iot/device/${id}`)
}

export function createDevice(data: DeviceDTO): Promise<void> {
  return post<void>('/iot/device', data)
}

export function updateDevice(data: DeviceDTO): Promise<void> {
  return put<void>('/iot/device', data)
}

export function deleteDevices(ids: string[]): Promise<void> {
  return del<void>('/iot/device', { ids })
}

export function changeRunStatus(id: string, runStatus: number): Promise<void> {
  return put<void>(`/iot/device/${id}/run-status`, undefined, { params: { runStatus } })
}

export interface IotDeviceOta {
  id: string
  deviceId: string
  targetVer: string
  firmwareUrl: string
  cmdTopic: string | null
  status: number
  issuedAt: string | null
  finishedAt: string | null
  failReason: string | null
  operatorId: string | null
  createTime: string
  updateTime: string
}

export interface OtaCreateDTO {
  deviceId: string | null
  targetVer: string
  firmwareUrl: string
}

export type QueryOtaDTO = {
  deviceId?: string | null
  status?: number | null
}

export function getOtaPage(params: QueryOtaDTO & { number: number; limit: number }): Promise<PageResult<IotDeviceOta>> {
  return get<PageResult<IotDeviceOta>>('/iot/ota/page', params)
}

export function getOtaDetails(id: string): Promise<IotDeviceOta> {
  return get<IotDeviceOta>(`/iot/ota/${id}`)
}

export function createOta(data: OtaCreateDTO): Promise<string> {
  return post<string>('/iot/ota', data)
}

export function issueOta(id: string): Promise<void> {
  return put<void>(`/iot/ota/${id}/issue`)
}

export interface IotEnvData {
  id: string
  deviceId: string
  warehouseId: string | null
  temperature: number | null
  humidity: number | null
  smoke: number | null
  light: number | null
  abnormal: boolean
  deviceTime: string
  createTime: string
}

export type QueryEnvDataDTO = {
  deviceId?: string | null
  warehouseId?: string | null
  abnormal?: boolean | null
  beginTime?: string | null
  endTime?: string | null
}

export function getLatestEnv(warehouseId?: string | null): Promise<IotEnvData[]> {
  return get<IotEnvData[]>('/iot/env/latest', { warehouseId })
}

export function getEnvPage(params: QueryEnvDataDTO & { number: number; limit: number }): Promise<PageResult<IotEnvData>> {
  return get<PageResult<IotEnvData>>('/iot/env/page', params)
}

export interface IotEnvControlLog {
  id: string
  deviceId: string
  envDataId: string | null
  controlType: number
  triggerReason: string | null
  result: boolean
  createTime: string
}

export type QueryControlLogDTO = {
  deviceId?: string | null
  controlType?: number | null
  beginTime?: string | null
  endTime?: string | null
}

export function getControlLogPage(params: QueryControlLogDTO & { number: number; limit: number }): Promise<PageResult<IotEnvControlLog>> {
  return get<PageResult<IotEnvControlLog>>('/iot/env/control-log/page', params)
}

export interface AlarmRule {
  id: string
  ruleName: string
  sourceType: number
  metric: string
  compareOp: string
  threshold: number
  durationSec: number
  alarmLevel: number
  notifyChannels: string
  deviceId: string | null
  enabled: boolean
  createTime: string
  updateTime: string
}

export interface AlarmRuleDTO {
  id?: string
  ruleName: string
  sourceType: number | null
  metric: string
  compareOp: string
  threshold: number | null
  durationSec?: number | null
  alarmLevel: number | null
  notifyChannels: string
  deviceId?: string | null
  enabled?: boolean
}

export type QueryAlarmRuleDTO = {
  ruleName?: string | null
  sourceType?: number | null
  alarmLevel?: number | null
  enabled?: boolean | null
}

export function getAlarmRulePage(params: QueryAlarmRuleDTO & { number: number; limit: number }): Promise<PageResult<AlarmRule>> {
  return get<PageResult<AlarmRule>>('/iot/alarm/rule/page', params)
}

export function getAlarmRule(id: string): Promise<AlarmRule> {
  return get<AlarmRule>(`/iot/alarm/rule/${id}`)
}

export function createAlarmRule(data: AlarmRuleDTO): Promise<void> {
  return post<void>('/iot/alarm/rule', data)
}

export function updateAlarmRule(data: AlarmRuleDTO): Promise<void> {
  return put<void>('/iot/alarm/rule', data)
}

export function deleteAlarmRules(ids: string[]): Promise<void> {
  return del<void>('/iot/alarm/rule', { ids })
}

export function changeAlarmRuleEnabled(id: string, enabled: boolean): Promise<void> {
  return put<void>(`/iot/alarm/rule/${id}/enabled`, undefined, { params: { enabled } })
}

export interface AlarmRecordVO {
  id: string
  ruleId: string | null
  ruleName: string | null
  alarmLevel: number
  alarmLevelDesc: string | null
  sourceType: number
  deviceId: string | null
  deviceName: string | null
  warehouseId: string | null
  bizId: string | null
  alarmContent: string
  metricValue: number | null
  status: number
  statusDesc: string | null
  handledUserId: string | null
  handledAt: string | null
  handleRemark: string | null
  workOrderId: string | null
  createTime: string
  updateTime: string
}

export interface AlarmHandleDTO {
  alarmId: string
  status: number
  remark?: string
}

export type QueryAlarmRecordDTO = {
  sourceType?: number | null
  alarmLevel?: number | null
  status?: number | null
  deviceId?: string | null
  warehouseId?: string | null
  beginTime?: string | null
  endTime?: string | null
}

export function getAlarmPage(params: QueryAlarmRecordDTO & { number: number; limit: number }): Promise<PageResult<AlarmRecordVO>> {
  return get<PageResult<AlarmRecordVO>>('/iot/alarm/page', params)
}

export function getAlarmDetails(id: string): Promise<AlarmRecordVO> {
  return get<AlarmRecordVO>(`/iot/alarm/${id}`)
}

export function handleAlarm(data: AlarmHandleDTO): Promise<void> {
  return put<void>('/iot/alarm/handle', data)
}

export interface AlarmNotify {
  id: string
  alarmId: string | null
  channel: string
  receiverId: string | null
  receiverAddr: string | null
  title: string
  content: string
  sendStatus: number
  readFlag: number
  createTime: string
}

export type QueryNotifyDTO = {
  readFlag?: number | null
}

export function getMyNotifyPage(params: QueryNotifyDTO & { number: number; limit: number }): Promise<PageResult<AlarmNotify>> {
  return get<PageResult<AlarmNotify>>('/iot/alarm/notify/my/page', params)
}

export function markNotifyRead(id: string): Promise<void> {
  return put<void>(`/iot/alarm/notify/${id}/read`)
}

export function markAllNotifyRead(): Promise<void> {
  return put<void>('/iot/alarm/notify/read-all')
}
