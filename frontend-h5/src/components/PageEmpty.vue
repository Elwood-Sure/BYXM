<template>
  <div class="page-empty">
    <van-empty :description="description" :image="image">
      <slot v-if="$slots.default" />
      <van-button v-else-if="showAction" type="primary" size="small" @click="$emit('action')">
        {{ actionText }}
      </van-button>
    </van-empty>
  </div>
</template>

<script setup>
defineProps({
  description: {
    type: String,
    default: '暂无数据'
  },
  image: {
    type: String,
    default: 'default'
  },
  showAction: {
    type: Boolean,
    default: false
  },
  actionText: {
    type: String,
    default: '去看看'
  }
})

defineEmits(['action'])
</script>

<style scoped>
.page-empty {
  padding: 60px 0;
}
</style>
