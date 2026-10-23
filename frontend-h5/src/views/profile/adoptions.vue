<template>
  <div class="page">
    <van-nav-bar title="我的申请" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div v-if="loading" class="status-container">
      <van-loading type="spinner" size="32" />
      <p>加载中...</p>
    </div>

    <div v-else-if="error" class="status-container">
      <van-empty description="加载失败，请稍后重试">
        <van-button type="primary" size="small" @click="fetchList">重试</van-button>
      </van-empty>
    </div>

    <div v-else-if="records.length === 0" class="status-container">
      <van-empty description="暂无申请记录" />
      <div class="empty-action">
        <van-button type="primary" round to="/animals">去浏览待领养动物</van-button>
      </div>
    </div>

    <van-list v-else v-model:loading="finishLoading" :finished="finished" finished-text="没有更多了" @load="loadMore">
      <van-cell-group inset class="apply-group">
        <van-cell
          v-for="record in records"
          :key="record.id"
          :title="`动物 #${record.animalId}`"
          
          is-link
          @click="goDetail(record.id)"
        >
          <template #value>
            <van-tag :type="statusTagType(record.status)">{{ displayStatus(record.status) }}</van-tag>
          </template>
          <template #label>
            <span>{{ formatDate(record.createTime) }}</span>
            <div v-if="record.status === '已拒绝' && (record.visitNote || record.reviewComment)" class="reject-reason">
              原因：{{ record.visitNote || record.reviewComment }}
            </div>
            <div v-if="record.status === '家访通过'" class="row-actions">
              <van-button size="mini" type="primary" @click.stop="goDetail(record.id)">去签约</van-button>
            </div>
          </template>
        </van-cell>
      </van-cell-group>
    </van-list>
    <van-back-top bottom="80" right="16" />
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/api/request'
import { formatDate } from '@/utils/format'

const router = useRouter()

const records = ref([])
const loading = ref(false)
const error = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const finishLoading = ref(false)
const finished = ref(false)

function displayStatus(s) {
  return s === '家访通过' ? '待签约' : s
}

function statusTagType(status) {
  if (status === '审核通过' || status === '已签署协议') return 'success'
  if (status === '已拒绝') return 'danger'
  return 'primary'
}

function goDetail(id) {
  router.push(`/adoption/${id}`)
}

async function fetchList() {
  loading.value = true
  error.value = false
  try {
    const res = await request.get('/api/adoption/my', { params: { page: 1, size: size.value } })
    if (res.code === 200) {
      records.value = (res.data && res.data.records) || []
      page.value = 1
      total.value = (res.data && res.data.total) || 0
      finished.value = records.value.length >= total.value
    }
  } catch {
    error.value = true
  } finally {
    loading.value = false
    finishLoading.value = false
  }
}

async function loadMore() {
  try {
    const next = page.value + 1
    const res = await request.get('/api/adoption/my', { params: { page: next, size: size.value } })
    if (res.code === 200) {
      records.value = [...records.value, ...((res.data && res.data.records) || [])]
      page.value = next
      finished.value = records.value.length >= ((res.data && res.data.total) || 0)
    }
  } catch {
    showToast('加载失败')
  }
}

fetchList()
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
.empty-action {
  margin-top: 8px;
}
.reject-reason {
  color: #ee0a24;
  font-size: 12px;
  margin-top: 4px;
}
.apply-group {
  margin-top: 16px;
}
</style>