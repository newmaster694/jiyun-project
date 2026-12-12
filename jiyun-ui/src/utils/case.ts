/**
 * 后端 Nacos 共享 Jackson 配置启用了 SNAKE_CASE 命名策略，
 * JSON 请求/响应体字段均为下划线风格；前端内部统一驼峰，在 axios 边界双向转换。
 * 仅转换普通对象键名：query 参数与 FormData 由 Spring 数据绑定处理（驼峰），不经过 Jackson。
 */

const SNAKE_RE = /_+([a-z0-9])/g
const CAMEL_RE = /[A-Z]/g

function isPlainObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && Object.getPrototypeOf(value) === Object.prototype
}

export function deepCamelKeys(value: unknown): unknown {
  if (Array.isArray(value)) {
    return value.map(deepCamelKeys)
  }
  if (isPlainObject(value)) {
    const out: Record<string, unknown> = {}
    for (const [k, v] of Object.entries(value)) {
      out[k.replace(SNAKE_RE, (_, c: string) => c.toUpperCase())] = deepCamelKeys(v)
    }
    return out
  }
  return value
}

export function deepSnakeKeys(value: unknown): unknown {
  if (Array.isArray(value)) {
    return value.map(deepSnakeKeys)
  }
  if (isPlainObject(value)) {
    const out: Record<string, unknown> = {}
    for (const [k, v] of Object.entries(value)) {
      out[k.replace(CAMEL_RE, (c) => `_${c.toLowerCase()}`)] = deepSnakeKeys(v)
    }
    return out
  }
  return value
}
