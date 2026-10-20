<template>
  <div class="page">
    <van-nav-bar title="志愿者招募" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="form-container">
      <h2 class="form-title">义工报名</h2>
      <van-form @submit="handleSubmit">
        <van-cell-group inset>
          <van-field v-model="form.name" label="姓名" placeholder="请输入姓名"
            :rules="[{ required: true, message: '请输入姓名' }]" />
          <van-field v-model="form.phone" label="手机号" placeholder="请输入手机号"
            :rules="[{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请输入正确手机号' }]" />
          <van-field v-model="form.email" label="邮箱" placeholder="选填" />
          <van-field v-model="form.type" label="服务类型" readonly is-link
            placeholder="请选择" @click="showType = true"
            :rules="[{ required: true, message: '请选择服务类型' }]" />
          <van-field v-model="form.availableTime" label="可服务时间" placeholder="如：周末全天" />
          <van-field v-model="form.message" type="textarea" label="留言" placeholder="介绍自己或想参与的活动"
            rows="3" maxlength="500" show-word-limit />
        </van-cell-group>
        <div style="margin: 16px;">
          <van-button round block type="primary" native-type="submit" :loading="loading">提交报名</van-button>
        </div>
      </van-form>
      <van-cell-group inset title="服务类型说明">
        <van-cell title="遛狗" label="定期到校内带狗狗散步" />
        <van-cell title="送养" label="协助对接领养家庭" />
        <van-cell title="拍照" label="为待领养动物拍摄照片" />
        <van-cell title="其他" label="活动组织、物资搬运等" />
      </van-cell-group>
    </div>
    <van-popup v-model:show="showType" position="bottom">
      <van-picker :columns="types" @confirm="(v) => { form.type = v; showType = false }" @cancel="showType = false" />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { showToast } from 'vant'
import { applyVolunteerApi } from '@/api/volunteer'

const loading = ref(false)
const showType = ref(false)
const types = ['遛狗', '送养', '拍照', '其他']
const form = reactive({ name: '', phone: '', email: '', type: '', availableTime: '', message: '' })

async function handleSubmit() {
  loading.value = true
  try {
    const res = await applyVolunteerApi({ ...form })
    if (res.code === 200) {
      showToast('报名成功，请等待审核')
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.form-container { padding: 24px 12px 40px; }
.form-title { text-align: center; font-size: 20px; margin-bottom: 16px; }
</style>
