import { onMounted, reactive, ref, type Ref } from 'vue'
import type { PageResult } from '@/types/common'

export type PageParams<Q> = Q & { number: number; limit: number }

/**
 * 分页列表通用逻辑：query 平铺 number/limit + 业务查询字段，
 * 返回 records/total/loading 与 load/search/reset 动作。
 */
export function usePage<T, Q extends Record<string, unknown>>(
  fetcher: (params: PageParams<Q>) => Promise<PageResult<T>>,
  defaultQuery: Q,
) {
  const loading = ref(false)
  const records: Ref<T[]> = ref([])
  const total = ref(0)
  const query = reactive({ ...defaultQuery, number: 1, limit: 10 }) as PageParams<Q>

  async function load() {
    loading.value = true
    try {
      const res = await fetcher(query)
      records.value = res.records
      // 后端 Long 统一序列化为 string，total 运行时可能是字符串
      total.value = Number(res.total)
    } finally {
      loading.value = false
    }
  }

  function search() {
    query.number = 1
    return load()
  }

  function reset() {
    Object.assign(query, defaultQuery)
    query.number = 1
    return load()
  }

  onMounted(load)

  return { loading, records, total, query, load, search, reset }
}
