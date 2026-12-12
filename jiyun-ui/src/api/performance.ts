import { del, get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'

export const PERFORMANCE_METRIC_OPTIONS = [
  { value: 'pick_count', label: '拣货量' },
  { value: 'sort_count', label: '分拣量' },
  { value: 'sort_accuracy', label: '分拣准确率' },
  { value: 'inbound_count', label: '入库操作量' },
  { value: 'avg_response_sec', label: '平均响应时长' },
]

export function metricLabel(metric: string): string {
  return PERFORMANCE_METRIC_OPTIONS.find((item) => item.value === metric)?.label ?? metric
}

export interface WmsPerformance {
  id: string
  userId: string
  statDate: string
  statHour: number | null
  pickCount: number
  sortCount: number
  sortCorrect: number
  sortAccuracy: number | null
  inboundCount: number
  avgResponseSec: number | null
  score: number | null
  createTime: string
  updateTime: string
}

export type QueryPerformanceDTO = {
  userId?: string | null
  beginDate?: string | null
  endDate?: string | null
}

export function getPerformancePage(params: QueryPerformanceDTO & { number: number; limit: number }): Promise<PageResult<WmsPerformance>> {
  return get<PageResult<WmsPerformance>>('/wms/performance/page', params)
}

export interface PerformanceRankVO {
  userId: string
  pickCount: number
  sortCount: number
  sortCorrect: number
  inboundCount: number
  sortAccuracy: number | null
  score: number | null
}

export function getRanking(date?: string | null, limit?: number | null): Promise<PerformanceRankVO[]> {
  return get<PerformanceRankVO[]>('/wms/performance/ranking', { date, limit })
}

export interface PerformanceTrendVO {
  statDate: string
  pickCount: number
  sortCount: number
  sortCorrect: number
  inboundCount: number
  sortAccuracy: number | null
  score: number | null
}

export function getTrend(userId: string, beginDate?: string | null, endDate?: string | null): Promise<PerformanceTrendVO[]> {
  return get<PerformanceTrendVO[]>('/wms/performance/trend', { userId, beginDate, endDate })
}

export interface PerformanceAlertVO {
  userId: string
  metric: string
  value: number
  warnValue: number
}

export function getAlerts(date?: string | null): Promise<PerformanceAlertVO[]> {
  return get<PerformanceAlertVO[]>('/wms/performance/alerts', { date })
}

export interface WmsPerformanceRule {
  id: string
  metric: string
  minValue: number | null
  warnValue: number | null
  weight: number
  enabled: boolean
  createTime: string
  updateTime: string
}

export interface PerformanceRuleDTO {
  id?: string
  metric: string
  minValue?: number | null
  warnValue?: number | null
  weight: number | null
  enabled?: boolean
}

export function listPerformanceRules(): Promise<WmsPerformanceRule[]> {
  return get<WmsPerformanceRule[]>('/wms/performance/rule/list')
}

export function getPerformanceRule(id: string): Promise<WmsPerformanceRule> {
  return get<WmsPerformanceRule>(`/wms/performance/rule/${id}`)
}

export function createPerformanceRule(data: PerformanceRuleDTO): Promise<void> {
  return post<void>('/wms/performance/rule', data)
}

export function updatePerformanceRule(data: PerformanceRuleDTO): Promise<void> {
  return put<void>('/wms/performance/rule', data)
}

export function deletePerformanceRules(ids: string[]): Promise<void> {
  return del<void>('/wms/performance/rule', { ids })
}

export function changePerformanceRuleEnabled(id: string, enabled: boolean): Promise<void> {
  return put<void>(`/wms/performance/rule/${id}/enabled`, undefined, { params: { enabled } })
}
