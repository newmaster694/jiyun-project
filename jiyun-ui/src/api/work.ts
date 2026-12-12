import { del, get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'

export const WORK_ORDER_STATUS = {
  PENDING_ASSIGN: 0,
  PENDING_PROCESS: 1,
  PROCESSING: 2,
  PENDING_REVIEW: 3,
  FINISHED: 4,
  CLOSED: 5,
  REJECTED: 6,
} as const

export type WorkOrderStatusValue = (typeof WORK_ORDER_STATUS)[keyof typeof WORK_ORDER_STATUS]

export const workOrderStatusMap: Record<number, { label: string; type: 'info' | 'primary' | 'warning' | 'success' | 'danger' }> = {
  0: { label: '待分配', type: 'info' },
  1: { label: '待处理', type: 'primary' },
  2: { label: '处理中', type: 'warning' },
  3: { label: '待复核', type: 'warning' },
  4: { label: '已完成', type: 'success' },
  5: { label: '已关闭', type: 'info' },
  6: { label: '已驳回', type: 'danger' },
}

export const woTypeMap: Record<number, { label: string; type: 'info' | 'primary' | 'warning' | 'success' | 'danger' }> = {
  1: { label: '质检', type: 'primary' },
  2: { label: '设备维修', type: 'warning' },
  3: { label: '库存盘点', type: 'success' },
  4: { label: '客诉', type: 'danger' },
}

export const priorityMap: Record<number, { label: string; type: 'info' | 'primary' | 'warning' | 'danger' }> = {
  1: { label: '高', type: 'danger' },
  2: { label: '中', type: 'warning' },
  3: { label: '低', type: 'info' },
}

export const workOrderActionMap: Record<string, string> = {
  CREATE: '创建工单',
  ASSIGN: '分配工单',
  PROCESS: '开始处理',
  SUBMIT: '提交复核',
  REVIEW_PASS: '复核通过',
  REVIEW_REJECT: '复核驳回',
  CLOSE: '关闭工单',
}

export interface WorkOrderItem {
  id: string
  orderNo?: string
  woType?: number
  title?: string
  priority?: number
  status?: number
  statusDesc?: string
  assigneeId?: string
  assigneeName?: string
  creatorName?: string
  assignedAt?: string
  deadline?: string
  finishedAt?: string
  createAt?: string
}

export interface WorkOrderFlowItem {
  id: string
  woId?: string
  action?: string
  fromStatus?: number
  toStatus?: number
  operatorId?: string
  operatorName?: string
  remark?: string
  createAt?: string
}

export interface WorkOrderDetails extends WorkOrderItem {
  content?: string
  ruleId?: string
  ruleName?: string
  alarmId?: string
  bizType?: string
  bizId?: string
  reviewerId?: string
  reviewTime?: string
  reviewRemark?: string
  updateAt?: string
  flows?: WorkOrderFlowItem[]
}

export interface WorkOrderStats {
  total?: number
  statusCount?: Record<string, number>
  typeCount?: Record<string, number>
  avgHandleHours?: number
}

export type QueryWorkOrderParams = {
  orderNo?: string
  woType?: number
  status?: number
  priority?: number
  assigneeId?: string
  bizType?: string
  bizId?: string
  beginTime?: string
  endTime?: string
}

export interface CreateWorkOrderForm {
  woType?: number
  title: string
  content?: string
  ruleId?: string
  alarmId?: string
  bizType?: string
  bizId?: string
  priority?: number
  assigneeId?: string
  deadline?: string
}

export interface AssignWorkOrderForm {
  woId: string
  assigneeId: string
  deadline?: string
  remark?: string
}

export interface HandleWorkOrderForm {
  woId: string
  remark?: string
}

export interface ReviewWorkOrderForm {
  woId: string
  pass: boolean
  reviewRemark?: string
}

export interface WorkRuleItem {
  id: string
  ruleName?: string
  conditionExpr?: string
  woType?: number
  priority?: number
  autoAssignRole?: string
  printLabel?: boolean
  enabled?: boolean
  createAt?: string
  updateAt?: string
}

export interface WorkRuleForm {
  id?: string
  ruleName: string
  conditionExpr: string
  woType?: number
  priority?: number
  autoAssignRole?: string
  printLabel?: boolean
  enabled?: boolean
}

export type QueryWorkRuleParams = {
  ruleName?: string
  woType?: number
  enabled?: boolean
}

export function getWorkOrderPage(params: { number: number; limit: number } & QueryWorkOrderParams) {
  return get<PageResult<WorkOrderItem>>('/work/order/page', params)
}

export function getWorkOrderStats() {
  return get<WorkOrderStats>('/work/order/stats')
}

export function getWorkOrderDetails(id: string) {
  return get<WorkOrderDetails>(`/work/order/${id}`)
}

export function createWorkOrder(data: CreateWorkOrderForm) {
  return post<string>('/work/order', data)
}

export function assignWorkOrder(data: AssignWorkOrderForm) {
  return put<void>('/work/order/assign', data)
}

export function processWorkOrder(data: HandleWorkOrderForm) {
  return put<void>('/work/order/process', data)
}

export function submitWorkOrder(data: HandleWorkOrderForm) {
  return put<void>('/work/order/submit', data)
}

export function reviewWorkOrder(data: ReviewWorkOrderForm) {
  return put<void>('/work/order/review', data)
}

export function closeWorkOrder(data: HandleWorkOrderForm) {
  return put<void>('/work/order/close', data)
}

export function getWorkRulePage(params: { number: number; limit: number } & QueryWorkRuleParams) {
  return get<PageResult<WorkRuleItem>>('/work/rule/page', params)
}

export function getWorkRuleDetails(id: string) {
  return get<WorkRuleItem>(`/work/rule/${id}`)
}

export function createWorkRule(data: WorkRuleForm) {
  return post<void>('/work/rule', data)
}

export function updateWorkRule(data: WorkRuleForm) {
  return put<void>('/work/rule', data)
}

export function removeWorkRules(ids: string[]) {
  return del<void>('/work/rule', { ids })
}

export function changeWorkRuleEnabled(id: string, enabled: boolean) {
  return put<void>(`/work/rule/${id}/enabled`, undefined, { params: { enabled } })
}
