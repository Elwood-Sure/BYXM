<template>
  <el-tag :type="tagType" effect="light" round>
    {{ status }}
  </el-tag>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    required: true
  },
  type: {
    type: String,
    default: 'default' // default | adoption | rescue | user | animal
  }
})

const tagType = computed(() => {
  // 通用状态映射
  const statusMap = {
    // 动物状态
    '待领养': 'primary',
    '已领养': 'success',
    // 领养申请状态
    '待审核': 'warning',
    '审核通过': 'success',
    '已拒绝': 'danger',
    '已签署协议': 'info',
    // 救助状态
    '待处理': 'warning',
    '处理中': 'primary',
    '已救助': 'success',
    '已结案': 'info',
    '无法处理': 'danger',
    // 用户状态
    '正常': 'success',
    '禁用': 'danger',
    // 资讯状态
    '已发布': 'success',
    '已下架': 'info',
    '草稿': 'warning',
    // 登录状态
    '成功': 'success',
    '失败': 'danger'
  }
  return statusMap[props.status] || 'info'
})
</script>

<style scoped>
</style>
