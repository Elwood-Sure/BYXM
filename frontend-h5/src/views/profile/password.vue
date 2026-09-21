<template>
  <div class="page">
    <van-nav-bar title="修改密码" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div class="form-container">
      <van-form @submit="handleSubmit">
        <van-cell-group inset>
          <van-field
            v-model="form.oldPassword"
            type="password"
            name="oldPassword"
            label="旧密码"
            placeholder="请输入旧密码"
            :rules="[{ required: true, message: '请输入旧密码' }]"
          />
          <van-field
            v-model="form.newPassword"
            type="password"
            name="newPassword"
            label="新密码"
            placeholder="请输入新密码"
            :rules="[
              { required: true, message: '请输入新密码' },
              { min: 6, message: '新密码至少6位' }
            ]"
          />
          <van-field
            v-model="form.confirmPassword"
            type="password"
            name="confirmPassword"
            label="确认密码"
            placeholder="请再次输入新密码"
            :rules="[
              { required: true, message: '请确认新密码' },
              { validator: validateConfirm, message: '两次输入的密码不一致' }
            ]"
          />
        </van-cell-group>
        <div style="margin: 16px;">
          <van-button
            round
            block
            type="primary"
            native-type="submit"
            :loading="loading"
          >
            确认修改
          </van-button>
        </div>
      </van-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { showToast, showDialog } from 'vant'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { updatePasswordApi } from '@/api/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)

const form = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

function validateConfirm(val) {
  return val === form.newPassword
}

async function handleSubmit() {
  loading.value = true
  try {
    const res = await updatePasswordApi({
      oldPassword: form.oldPassword,
      newPassword: form.newPassword
    })
    if (res.code === 200) {
      showToast('密码修改成功')
      setTimeout(() => {
        showDialog({
          title: '提示',
          message: '密码已修改，请重新登录'
        }).then(() => {
          userStore.logout()
          router.replace('/login')
        }).catch(() => {
          userStore.logout()
          router.replace('/login')
        })
      }, 500)
    }
  } catch (error) {
    showToast(error.message || '修改失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.form-container {
  padding: 20px 0;
}
</style>
