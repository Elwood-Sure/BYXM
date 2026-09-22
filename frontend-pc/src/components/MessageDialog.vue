<template>
  <el-dialog v-model="visible" title="消息详情" width="560px" @close="handleClose">
    <div v-if="message" class="message-detail">
      <div class="detail-header">
        <h3 class="detail-title">{{ message.title }}</h3>
        <div class="detail-meta">
          <el-tag size="small" :type="messageTypeTag(message.type)">
            {{ messageTypeText(message.type) }}
          </el-tag>
          <span class="detail-time">{{ formatDateTime(message.createTime) }}</span>
        </div>
      </div>
      <div class="detail-content" v-html="sanitizeHtml(message.content)"></div>
    </div>
    <div v-else class="detail-empty">
      <el-empty description="加载中..." :image-size="60" />
    </div>
    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button
        v-if="message?.relatedId && message?.relatedType"
        type="primary"
        @click="handleViewDetail"
      >
        查看详情
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getMessageDetailApi, markReadApi } from '@/api/message'
import { formatDateTime } from '@/utils/format'
import { sanitizeHtml } from '@/utils/sanitize'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  messageId: {
    type: [Number, String],
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'read'])

const router = useRouter()
const visible = ref(props.modelValue)
const message = ref(null)

watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val && props.messageId) {
    fetchDetail()
  }
})

watch(visible, (val) => {
  emit('update:modelValue', val)
})

function messageTypeText(type) {
  const map = {
    system: '系统通知',
    adoption: '领养通知',
    rescue: '救助通知'
  }
  return map[type] || '系统通知'
}

function messageTypeTag(type) {
  const map = {
    system: 'info',
    adoption: 'success',
    rescue: 'warning'
  }
  return map[type] || 'info'
}

async function fetchDetail() {
  if (!props.messageId) return
  message.value = null
  try {
    const res = await getMessageDetailApi(props.messageId)
    if (res.code === 200) {
      message.value = res.data
      // 标记已读
      if (!res.data.isRead) {
        markReadApi(props.messageId).then(() => {
          emit('read', props.messageId)
        }).catch(() => {})
      }
    }
  } catch (error) {
    console.error('获取消息详情失败:', error)
  }
}

function handleViewDetail() {
  if (!message.value) return
  const { relatedType, relatedId } = message.value
  switch (relatedType) {
    case 'animal':
      router.push(`/animals/${relatedId}`)
      break
    case 'adoption':
      router.push('/profile')
      break
    case 'rescue':
      router.push('/profile')
      break
    case 'news':
      router.push(`/news/${relatedId}`)
      break
    default:
      break
  }
  visible.value = false
}

function handleClose() {
  message.value = null
}
</script>

<style scoped>
.message-detail {
  max-height: 500px;
  overflow-y: auto;
}
.detail-header {
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}
.detail-title {
  margin: 0 0 8px 0;
  font-size: 18px;
  color: #303133;
}
.detail-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}
.detail-time {
  font-size: 13px;
  color: #909399;
}
.detail-content {
  font-size: 14px;
  line-height: 1.8;
  color: #606266;
}
.detail-content :deep(p) {
  margin: 0 0 12px 0;
}
.detail-empty {
  padding: 20px 0;
}
</style>
