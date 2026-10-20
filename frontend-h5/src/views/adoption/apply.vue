<template>
  <div class="page">
    <van-nav-bar title="领养申请" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="form-container">
      <h3 class="form-title">填写领养申请</h3>

      <!-- 动物信息 -->
      <div class="animal-info" v-if="animal">
        <van-image :src="firstImage" width="80" height="80" fit="cover" radius="8" />
        <div class="animal-info-text">
          <h4 class="animal-name">{{ animal.name }}</h4>
          <p class="animal-desc">{{ animal.breed || animal.species }} · {{ animal.gender }}</p>
          <van-tag :type="animal.status === '待领养' ? 'success' : 'warning'" size="small">
            {{ animal.status }}
          </van-tag>
        </div>
      </div>

      <van-form @submit="handleSubmit">
        <van-cell-group inset>
          <van-field
            v-model="form.applicantName"
            name="applicantName"
            label="姓名"
            placeholder="请输入您的姓名"
            :rules="[{ required: true, message: '请输入姓名' }]"
          />
          <van-field
            v-model="form.phone"
            name="phone"
            label="手机号"
            placeholder="请输入手机号"
            :rules="[{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请输入正确手机号' }]"
          />
          <van-field
            v-model="form.email"
            name="email"
            label="邮箱"
            placeholder="请输入邮箱(选填)"
          />
          <van-field
            v-model="form.address"
            name="address"
            label="地址"
            placeholder="请输入居住地址"
            :rules="[{ required: true, message: '请输入地址' }]"
          />
          <van-field
            v-model="form.housingType"
            is-link
            readonly
            name="housingType"
            label="住房类型"
            placeholder="请选择住房类型"
            :rules="[{ required: true, message: '请选择住房类型' }]"
            @click="showHousingPicker = true"
          />
          <van-field
            v-model="form.hasExperience"
            is-link
            readonly
            name="hasExperience"
            label="养宠经验"
            placeholder="请选择"
            :rules="[{ required: true, message: '请选择是否有养宠经验' }]"
            @click="showExpPicker = true"
          />
          <van-field
            v-model="form.reason"
            rows="3"
            autosize
            type="textarea"
            name="reason"
            label="领养理由"
            placeholder="请详细说明您想领养的理由..."
            :rules="[{ required: true, message: '请填写领养理由' }]"
          />
        </van-cell-group>
        <div v-if="hasPendingApply" class="pending-tip">
          您已对该动物提交过申请，请等待审核结果，请勿重复提交。
        </div>
        <div style="margin: 16px;">
          <van-button round block type="primary" native-type="submit" :loading="loading" :disabled="hasPendingApply">
            提交申请
          </van-button>
        </div>
      </van-form>
    </div>

    <!-- 住房类型选择 -->
    <van-popup v-model:show="showHousingPicker" position="bottom">
      <van-picker
        :columns="housingOptions"
        @confirm="onHousingConfirm"
        @cancel="showHousingPicker = false"
      />
    </van-popup>

    <!-- 养宠经验选择 -->
    <van-popup v-model:show="showExpPicker" position="bottom">
      <van-picker
        :columns="expOptions"
        @confirm="onExpConfirm"
        @cancel="showExpPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import request from '@/api/request'
import { getAnimalDetailApi } from '@/api/animal'
import { assetUrl } from '@/utils/assetUrl'

const route = useRoute()
const router = useRouter()
const animalId = route.params.animalId
const loading = ref(false)
const showHousingPicker = ref(false)
const showExpPicker = ref(false)
const hasPendingApply = ref(false)
const animal = ref(null)

const firstImage = computed(() => {
  if (!animal.value?.imageUrls) return ''
  if (typeof animal.value.imageUrls === 'string') {
    return assetUrl(animal.value.imageUrls.split(',')[0] || '')
  }
  if (Array.isArray(animal.value.imageUrls)) {
    return assetUrl(animal.value.imageUrls[0] || '')
  }
  return ''
})

const housingOptions = [
  { text: '自有住房', value: '自有住房' },
  { text: '租赁', value: '租赁' },
  { text: '与家人同住', value: '与家人同住' },
  { text: '宿舍', value: '宿舍' }
]
const expOptions = [
  { text: '有养宠经验', value: '有' },
  { text: '无养宠经验', value: '无' }
]

const form = reactive({
  applicantName: '',
  phone: '',
  email: '',
  address: '',
  housingType: '',
  hasExperience: '',
  reason: ''
})

function onHousingConfirm({ selectedValues, selectedOptions }) {
  const v = selectedValues?.[0] ?? selectedOptions?.[0]
  form.housingType = (typeof v === 'string' ? v : v?.text) || ''
  showHousingPicker.value = false
}

function onExpConfirm({ selectedValues, selectedOptions }) {
  const v = selectedValues?.[0] ?? selectedOptions?.[0]
  form.hasExperience = (typeof v === 'string' ? v : v?.text) || ''
  showExpPicker.value = false
}

async function handleSubmit() {
  if (hasPendingApply.value) {
    showToast('您已提交过申请，请等待审核结果')
    return
  }
  loading.value = true
  try {
    const res = await request.post('/api/adoption/apply', {
      ...form,
      animalId: Number(animalId)
    })
    if (res.code === 200) {
      showToast('申请已提交，请等待审核')
      router.push('/profile')
    }
  } catch (error) {
    console.error('提交失败:', error)
  } finally {
    loading.value = false
  }
}

async function fetchAnimalInfo() {
  try {
    const res = await getAnimalDetailApi(animalId)
    if (res.code === 200) {
      animal.value = res.data
    }
  } catch {
    // 获取动物信息失败不影响表单展示，静默忽略
  }
}

onMounted(async () => {
  fetchAnimalInfo()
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
.form-container {
  padding: 20px 0;
}
.form-title {
  text-align: center;
  font-size: 20px;
  margin-bottom: 20px;
  color: #323233;
}
.animal-info {
  display: flex;
  align-items: center;
  margin: 0 16px 16px;
  padding: 12px;
  background: #f7f8fa;
  border-radius: 8px;
}
.animal-info-text {
  margin-left: 12px;
  flex: 1;
}
.animal-info-text .animal-name {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 4px;
  color: #323233;
}
.animal-info-text .animal-desc {
  font-size: 12px;
  color: #969799;
  margin: 0 0 6px;
}
.pending-tip {
  margin: 8px 16px;
  padding: 10px 12px;
  font-size: 13px;
  color: #ed6a0c;
  background: #fff7e8;
  border-radius: 6px;
}
</style>