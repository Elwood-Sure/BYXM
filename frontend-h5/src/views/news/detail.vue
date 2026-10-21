<template>
  <div class="page">
    <van-nav-bar title="资讯详情" left-arrow fixed placeholder @click-left="$router.back()">
      <template #right>
        <van-icon name="share-o" size="20" color="#646566" @click="showShare = true" />
      </template>
    </van-nav-bar>
    <div class="detail-content">
      <!-- 加载中 -->
      <div v-if="loading" class="loading-box">
        <van-loading color="#2f6b4f" size="24">加载中...</van-loading>
      </div>

      <!-- 错误 -->
      <div v-else-if="error" class="error-box">
        <p>资讯加载失败，请稍后重试</p>
        <van-button size="small" type="primary" @click="fetchDetail">重新加载</van-button>
      </div>

      <!-- 内容 -->
      <template v-else-if="news">
        <h1 class="news-title">{{ news.title }}</h1>
        <div class="news-meta">
          <span>{{ news.author || '平台' }}</span>
          <span>{{ formatDateTime(news.createTime) }}</span>
        </div>
        <van-image
          v-if="news.coverUrl"
          :src="assetUrl(news.coverUrl)"
          class="news-cover"
          fit="cover"
          width="100%"
          height="180px"
          lazy-load
        />
        <div class="news-body" v-html="sanitizeHtml(news.content)"></div>
      </template>

      <!-- 空数据 -->
      <van-empty v-else-if="!loading" description="资讯不存在或已下架" />
    </div>

    <!-- 分享面板 -->
    <van-action-sheet
      v-model:show="showShare"
      :actions="shareActions"
      cancel-text="取消"
      @select="onShareSelect"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getNewsDetailApi } from '@/api/news'
import { formatDateTime } from '@/utils/format'
import { showToast } from 'vant'
import { assetUrl } from '@/utils/assetUrl'
import { sanitizeHtml } from '@/utils/sanitize'

const route = useRoute()
const loading = ref(false)
const error = ref(false)
const news = ref(null)
const showShare = ref(false)

// 分享选项
const shareActions = [
  { name: '微信好友', icon: 'wechat' },
  { name: '朋友圈', icon: 'friends-o' },
  { name: '复制链接', icon: 'link-o' },
  { name: '保存图片', icon: 'photo-o' }
]

function getShareUrl() {
  return window.location.href
}

async function copyToClipboard(text) {
  try {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      await navigator.clipboard.writeText(text)
      return true
    }
    // 降级方案
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    const success = document.execCommand('copy')
    document.body.removeChild(textarea)
    return success
  } catch {
    return false
  }
}

async function onShareSelect(action) {
  const url = getShareUrl()
  switch (action.name) {
    case '复制链接':
      {
        const success = await copyToClipboard(url)
        if (success) {
          showToast('链接已复制到剪贴板')
        } else {
          showToast('复制失败，请手动复制')
        }
      }
      break
    case '微信好友':
    case '朋友圈':
    case '保存图片':
      // 当前环境不支持原生分享，统一复制链接
      {
        const success = await copyToClipboard(url)
        if (success) {
          showToast('链接已复制到剪贴板')
        } else {
          showToast('分享功能暂不支持')
        }
      }
      break
    default:
      break
  }
}

function fetchDetail() {
  loading.value = true
  error.value = false
  getNewsDetailApi(route.params.id)
    .then((res) => {
      if (res.code === 200) {
        news.value = res.data
      } else {
        error.value = true
      }
    })
    .catch(() => {
      error.value = true
    })
    .finally(() => {
      loading.value = false
    })
}

onMounted(fetchDetail)
</script>

<style scoped>
.detail-content {
  padding: 16px;
  padding-bottom: 40px;
}
.loading-box,
.error-box {
  padding: 60px 0;
  text-align: center;
}
.error-box p {
  margin-bottom: 12px;
  color: #969799;
}
.news-title {
  font-size: 22px;
  line-height: 1.4;
  color: #323233;
  margin-bottom: 12px;
}
.news-meta {
  font-size: 13px;
  color: #969799;
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
}
.news-cover {
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 16px;
}
.news-body {
  font-size: 15px;
  line-height: 1.8;
  color: #323233;
  word-break: break-word;
}
.news-body :deep(p) {
  margin: 0 0 14px 0;
}
.news-body :deep(h1),
.news-body :deep(h2),
.news-body :deep(h3),
.news-body :deep(h4),
.news-body :deep(h5),
.news-body :deep(h6) {
  margin: 20px 0 10px 0;
  font-weight: bold;
  line-height: 1.4;
}
.news-body :deep(h1) { font-size: 20px; }
.news-body :deep(h2) { font-size: 19px; }
.news-body :deep(h3) { font-size: 18px; }
.news-body :deep(h4) { font-size: 17px; }
.news-body :deep(h5) { font-size: 16px; }
.news-body :deep(h6) { font-size: 15px; }
.news-body :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
  margin: 6px 0;
  display: block;
}
.news-body :deep(ul),
.news-body :deep(ol) {
  margin: 0 0 14px 0;
  padding-left: 20px;
}
.news-body :deep(li) {
  margin-bottom: 4px;
  line-height: 1.8;
}
.news-body :deep(blockquote) {
  margin: 14px 0;
  padding: 10px 12px;
  border-left: 3px solid #2f6b4f;
  background: #f7f8fa;
  color: #646566;
  font-size: 14px;
  border-radius: 0 4px 4px 0;
}
.news-body :deep(code) {
  background: #f7f8fa;
  padding: 1px 4px;
  border-radius: 3px;
  font-size: 13px;
  font-family: Consolas, Monaco, 'Courier New', monospace;
  color: #ff976a;
}
.news-body :deep(pre) {
  background: #f7f8fa;
  padding: 10px 12px;
  border-radius: 4px;
  overflow-x: auto;
  margin: 14px 0;
  font-size: 13px;
}
.news-body :deep(pre code) {
  background: transparent;
  padding: 0;
  color: #323233;
}
.news-body :deep(a) {
  color: #2f6b4f;
  text-decoration: none;
}
.news-body :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 14px 0;
  font-size: 14px;
}
.news-body :deep(table th),
.news-body :deep(table td) {
  border: 1px solid #ebedf0;
  padding: 6px 8px;
  text-align: left;
}
.news-body :deep(table th) {
  background: #f7f8fa;
  font-weight: bold;
}
.news-body :deep(hr) {
  border: none;
  border-top: 1px solid #ebedf0;
  margin: 16px 0;
}
</style>
