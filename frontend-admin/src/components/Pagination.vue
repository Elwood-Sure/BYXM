<template>
  <el-pagination
    v-model:current-page="currentPage"
    v-model:page-size="pageSize"
    :page-sizes="pageSizes"
    :total="total"
    layout="total, sizes, prev, pager, next, jumper"
    background
    @size-change="handleSizeChange"
    @current-change="handleCurrentChange"
  />
</template>

<script setup>
import { watch } from 'vue'

const props = defineProps({
  currentPage: {
    type: Number,
    default: 1
  },
  pageSize: {
    type: Number,
    default: 10
  },
  total: {
    type: Number,
    default: 0
  },
  pageSizes: {
    type: Array,
    default: () => [10, 20, 50, 100]
  }
})

const emit = defineEmits(['update:currentPage', 'update:pageSize', 'change'])

function handleSizeChange(size) {
  emit('update:pageSize', size)
  emit('change', { page: 1, size })
}

function handleCurrentChange(page) {
  emit('update:currentPage', page)
  emit('change', { page, size: props.pageSize })
}

watch(() => props.total, () => {
  // 当 total 变化时，如果当前页超出范围，重置到第一页
  const maxPage = Math.ceil(props.total / props.pageSize) || 1
  if (props.currentPage > maxPage) {
    emit('update:currentPage', 1)
  }
})
</script>

<style scoped>
</style>
