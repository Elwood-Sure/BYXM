<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
        <div class="header-menu">
          <el-button text @click="$router.push('/')">首页</el-button>
          <el-button v-if="!userStore.isLoggedIn" text @click="goPortal">登录</el-button>
          <el-dropdown v-else trigger="click">
            <span class="user-dropdown">
              {{ userStore.userInfo?.username || '用户' }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-item @click="$router.push('/profile')">个人中心</el-dropdown-item>
              <el-dropdown-item @click="handleLogout">退出登录</el-dropdown-item>
            </template>
          </el-dropdown>
        </div>
      </div>
    </el-header>

    <el-main class="main-content">
      <!-- 搜索与筛选 -->
      <el-card class="filter-panel" shadow="never">
        <div class="filter-row">
          <div class="filter-item">
            <span class="filter-label">关键词：</span>
            <el-input v-model="keyword" placeholder="搜索动物名称/品种" style="width: 220px" clearable @clear="handleFilter" />
          </div>
          <div class="filter-item">
            <span class="filter-label">物种：</span>
            <el-select v-model="species" placeholder="全部" clearable style="width: 110px" @change="handleFilter">
              <el-option label="猫" value="猫" />
              <el-option label="狗" value="狗" />
              <el-option label="其他" value="其他" />
            </el-select>
          </div>
          <div class="filter-item">
            <span class="filter-label">性别：</span>
            <el-select v-model="gender" placeholder="全部" clearable style="width: 110px" @change="handleFilter">
              <el-option label="公" value="公" />
              <el-option label="母" value="母" />
            </el-select>
          </div>
          <div class="filter-item">
            <span class="filter-label">体型：</span>
            <el-select v-model="sizeType" placeholder="全部" clearable style="width: 110px" @change="handleFilter">
              <el-option label="小型" value="小型" />
              <el-option label="中型" value="中型" />
              <el-option label="大型" value="大型" />
            </el-select>
          </div>
          <div class="filter-item">
            <span class="filter-label">状态：</span>
            <el-select v-model="status" placeholder="全部" clearable style="width: 110px" @change="handleFilter">
              <el-option label="待领养" value="待领养" />
              <el-option label="已领养" value="已领养" />
            </el-select>
          </div>
        </div>
        <div class="filter-row">
          <div class="filter-item">
            <span class="filter-label">年龄范围：</span>
            <el-input-number v-model="minAge" :min="0" :max="30" placeholder="最小" style="width: 100px" @change="handleFilter" />
            <span class="age-sep">~</span>
            <el-input-number v-model="maxAge" :min="0" :max="30" placeholder="最大" style="width: 100px" @change="handleFilter" />
            <span class="age-unit">岁</span>
            <el-button text type="primary" @click="resetAge" style="margin-left: 8px">重置</el-button>
          </div>
          <div class="filter-item filter-actions">
            <el-button type="primary" @click="handleFilter">搜索</el-button>
            <el-button @click="resetFilter">重置</el-button>
          </div>
        </div>
      </el-card>

      <!-- 错误态 -->
      <el-result v-if="loadError" icon="error" title="加载失败" sub-title="网络异常或服务器暂不可用，请稍后重试">
        <template #extra>
          <el-button type="primary" @click="fetchAnimals">重新加载</el-button>
        </template>
      </el-result>

      <!-- 列表 -->
      <div v-else class="animal-grid" v-loading="loading">
        <el-empty v-if="!loading && animals.length === 0" description="暂无动物信息" />
        <el-card
          v-for="animal in animals"
          :key="animal.id"
          class="animal-card"
          :body-style="{ padding: '0' }"
          shadow="hover"
          @click="goDetail(animal.id)"
        >
          <el-image :src="assetUrl(String(animal.imageUrls || '').split(',')[0])" fit="cover" class="animal-image">
            <template #error>
              <div class="image-placeholder">
                <el-icon><Picture /></el-icon>
              </div>
            </template>
          </el-image>
          <div class="animal-info">
            <h3>{{ animal.name }}</h3>
            <p>{{ animal.species }} · {{ animal.breed || '未知' }} · {{ animal.age || '未知' }}龄</p>
            <el-tag :type="animal.status === '待领养' ? 'primary' : 'success'" size="small">
              {{ animal.status }}
            </el-tag>
          </div>
        </el-card>
      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper" v-if="total > 0">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 30]"
          layout="total, sizes, prev, pager, next"
          @size-change="fetchAnimals"
          @current-change="fetchAnimals"
        />
      </div>
    </el-main>
  </div>
</template>

<script setup>
function goPortal() { window.location.href = '/portal/' }

import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getAnimalListApi } from '@/api/animal'
import { ElMessageBox } from 'element-plus'
import { ArrowDown, Picture } from '@element-plus/icons-vue'
import { assetUrl } from '@/utils/assetUrl'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const loadError = ref(false)
const animals = ref([])
const page = ref(1)
const size = ref(12)
const total = ref(0)
const keyword = ref('')
const species = ref('')
const gender = ref('')
const sizeType = ref('')
const status = ref('')
const minAge = ref(null)
const maxAge = ref(null)

function handleFilter() {
  page.value = 1
  fetchAnimals()
}

function resetAge() {
  minAge.value = null
  maxAge.value = null
  handleFilter()
}

function resetFilter() {
  keyword.value = ''
  species.value = ''
  gender.value = ''
  sizeType.value = ''
  status.value = ''
  minAge.value = null
  maxAge.value = null
  handleFilter()
}

function fetchAnimals() {
  loading.value = true
  loadError.value = false
  const params = { page: page.value, size: size.value }
  if (keyword.value) params.keyword = keyword.value
  if (species.value) params.species = species.value
  if (gender.value) params.gender = gender.value
  if (sizeType.value) params.size = sizeType.value
  if (status.value) params.status = status.value
  if (minAge.value !== null && minAge.value !== undefined) params.minAge = minAge.value
  if (maxAge.value !== null && maxAge.value !== undefined) params.maxAge = maxAge.value

  getAnimalListApi(params)
    .then((res) => {
      if (res.code === 200) {
        animals.value = res.data.records
        total.value = res.data.total
      } else {
        loadError.value = true
      }
    })
    .catch((e) => {
      console.error('获取动物列表失败', e)
      loadError.value = true
    })
    .finally(() => {
      loading.value = false
    })
}

function goDetail(id) {
  router.push(`/animals/${id}`)
}

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logout()
    goPortal()
  }).catch(() => {})
}

onMounted(fetchAnimals)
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
  color: #2f6b4f;
}
.header-menu {
  display: flex;
  align-items: center;
  gap: 8px;
}
.user-dropdown {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
}
.main-content {
  max-width: 1200px;
  margin: 20px auto;
  min-height: calc(100vh - 60px);
}
.filter-panel {
  margin-bottom: 20px;
}
.filter-panel :deep(.el-card__body) {
  padding: 16px 20px;
}
.filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: center;
}
.filter-row + .filter-row {
  margin-top: 12px;
}
.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
}
.filter-label {
  color: #606266;
  font-size: 14px;
  white-space: nowrap;
}
.age-sep {
  color: #909399;
  margin: 0 4px;
}
.age-unit {
  color: #909399;
  font-size: 13px;
}
.filter-actions {
  margin-left: auto;
}
.animal-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}
.animal-card {
  cursor: pointer;
}
.animal-image {
  height: 200px;
  width: 100%;
}
.image-placeholder {
  height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  font-size: 48px;
  color: #c0c4cc;
}
.animal-info {
  padding: 12px 16px;
}
.animal-info h3 {
  font-size: 16px;
  margin-bottom: 4px;
}
.animal-info p {
  color: #909399;
  font-size: 13px;
  margin-bottom: 8px;
}
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 30px;
}

.page { background: var(--bg); min-height: 100vh; }
.page-title { color: var(--text); font-size: 26px; font-weight: 800; }
.search-card, :deep(.el-card) {
  border: none;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}
.animal-card {
  border-radius: var(--radius);
  overflow: hidden;
  transition: transform 0.15s, box-shadow 0.15s;
}
.animal-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-hover);
}

</style>