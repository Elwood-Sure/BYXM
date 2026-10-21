<template>
  <div class="volunteer-apply-page">
    <el-page-header @back="$router.back()" class="page-header">
      <template #content>志愿者报名</template>
    </el-page-header>

    <el-card shadow="never" class="form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" style="max-width:520px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="选填" />
        </el-form-item>
        <el-form-item label="服务类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择" style="width:100%">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="可服务时间" prop="availableTime">
          <el-input v-model="form.availableTime" placeholder="如：周末全天" />
        </el-form-item>
        <el-form-item label="留言" prop="message">
          <el-input v-model="form.message" type="textarea" :rows="4" maxlength="500" show-word-limit
            placeholder="介绍自己或想参与的活动" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSubmit">提交报名</el-button>
          <el-button @click="$router.back()">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { applyVolunteerApi } from '@/api/volunteer'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const types = ['遛狗', '送养', '拍照', '其他']
const form = reactive({ name: '', phone: '', email: '', type: '', availableTime: '', message: '' })

const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确手机号', trigger: 'blur' }
  ],
  type: [{ required: true, message: '请选择服务类型', trigger: 'change' }]
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await applyVolunteerApi({ ...form })
    if (res.code === 200) {
      ElMessage.success('报名成功，请等待审核')
      router.push('/volunteer')
    }
  } catch (e) {
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.volunteer-apply-page { padding: 20px; }
.page-header { margin-bottom: 16px; }
</style>
