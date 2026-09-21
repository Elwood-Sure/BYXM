<template>
  <div class="page-error">
    <van-empty description="加载失败">
      <van-button type="primary" size="small" @click="$emit('retry')">重新加载</van-button>
    </van-empty>
    <p v-if="message" class="error-msg">{{ message }}</p>
  </div>
</template>

<script setup>
defineProps({
  message: {
    type: String,
    default: ''
  }
})

defineEmits(['retry'])
</script>

<style scoped>
.page-error {
  padding: 60px 0;
  text-align: center;
}
.error-msg {
  margin-top: 12px;
  color: #969799;
  font-size: 13px;
}
</style>
