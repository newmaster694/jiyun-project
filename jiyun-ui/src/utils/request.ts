import axios, { type AxiosRequestConfig, type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import { RESULT_CODE, type Result } from '@/types/common'
import { clearToken, getToken } from '@/utils/auth'
import { deepCamelKeys, deepSnakeKeys } from '@/utils/case'

const service = axios.create({
  baseURL: '/api',
  timeout: 20000,
  // ids=1&ids=2 形式，适配 Spring 的 List 参数绑定
  paramsSerializer: { indexes: null },
})

service.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = token
  }
  // JSON 请求体驼峰转下划线（后端 Jackson SNAKE_CASE）；FormData/query 不转换
  if (config.data && Object.getPrototypeOf(config.data) === Object.prototype) {
    config.data = deepSnakeKeys(config.data)
  }
  return config
})

/** 4011 可能由同一页的多个并发请求同时触发，只清一次 token、只跳一次登录页 */
let redirecting = false

function forceRelogin(msg: string) {
  clearToken()
  if (redirecting) {
    return
  }
  redirecting = true
  ElMessage.error(msg)
  const current = `${window.location.pathname}${window.location.search}`
  const query = current && current !== '/login' ? `?redirect=${encodeURIComponent(current)}` : ''
  window.location.href = `/login${query}`
}

service.interceptors.response.use(
  (response: AxiosResponse) => {
    // 文件流（Excel 模板下载等）直接返回完整响应
    if (response.config.responseType === 'blob') {
      return response
    }
    const res = deepCamelKeys(response.data) as Result
    if (res.code === RESULT_CODE.SUCCESS_DATA || res.code === RESULT_CODE.SUCCESS_OP) {
      return res.data as never
    }
    // 按码判定而不是匹配中文文案：后端提示语一改，自动登出逻辑不会悄悄失效
    if (res.code === RESULT_CODE.RELOGIN) {
      forceRelogin(res.msg || '登录已失效，请重新登录')
      return Promise.reject(new Error(res.msg))
    }
    ElMessage.error(res.msg || '请求失败')
    return Promise.reject(new Error(res.msg || '请求失败'))
  },
  (error) => {
    ElMessage.error(error.response?.data?.msg || error.message || '网络异常')
    return Promise.reject(error)
  },
)

export function get<T>(url: string, params?: object, config?: AxiosRequestConfig): Promise<T> {
  return service.get(url, { params, ...config }) as Promise<T>
}

export function post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return service.post(url, data, config) as Promise<T>
}

export function put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return service.put(url, data, config) as Promise<T>
}

export function del<T>(url: string, params?: object): Promise<T> {
  return service.delete(url, { params }) as Promise<T>
}

/** 下载文件流并触发浏览器保存 */
export async function download(url: string, filename: string, params?: object): Promise<void> {
  const resp = (await service.get(url, {
    params,
    responseType: 'blob',
  })) as unknown as AxiosResponse<Blob>
  const blobUrl = URL.createObjectURL(resp.data)
  const a = document.createElement('a')
  a.href = blobUrl
  a.download = filename
  a.click()
  URL.revokeObjectURL(blobUrl)
}
