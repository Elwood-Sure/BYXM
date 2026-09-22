<template>
  <div class="page">
    <van-nav-bar title="消息详情" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div v-if="loading" class="status-container">
      <van-loading type="spinner" size="32" />
      <p>加载中...</p>
    </div>

    <div v-else-if="error" class="status-container">
      <van-empty description="加载失败，请稍后重试">
        <van-button type="primary" size="small" @click="fetchDetail">重试</van-button>
      </van-empty>
    </div>

    <div v-else-if="message" class="detail-content">
      <h1 class="message-title">{{ message.title }}</h1>
      <div class="message-meta">
        <span>{{ getTypeName(message.type) }}</span>
        <span>{{ formatDateTime(message.createTime) }}</span>
      </div>

      <div class="message-body" v-html="sanitizeHtml(message.content)"></div>

      <!-- 关联业务按钮 -->
      <div v-if="hasRelated" class="related-footer">
        <van-button type="primary" block round @click="goRelated">
          查看详情
        </van-button>
      </div>
    </div>

    <van-empty v-else description="消息不存在" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMessageDetailApi, markReadApi } from '@/api/message'
import { formatDateTime } from '@/utils/format'
import { useMessageStore } from '@/stores/message'
import { sanitizeHtml } from '@/utils/sanitize'

const route = useRoute()
const router = useRouter()
const messageStore = useMessageStore()

const messageId = route.params.id
const message = ref(null)
const loading = ref(false)
const error = ref(false)

const hasRelated = computed(() => {
  const m = message.value
  if (!m) return false
  // FE-5：跳转判定以后端 relatedType 契约（大写下划线常量）为准，兼容历史数据回退 type
  const rt = m.relatedType
  if (rt) {
    return rt === 'ADOPTION_APPLY' || rt === 'RESCUE_REPORT' || rt === 'NEWS' || rt === 'ANIMAL'
  }
  return m.relatedId && (m.type === 'ADOPTION' || m.type === 'RESCUE')
})

function getTypeName(type) {
  const map = {
    SYSTEM: '系统通知',
    ADOPTION: '领养通知',
    RESCUE: '救助通知'
  }
  return map[type] || '通知'
}

async function fetchDetail() {
  loading.value = true
  error.value = false
  try {
    const res = await getMessageDetailApi(messageId)
    if (res.code === 200) {
      message.value = res.data
      // 未读则标记为已读
      if (!res.data.isRead) {
        markAsRead()
      }
    } else {
      error.value = true
    }
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

async function markAsRead() {
  try {
    await markReadApi(messageId)
    if (message.value) {
      message.value.isRead = true
    }
    messageStore.decrementUnread()
  } catch {
    // 静默处理
  }
}

function goRelated() {
  const m = message.value
  if (!m) return
  if (m.type === 'ADOPTION') {
    router.push(`/adoption/${m.relatedId}`)
  } else if (m.type === 'RESCUE') {
    router.push(`/rescue/${m.relatedId}`)
  } else if (m.type === 'ANIMAL') {
    router.push(`/animals/${m.relatedId}`)
  }
}

onMounted(fetchDetail)
</script>

<style scoped>
.status-container {
  padding: 60px 0;
  text-align: center;
}
.status-container p {
  color: #969799;
  margin-top: 8px;
}
.detail-content {
  padding: 16px;
  padding-bottom: 100px;
}
.message-title {
  font-size: 20px;
  line-height: 1.4;
  color: #323233;
  margin-bottom: 12px;
}
.message-meta {
  font-size: 13px;
  color: #969799;
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebedf0;
}
.message-body {
  font-size: 15px;
  line-height: 1.8;
  color: #323233;
  word-break: break-word;
}
.message-body :deep(p) {
  margin: 0 0 14px 0;
}
.message-body :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 6px 0;
  display: block;
}
.message-body :deep(a) {
  color: #1989fa;
  text-decoration: none;
}
.related-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 12px 16px;
  background: #fff;
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.06);
}
</style>
