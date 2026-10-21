<template>
  <div class="page">
    <van-nav-bar title="救助资讯" left-arrow fixed placeholder @click-left="$router.back()" />
    <van-search
      v-model="keyword"
      placeholder="搜索资讯标题/内容"
      shape="round"
      @search="onSearch"
      @clear="onSearch"
    />
    <div class="news-content">
      <!-- 加载中（首次） -->
      <div v-if="loading && newsList.length === 0" class="loading-box">
        <van-loading color="#2f6b4f" size="24">加载中...</van-loading>
      </div>

      <!-- 空数据 -->
      <van-empty v-else-if="!loading && !error && newsList.length === 0" :description="keyword ? '未找到相关资讯' : '暂无资讯'" />

      <!-- 错误 -->
      <div v-else-if="error && newsList.length === 0" class="error-box">
        <p>资讯加载失败，请稍后重试</p>
        <van-button size="small" type="primary" @click="fetchList">重新加载</van-button>
      </div>

      <!-- 列表（带分页加载） -->
      <van-list
        v-else
        v-model:loading="listLoading"
        :finished="finished"
        finished-text="没有更多了"
        @load="loadMore"
      >
        <div class="news-list">
          <div
            v-for="item in newsList"
            :key="item.id"
            class="news-item"
            @click="goDetail(item.id)"
          >
            <van-image
              v-if="item.coverUrl"
              :src="assetUrl(item.coverUrl)"
              class="news-cover"
              fit="cover"
              lazy-load
            />
            <div class="news-info">
              <h3 class="news-title">{{ item.title }}</h3>
              <p class="news-summary">{{ item.summary || '暂无摘要' }}</p>
              <div class="news-meta">
                <span>{{ item.author || '平台' }}</span>
                <span>{{ formatDate(item.createTime) }}</span>
              </div>
            </div>
          </div>
        </div>
      </van-list>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getNewsListApi } from '@/api/news'
import { formatDate } from '@/utils/format'
import { assetUrl } from '@/utils/assetUrl'

const router = useRouter()
const keyword = ref('')
const loading = ref(false)
const listLoading = ref(false)
const error = ref(false)
const newsList = ref([])
const page = ref(1)
const size = ref(10)
const finished = ref(false)

function fetchList() {
  loading.value = true
  error.value = false
  page.value = 1
  finished.value = false
  const params = { page: page.value, size: size.value }
  if (keyword.value) {
    params.keyword = keyword.value
  }
  getNewsListApi(params)
    .then((res) => {
      if (res.code === 200) {
        newsList.value = res.data.records || []
        if (newsList.value.length >= res.data.total) {
          finished.value = true
        }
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

function loadMore() {
  if (finished.value) return
  listLoading.value = true
  const nextPage = page.value + 1
  const params = { page: nextPage, size: size.value }
  if (keyword.value) {
    params.keyword = keyword.value
  }
  getNewsListApi(params)
    .then((res) => {
      if (res.code === 200) {
        const records = res.data.records || []
        newsList.value = [...newsList.value, ...records]
        page.value = nextPage
        if (records.length < size.value || newsList.value.length >= res.data.total) {
          finished.value = true
        }
      }
    })
    .catch(() => {})
    .finally(() => {
      listLoading.value = false
    })
}

function onSearch() {
  fetchList()
}

function goDetail(id) {
  router.push(`/news/${id}`)
}

onMounted(fetchList)
</script>

<style scoped>
.news-content {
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
.news-list {
  padding: 8px 16px;
}
.news-item {
  display: flex;
  padding: 12px 0;
  border-bottom: 1px solid #ebedf0;
  gap: 12px;
}
.news-cover {
  width: 96px;
  height: 96px;
  flex-shrink: 0;
  border-radius: 8px;
  overflow: hidden;
}
.news-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.news-title {
  font-size: 16px;
  color: #323233;
  line-height: 1.4;
  margin-bottom: 6px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.news-summary {
  font-size: 13px;
  color: #969799;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin-bottom: 8px;
}
.news-meta {
  font-size: 12px;
  color: #c8c9cc;
  display: flex;
  gap: 12px;
  margin-top: auto;
}

.page { background: var(--bg); min-height: 100vh; padding-bottom: 64px; }
:deep(.van-card), :deep(.van-cell) {
  background: var(--card);
  border-radius: var(--radius);
  margin: 8px 12px;
  overflow: hidden;
}

</style>
