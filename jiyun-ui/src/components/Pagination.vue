<script setup lang="ts">
defineProps<{
  total: number
  page: number
  limit: number
}>()

const emit = defineEmits<{
  (e: 'update:page', value: number): void
  (e: 'update:limit', value: number): void
  (e: 'change'): void
}>()
</script>

<template>
  <div class="pagination-bar">
    <el-pagination
      :current-page="page"
      :page-size="limit"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      @current-change="(v: number) => { emit('update:page', v); emit('change') }"
      @size-change="(v: number) => { emit('update:limit', v); emit('update:page', 1); emit('change') }"
    />
  </div>
</template>
