<template>
  <div class="not-found">
    <div class="code">404</div>
    <p class="msg">页面不存在或已移除</p>
    <van-button type="primary" block round @click="goHome">返回首页</van-button>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
const goHome = () => router.replace('/')
</script>

<style scoped>
.not-found {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 70vh;
  padding: 40px 24px;
  text-align: center;
}
.code {
  font-size: 72px;
  font-weight: bold;
  color: #2f6b4f;
  line-height: 1;
}
.msg {
  margin: 16px 0 32px;
  font-size: 15px;
  color: #969799;
}
</style>