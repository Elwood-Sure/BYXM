<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">
          <span class="logo-icon">🐾</span>
          流浪动物救助领养平台
        </h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/')">首页</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="main-content">
      <div class="message-page">
        <!-- 左侧分类 -->
        <el-aside class="message-sidebar" width="200px">
          <el-menu
            :default-active="activeType"
            class="sidebar-menu"
            @select="handleTypeChange"
          >
            <el-menu-item index="all">
              <el-icon><Bell /></el-icon>
              <span>全部消息</span>
              <el-badge v-if="unreadCount.total > 0" :value="unreadCount.total" class="menu-badge" />
            </el-menu-item>
            <el-menu-item index="system">
              <el-icon><InfoFilled /></el-icon>
              <span>系统通知</span>
              <el-badge v-if="unreadCount.system > 0" :value="unreadCount.system" class="menu-badge" />
            </el-menu-item>
            <el-menu-item index="adoption">
              <el-icon><Promotion /></el-icon>
              <span>领养通知</span>
              <el-badge v-if="unreadCount.adoption > 0" :value="unreadCount.adoption" class="menu-badge" />
            </el-menu-item>
            <el-menu-item index="rescue">
              <el-icon><WarningFilled /></el-icon>
              <span>救助通知</span>
              <el-badge v-if="unreadCount.rescue > 0" :value="unreadCount.rescue" class="menu-badge" />
            </el-menu-item>
          </el-menu>
        </el-aside>

        <!-- 右侧列表 -->
        <div class="message-content">
          <el-card shadow="never" class="content-card">
            <template #header>
              <div class="content-header">
                <h3>{{ typeTextMap[activeType] }}</h3>
                <div class="header-actions">
                  <el-input
                    v-model="searchKeyword"
                    placeholder="搜索消息标题"
                    clearable
                    style="width: 240px"
                    @keyup.enter="handleSearch"
                    @clear="handleSearch"
                  >
                    <template #prefix>
                      <el-icon><Search /></el-icon>
                    </template>
                  </el-input>
                  <el-button type="primary" :icon="Check" @click="handleMarkAllRead">
                    全部已读
                  </el-button>
                </div>
              </div>
            </template>

            <el-table
              v-loading="loading"
              :data="messageList"
              stripe
              style="width: 100%"
            >
              <el-table-column label="消息标题" min-width="260">
                <template #default="{ row }">
                  <span
                    class="title-link"
                    :class="{ 'is-unread': !row.isRead }"
                    @click="handleViewDetail(row)"
                  >
                    {{ row.title }}
                  </span>
                </template>
              </el-table-column>
              <el-table-column label="类型" width="120">
                <template #default="{ row }">
                  <el-tag size="small" :type="messageTypeTag(row.type)">
                    {{ messageTypeText(row.type) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag v-if="row.isRead" size="small" type="info">已读</el-tag>
                  <el-tag v-else size="small" type="danger">未读</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="时间" width="170" :formatter="formatTime" />
              <el-table-column label="操作" width="160" fixed="right">
                <template #default="{ row }">
                  <el-button
                    v-if="!row.isRead"
                    type="primary"
                    link
                    size="small"
                    @click="handleMarkRead(row)"
                  >
                    标记已读
                  </el-button>
                  <el-button type="danger" link size="small" @click="handleDelete(row)">
                    删除
                  </el-button>
                </template>
              </el-table-column>
            </el-table>

            <el-empty v-if="!loading && messageList.length === 0" description="暂无消息" />

            <div class="pagination-wrapper">
              <el-pagination
                v-model:current-page="pagination.page"
                v-model:page-size="pagination.size"
                :page-sizes="[10, 20, 50]"
                :total="pagination.total"
                layout="total, sizes, prev, pager, next, jumper"
                background
                @size-change="fetchMessages"
                @current-change="fetchMessages"
              />
            </div>
          </el-card>
        </div>
      </div>
    </el-main>

    <!-- 消息详情弹窗 -->
    <MessageDialog v-model="detailVisible" :message-id="currentMessageId" @read="handleMessageRead" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Bell,
  InfoFilled,
  Promotion,
  WarningFilled,
  Search,
  Check
} from '@element-plus/icons-vue'
import {
  getMessageListApi,
  getUnreadCountApi,
  markReadApi,
  markAllReadApi,
  deleteMessageApi
} from '@/api/message'
import { formatDateTime } from '@/utils/format'
import MessageDialog from '@/components/MessageDialog.vue'

const activeType = ref('all')
const searchKeyword = ref('')
const loading = ref(false)
const messageList = ref([])
const detailVisible = ref(false)
const currentMessageId = ref(null)

const typeTextMap = {
  all: '全部消息',
  system: '系统通知',
  adoption: '领养通知',
  rescue: '救助通知'
}

const unreadCount = reactive({
  total: 0,
  system: 0,
  adoption: 0,
  rescue: 0
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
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

function formatTime(row, column, cellValue) {
  return formatDateTime(cellValue)
}

function handleTypeChange(type) {
  activeType.value = type
  pagination.page = 1
  fetchMessages()
}

function handleSearch() {
  pagination.page = 1
  fetchMessages()
}

async function fetchMessages() {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size
    }
    if (activeType.value !== 'all') {
      params.type = activeType.value
    }
    if (searchKeyword.value) {
      params.keyword = searchKeyword.value
    }
    const res = await getMessageListApi(params)
    if (res.code === 200) {
      messageList.value = res.data.records || []
      pagination.total = res.data.total || 0
    }
  } catch (error) {
    console.error('获取消息列表失败:', error)
  } finally {
    loading.value = false
  }
}

async function fetchUnreadCount() {
  try {
    const res = await getUnreadCountApi()
    if (res.code === 200) {
      const data = res.data || {}
      unreadCount.total = data.total || 0
      unreadCount.system = data.system || 0
      unreadCount.adoption = data.adoption || 0
      unreadCount.rescue = data.rescue || 0
    }
  } catch (error) {
    console.error('获取未读数失败:', error)
  }
}

function handleViewDetail(row) {
  currentMessageId.value = row.id
  detailVisible.value = true
}

function handleMessageRead(id) {
  const msg = messageList.value.find((m) => m.id === id)
  if (msg) {
    msg.isRead = true
    if (unreadCount.total > 0) unreadCount.total--
    if (unreadCount[msg.type] > 0) unreadCount[msg.type]--
  }
}

async function handleMarkRead(row) {
  try {
    const res = await markReadApi(row.id)
    if (res.code === 200) {
      row.isRead = true
      if (unreadCount.total > 0) unreadCount.total--
      if (unreadCount[row.type] > 0) unreadCount[row.type]--
      ElMessage.success('已标记为已读')
    }
  } catch (error) {
    console.error('标记已读失败:', error)
  }
}

async function handleMarkAllRead() {
  try {
    const res = await markAllReadApi()
    if (res.code === 200) {
      messageList.value.forEach((m) => (m.isRead = true))
      unreadCount.total = 0
      unreadCount.system = 0
      unreadCount.adoption = 0
      unreadCount.rescue = 0
      ElMessage.success('全部标记为已读')
    }
  } catch (error) {
    console.error('全部已读失败:', error)
  }
}

function handleDelete(row) {
  ElMessageBox.confirm('确定要删除这条消息吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(async () => {
      try {
        const res = await deleteMessageApi(row.id)
        if (res.code === 200) {
          ElMessage.success('删除成功')
          fetchMessages()
          fetchUnreadCount()
        }
      } catch (error) {
        console.error('删除失败:', error)
      }
    })
    .catch(() => {})
}

onMounted(() => {
  fetchMessages()
  fetchUnreadCount()
})
</script>

<style scoped>
.pc-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  height: 64px;
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-container {
  max-width: 1200px;
  margin: 0 auto;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}
.logo {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #409eff;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
}
.logo-icon {
  font-size: 24px;
}
.header-menu {
  display: flex;
  align-items: center;
  gap: 8px;
}
.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px 24px;
}
.message-page {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}
.message-sidebar {
  flex-shrink: 0;
}
.sidebar-menu {
  border-right: none;
}
.sidebar-menu .el-menu-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 50px;
  border-radius: 6px;
  margin-bottom: 4px;
}
.menu-badge {
  margin-left: auto;
}
.message-content {
  flex: 1;
  min-width: 0;
}
.content-card {
  min-height: 500px;
}
.content-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.content-header h3 {
  margin: 0;
  font-size: 16px;
}
.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.title-link {
  cursor: pointer;
  color: #303133;
  transition: color 0.2s;
}
.title-link:hover {
  color: #409eff;
}
.title-link.is-unread {
  font-weight: 600;
  color: #303133;
}
.pagination-wrapper {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
