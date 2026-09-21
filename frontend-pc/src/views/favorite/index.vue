<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/profile')">个人中心</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="main-content">
      <div class="section-header">
        <h2>我的收藏</h2>
      </div>

      <div v-loading="loading" class="favorite-box">
        <el-empty v-if="!loading && favoriteList.length === 0" description="暂无收藏的动物" />

        <div v-else class="animal-grid">
          <AnimalCard
            v-for="item in favoriteList"
            :key="item.id"
            :animal="item"
            @click="goDetail(item.id)"
          />
        </div>
      </div>

      <div class="pagination-wrapper" v-if="total > 0">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[8, 12, 20]"
          layout="total, sizes, prev, pager, next"
          @size-change="fetchFavorites"
          @current-change="fetchFavorites"
        />
      </div>
    </el-main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyFavorites } from '@/api/favorite'
import AnimalCard from '@/components/AnimalCard.vue'

const router = useRouter()
const loading = ref(false)
const favoriteList = ref([])
const page = ref(1)
const size = ref(12)
const total = ref(0)

function fetchFavorites() {
  loading.value = true
  getMyFavorites({ page: page.value, size: size.value })
    .then((res) => {
      if (res.code === 200) {
        favoriteList.value = res.data.records || []
        total.value = res.data.total || 0
      }
    })
    .catch((error) => {
      console.error('获取收藏列表失败:', error)
    })
    .finally(() => {
      loading.value = false
    })
}

function goDetail(id) {
  router.push(`/animals/${id}`)
}

onMounted(fetchFavorites)
</script>

<style scoped>
.pc-header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  height: 60px;
}
.header-container {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
}
.logo {
  font-size: 20px;
  cursor: pointer;
  color: #409eff;
}
.header-menu {
  display: flex;
  align-items: center;
  gap: 8px;
}
.main-content {
  max-width: 1200px;
  margin: 0 auto;
}
.section-header {
  margin-bottom: 20px;
  padding: 20px 0 0;
}
.section-header h2 {
  font-size: 24px;
}
.favorite-box {
  min-height: 400px;
}
.animal-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 30px;
}
</style>
