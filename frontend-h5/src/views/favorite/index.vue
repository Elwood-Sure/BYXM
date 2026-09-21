<template>
  <div class="page">
    <van-nav-bar title="我的收藏" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div v-if="loading" class="status-container">
      <van-loading type="spinner" size="32" />
      <p>加载中...</p>
    </div>

    <div v-else-if="error" class="status-container">
      <van-empty description="加载失败，请稍后重试">
        <van-button type="primary" size="small" @click="fetchList">重试</van-button>
      </van-empty>
    </div>

    <PageEmpty
      v-else-if="records.length === 0"
      description="还没有收藏的动物"
      show-action
      action-text="去逛逛"
      @action="$router.push('/animals')"
    />

    <van-list v-else v-model:loading="finishLoading" :finished="finished" finished-text="没有更多了" @load="loadMore">
      <div class="favorite-grid">
        <AnimalCard
          v-for="item in records"
          :key="item.animalId || item.id"
          :animal="item.animal || item"
          @click="goDetail(item)"
        />
      </div>
    </van-list>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { useFavoriteStore } from '@/stores/favorite'
import AnimalCard from '@/components/AnimalCard.vue'
import PageEmpty from '@/components/PageEmpty.vue'

const router = useRouter()
const favoriteStore = useFavoriteStore()

const records = ref([])
const loading = ref(false)
const error = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const finishLoading = ref(false)
const finished = ref(false)

async function fetchList() {
  loading.value = true
  error.value = false
  try {
    const data = await favoriteStore.fetchMyFavorites(1, size.value)
    if (data) {
      records.value = data.records || []
      page.value = 1
      total.value = data.total || 0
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
    const data = await favoriteStore.fetchMyFavorites(next, size.value)
    if (data) {
      records.value = [...records.value, ...(data.records || [])]
      page.value = next
      finished.value = records.value.length >= (data.total || 0)
    }
  } catch {
    showToast('加载失败')
  }
}

function goDetail(item) {
  const animalId = item.animalId || item.id
  router.push(`/animals/${animalId}`)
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
.favorite-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  padding: 12px 16px;
}
</style>
