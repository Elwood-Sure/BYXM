<template>
  <div class="page-loading">
    <van-loading :size="size" :color="color" vertical>
      {{ text }}
    </van-loading>
  </div>
</template>

<script setup>
defineProps({
  text: {
    type: String,
    default: '加载中...'
  },
  size: {
    type: String,
    default: '32px'
  },
  color: {
    type: String,
    default: '#1989fa'
  }
})
</script>

<style scoped>
.page-loading {
  padding: 60px 0;
  display: flex;
  justify-content: center;
}
</style>
