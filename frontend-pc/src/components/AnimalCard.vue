<template>
  <el-card
    class="animal-card-pc"
    :body-style="{ padding: '0' }"
    shadow="hover"
    @click="$emit('click', animal)"
  >
    <div class="card-image">
      <el-image :src="firstImage" fit="cover" class="animal-img" lazy>
        <template #error>
          <div class="image-placeholder">
            <el-icon :size="40"><Picture /></el-icon>
          </div>
        </template>
      </el-image>
      <el-tag class="status-tag" :type="statusType" effect="dark">{{ animal.status }}</el-tag>
    </div>
    <div class="card-body">
      <h3 class="animal-name">{{ animal.name }}</h3>
      <p class="animal-desc">{{ animal.breed || animal.species }} · {{ animal.gender }} · {{ ageText }}</p>
      <div class="animal-meta">
        <span class="location">
          <el-icon><Location /></el-icon>
          {{ animal.shelterLocation || '待补充' }}
        </span>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { computed } from 'vue'
import { Picture, Location } from '@element-plus/icons-vue'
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
      return 'primary'
    case '已领养':
      return 'success'
    default:
      return 'info'
  }
})

const ageText = computed(() => {
  if (!props.animal.age && props.animal.age !== 0) return '年龄未知'
  const age = props.animal.age
  if (age < 12) return `${age}个月`
  const years = Math.floor(age / 12)
  const months = age % 12
  return months > 0 ? `${years}岁${months}个月` : `${years}岁`
})
</script>

<style scoped>
.animal-card-pc {
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}
.animal-card-pc:hover {
  transform: translateY(-4px);
}
.card-image {
  position: relative;
  width: 100%;
  padding-top: 70%;
  overflow: hidden;
  border-radius: 8px 8px 0 0;
}
.animal-img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}
.image-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #c0c4cc;
}
.status-tag {
  position: absolute;
  top: 12px;
  left: 12px;
}
.card-body {
  padding: 14px 16px;
}
.animal-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.animal-desc {
  font-size: 13px;
  color: #909399;
  margin: 0 0 10px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.animal-meta {
  font-size: 12px;
  color: #c0c4cc;
  display: flex;
  align-items: center;
  gap: 4px;
}
.location {
  display: flex;
  align-items: center;
  gap: 4px;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
