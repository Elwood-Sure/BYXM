<template>
  <div class="page">
    <van-nav-bar title="消息通知" left-text="返回" left-arrow @click-left="$router.back()" placeholder>
      <template #right>
        <span class="mark-all" @click="handleMarkAllRead">全部已读</span>
      </template>
    </van-nav-bar>

    <!-- Tab 分类 -->
    <van-tabs v-model:active="activeTab" sticky offset-top="46px" @change="onTabChange">
      <van-tab v-for="tab in tabs" :key="tab.value" :title="tab.label" :name="tab.value" />
    </van-tabs>

    <!-- 下拉刷新 + 列表 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <!-- 加载中 -->
      <div v-if="loading && records.length === 0" class="status-container">
        <van-loading type="spinner" size="32" />
        <p>加载中...</p>
      </div>

      <!-- 错误 -->
      <div v-else-if="error" class="status-container">
        <van-empty description="加载失败，请稍后重试">
          <van-button type="primary" size="small" @click="fetchList">重试</van-button>
        </van-empty>
      </div>

      <!-- 空状态 -->
      <PageEmpty
        v-else-if="records.length === 0 && !loading"
        description="暂无消息"
      />

      <!-- 消息列表 -->
      <van-list
        v-else
        v-model:loading="finishLoading"
        :finished="finished"
        finished-text="没有更多了"
        @load="loadMore"
      >
        <van-cell-group inset class="message-group">
          <van-swipe-cell
            v-for="item in records"
            :key="item.id"
            :before-close="beforeClose"
          >
            <div
              class="message-item"
              :class="{ unread: !item.isRead }"
              @click="goDetail(item)"
            >
              <div class="message-avatar">
                <van-icon :name="getIconName(item.type)" :size="24" />
                <div v-if="!item.isRead" class="red-dot"></div>
              </div>
              <div class="message-content">
                <div class="message-title">
                  <span class="title-text">{{ item.title }}</span>
                  <span class="message-time">{{ formatDateTime(item.createTime) }}</span>
                </div>
                <div class="message-summary">{{ item.summary || item.content?.replace?.(/<[^>]*>/g, '') || '' }}</div>
              </div>
            </div>
            <template #right>
              <van-button square type="danger" text="删除" @click="handleDelete(item)" />
            </template>
          </van-swipe-cell>
        </van-cell-group>
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showDialog } from 'vant'
import { getMessageListApi, markAllReadApi, deleteMessageApi } from '@/api/message'
import { formatDateTime } from '@/utils/format'
import PageEmpty from '@/components/PageEmpty.vue'
import { useMessageStore } from '@/stores/message'

const router = useRouter()
const messageStore = useMessageStore()

const tabs = [
  { label: '全部', value: 'all' },
  { label: '全部', value: '' },
  { label: '系统通知', value: 'SYSTEM' },
  { label: '领养/回访', value: 'ADOPTION' },
  { label: '志愿工作', value: 'VOLUNTEER' },
  { label: '救助通知', value: 'RESCUE' }
]

const activeTab = ref('all')
const records = ref([])
const loading = ref(false)
const error = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const finishLoading = ref(false)
const finished = ref(false)
const refreshing = ref(false)

function getIconName(type) {
  const map = {
    SYSTEM: 'bell-o',
    ADOPTION: 'friends-o',
    RESCUE: 'cross-o'
  }
  return map[type] || 'bell-o'
}

function getRequestParams() {
  const params = {
    page: page.value,
    size: size.value
  }
  if (activeTab.value !== 'all') {
    params.type = activeTab.value
  }
  return params
}

async function fetchList() {
  loading.value = true
  error.value = false
  try {
    const res = await getMessageListApi({ ...getRequestParams(), page: 1 })
    if (res.code === 200) {
      records.value = res.data?.records || []
      page.value = 1
      total.value = res.data?.total || 0
      finished.value = records.value.length >= total.value
    } else {
      error.value = true
    }
  } catch {
    error.value = true
  } finally {
    loading.value = false
    finishLoading.value = false
    refreshing.value = false
  }
}

async function loadMore() {
  try {
    const next = page.value + 1
    const res = await getMessageListApi({ ...getRequestParams(), page: next })
    if (res.code === 200) {
      records.value = [...records.value, ...(res.data?.records || [])]
      page.value = next
      finished.value = records.value.length >= (res.data?.total || 0)
    }
  } catch {
    showToast('加载失败')
  } finally {
    finishLoading.value = false
  }
}

function onRefresh() {
  fetchList()
  messageStore.fetchUnreadCount()
}

function onTabChange() {
  records.value = []
  finished.value = false
  fetchList()
}

function goDetail(item) {
  router.push(`/messages/${item.id}`)
}

function beforeClose({ position }) {
  return position !== 'right'
}

async function handleDelete(item) {
  try {
    await showDialog({
      title: '提示',
      message: '确定要删除这条消息吗？'
    })
    const res = await deleteMessageApi(item.id)
    if (res.code === 200) {
      showToast('删除成功')
      records.value = records.value.filter((m) => m.id !== item.id)
      if (!item.isRead) {
        messageStore.decrementUnread()
      }
    }
  } catch {
    // 用户取消或删除失败，静默处理
  }
}

async function handleMarkAllRead() {
  if (messageStore.unreadCount === 0 && records.value.every((r) => r.isRead)) {
    showToast('暂无未读消息')
    return
  }
  try {
    const res = await markAllReadApi()
    if (res.code === 200) {
      showToast('已全部标记为已读')
      records.value.forEach((item) => {
        item.isRead = true
      })
      messageStore.unreadCount = 0
    }
  } catch {
    // 静默处理
  }
}

onMounted(() => {
  fetchList()
  messageStore.fetchUnreadCount()
})
</script>

<style scoped>
.mark-all {
  font-size: 14px;
  color: #2f6b4f;
  cursor: pointer;
}
.status-container {
  padding: 60px 0;
  text-align: center;
}
.status-container p {
  color: #969799;
  margin-top: 8px;
}
.message-group {
  margin-top: 12px;
  margin-bottom: 12px;
}
.message-item {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  width: 100%;
}
.message-item.unread {
  background-color: #f7f8fa;
}
.message-avatar {
  position: relative;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #e8f3ff;
  color: #2f6b4f;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-right: 12px;
}
.message-avatar .red-dot {
  position: absolute;
  top: 2px;
  right: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #ee0a24;
}
.message-content {
  flex: 1;
  min-width: 0;
}
.message-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}
.title-text {
  font-size: 15px;
  font-weight: 500;
  color: #323233;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}
.message-time {
  font-size: 12px;
  color: #969799;
  flex-shrink: 0;
  margin-left: 8px;
}
.message-summary {
  font-size: 13px;
  color: #646566;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
