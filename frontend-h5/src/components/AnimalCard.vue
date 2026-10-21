<template>
  <div class="animal-card" @click="$emit('click', animal)">
    <div class="card-image">
      <van-image
        :src="firstImage"
        fit="cover"
        lazy-load
        :radius="8"
      />
      <van-tag class="status-tag" :type="statusType">{{ animal.status }}</van-tag>
    </div>
    <div class="card-content">
      <h3 class="animal-name">{{ animal.name }}</h3>
      <p class="animal-desc">{{ animal.breed || animal.species }} · {{ animal.gender }}</p>
      <div class="animal-meta">
        <span class="location">📍 {{ animal.shelterLocation || '待补充' }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { assetUrl } from '@/utils/assetUrl'

const props = defineProps({
  animal: {
    type: Object,
    required: true
  }
})

defineEmits(['click'])

const firstImage = computed(() => {
  if (!props.animal.imageUrls) return ''
  if (Array.isArray(props.animal.imageUrls)) {
    return assetUrl(props.animal.imageUrls[0] || '')
  }
  if (typeof props.animal.imageUrls === 'string') {
    return assetUrl(props.animal.imageUrls.split(',')[0] || '')
  }
  return ''
})

const statusType = computed(() => {
  switch (props.animal.status) {
    case '待领养':
      return 'success'
    case '已领养':
      return 'warning'
    default:
      return 'default'
  }
})
</script>

<style scoped>
.animal-card {
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(46, 75, 61, 0.08);
}
.card-image {
  position: relative;
  width: 100%;
  padding-top: 75%;
}
.card-image :deep(.van-image) {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}
.card-image :deep(.van-image__img) {
  border-radius: 14px 14px 0 0;
}
.status-tag {
  position: absolute;
  top: 8px;
  left: 8px;
}
.card-content {
  padding: 10px 12px;
}
.animal-name {
  font-size: 15px;
  font-weight: 600;
  color: #2b3a33;
  margin: 0 0 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.animal-desc {
  font-size: 12px;
  color: #7b857d;
  margin: 0 0 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.animal-meta {
  font-size: 11px;
  color: #aab3ad;
}
.location {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
