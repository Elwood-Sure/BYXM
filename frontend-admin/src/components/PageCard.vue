<template>
  <el-card class="page-card" shadow="never">
    <div v-if="$slots.header || title" class="card-header">
      <slot name="header">
        <h3 class="card-title">{{ title }}</h3>
      </slot>
      <div v-if="$slots.extra" class="card-extra">
        <slot name="extra" />
      </div>
    </div>
    <div class="card-body">
      <slot />
    </div>
  </el-card>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    default: ''
  }
})
</script>

<style scoped>
.page-card {
  border-radius: 14px;
}
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 16px;
  margin-bottom: 16px;
  border-bottom: 1px solid #e5e9e3;
}
.card-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #2b3a33;
}
.card-extra {
  display: flex;
  align-items: center;
  gap: 8px;
}
.card-body {
  padding: 0;
}
</style>
