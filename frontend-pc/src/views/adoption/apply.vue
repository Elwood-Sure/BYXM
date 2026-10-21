<template>
  <div class="page">
    <el-header class="pc-header">
      <div class="header-container">
        <h1 class="logo" @click="$router.push('/')">流浪动物救助领养平台</h1>
      </div>
    </el-header>
    <el-main class="main-content">
      <!-- 动物信息卡片 -->
      <el-card v-if="animal" class="animal-info-card" shadow="never">
        <div class="animal-info-row">
          <el-image
            v-if="animalImage"
            :src="animalImage"
            fit="cover"
            class="animal-thumb"
          >
            <template #error>
              <div class="image-placeholder">
                <el-icon :size="32"><Picture /></el-icon>
              </div>
            </template>
          </el-image>
          <div v-else class="image-placeholder animal-thumb">
            <el-icon :size="32"><Picture /></el-icon>
          </div>
          <div class="animal-detail">
            <h3>{{ animal.name }}</h3>
            <el-tag :type="animal.status === '待领养' ? 'primary' : 'success'" size="small">
              {{ animal.status }}
            </el-tag>
            <p class="animal-meta">
              {{ animal.species || '未知' }} · {{ animal.breed || '未知' }} · {{ animal.gender || '未知' }} · {{ animal.age ? animal.age + '龄' : '年龄未知' }}
            </p>
            <p class="animal-location">
              <el-icon><Location /></el-icon>
              {{ animal.shelterLocation || '待补充' }}
            </p>
          </div>
        </div>
      </el-card>

      <el-card class="form-card" shadow="never">
        <template #header><h2>填写领养申请</h2></template>
        <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" label-position="right">
          <el-form-item label="姓名" prop="applicantName">
            <el-input v-model="form.applicantName" placeholder="请输入您的姓名" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="请输入手机号" />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" placeholder="请输入邮箱(选填)" />
          </el-form-item>
          <el-form-item label="地址" prop="address">
            <el-input v-model="form.address" placeholder="请输入居住地址" />
          </el-form-item>
          <el-form-item label="住房类型" prop="housingType">
            <el-select v-model="form.housingType" placeholder="请选择住房类型">
              <el-option label="自有" value="自有" />
              <el-option label="租赁" value="租赁" />
              <el-option label="宿舍" value="宿舍" />
            </el-select>
          </el-form-item>
          <el-form-item label="养宠经验" prop="hasExperience">
            <el-select v-model="form.hasExperience" placeholder="请选择">
              <el-option label="是" value="是" />
              <el-option label="否" value="否" />
            </el-select>
          </el-form-item>
          <el-form-item label="领养理由" prop="reason">
            <el-input
              v-model="form.reason"
              type="textarea"
              :rows="4"
              placeholder="请详细说明您想领养的理由..."
            />
          </el-form-item>
          <el-alert
            v-if="hasPendingApply"
            type="warning"
            show-icon
            :closable="false"
            title="您已对该动物提交过申请，请等待审核结果，请勿重复提交。"
            style="margin-bottom: 16px"
          />
          <el-form-item>
            <el-button type="primary" :loading="loading" :disabled="hasPendingApply" @click="handleSubmit" size="large">
              提交申请
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </el-main>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Picture, Location } from '@element-plus/icons-vue'
import request from '@/api/request'
import { getAnimalDetailApi } from '@/api/animal'
import { assetUrl } from '@/utils/assetUrl'

const route = useRoute()
const router = useRouter()
const animalId = route.params.animalId
const formRef = ref(null)
const loading = ref(false)
const hasPendingApply = ref(false)

// 动物信息
const animal = ref(null)

const animalImage = computed(() => {
  if (!animal.value?.imageUrls) return ''
  if (Array.isArray(animal.value.imageUrls)) {
    return assetUrl(animal.value.imageUrls[0] || '')
  }
  if (typeof animal.value.imageUrls === 'string') {
    return assetUrl(animal.value.imageUrls.split(',')[0] || '')
  }
  return ''
})

const form = reactive({
  applicantName: '',
  phone: '',
  email: '',
  address: '',
  housingType: '',
  hasExperience: '',
  reason: ''
})

const rules = {
  applicantName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请输入正确手机号', trigger: 'blur' }],
  address: [{ required: true, message: '请输入地址', trigger: 'blur' }],
  housingType: [{ required: true, message: '请选择住房类型', trigger: 'change' }],
  hasExperience: [{ required: true, message: '请选择是否有养宠经验', trigger: 'change' }],
  reason: [{ required: true, message: '请填写领养理由', trigger: 'blur' }]
}

async function handleSubmit() {
  if (hasPendingApply.value) {
    ElMessage.warning('您已提交过申请，请等待审核结果')
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await request.post('/api/adoption/apply', {
      ...form,
      animalId: Number(animalId)
    })
    if (res.code === 200) {
      ElMessage.success('申请已提交，请等待审核')
      router.push('/profile')
    }
  } catch (error) {
    console.error('提交失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  // 查询动物信息
  try {
    const res = await getAnimalDetailApi(animalId)
    if (res.code === 200) {
      animal.value = res.data
    }
  } catch {
    // 查询失败不影响表单展示，静默忽略
  }

  // 查询是否已有待审核申请
  try {
    const res = await request.get('/api/adoption/my', { params: { page: 1, size: 100 } })
    if (res.code === 200 && res.data?.records) {
      hasPendingApply.value = res.data.records.some(
        (a) => Number(a.animalId) === Number(animalId) && a.status === '待审核'
      )
    }
  } catch {
    // 查询失败不影响表单展示，静默忽略
  }
})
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
  align-items: center;
  height: 100%;
}
.logo {
  font-size: 20px;
  cursor: pointer;
  color: #2f6b4f;
}
.main-content {
  max-width: 800px;
  margin: 20px auto;
}
.animal-info-card {
  margin-bottom: 20px;
}
.animal-info-row {
  display: flex;
  gap: 20px;
  align-items: center;
}
.animal-thumb {
  width: 120px;
  height: 120px;
  border-radius: 8px;
  flex-shrink: 0;
}
.image-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #c0c4cc;
}
.animal-detail {
  flex: 1;
}
.animal-detail h3 {
  font-size: 20px;
  margin: 0 0 8px;
}
.animal-meta {
  color: #606266;
  font-size: 14px;
  margin: 8px 0;
}
.animal-location {
  color: #909399;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 4px;
  margin: 0;
}
</style>