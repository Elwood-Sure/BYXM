<template>
  <div class="page">
    <van-nav-bar title="关于我们" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div class="about-container">
      <div class="logo">🐾</div>
      <div class="platform-name">{{ config.platformName || '流浪动物救助领养平台' }}</div>
      <div class="version">版本 {{ config.version || 'v1.0.0' }}</div>

      <div class="intro">
        <p>{{ config.description || '流浪动物救助领养平台致力于为流浪动物寻找温暖的家，连接爱心人士与需要帮助的小动物，提供救助、领养、志愿者等多元化服务。让我们一起用爱守护每一个生命。' }}</p>
      </div>

      <van-cell-group inset class="info-group">
        <van-cell title="联系电话" :value="config.contactPhone || '400-123-4567'" />
        <van-cell title="联系邮箱" :value="config.contactEmail || 'contact@strayanimal.org'" />
        <van-cell title="ICP备案号" :value="config.icpNumber || '京ICP备12345678号'" />
      </van-cell-group>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAllConfigApi } from '@/api/config'

const config = ref({})

async function fetchConfig() {
  try {
    const res = await getAllConfigApi()
    if (res.code === 200 && res.data) {
      config.value = res.data
    }
  } catch {
    // 接口失败时使用默认值
  }
}

onMounted(() => {
  fetchConfig()
})
</script>

<style scoped>
.about-container {
  padding: 32px 16px;
  text-align: center;
}
.logo {
  font-size: 64px;
  margin-bottom: 12px;
}
.platform-name {
  font-size: 20px;
  font-weight: bold;
  color: #323233;
  margin-bottom: 8px;
}
.version {
  font-size: 13px;
  color: #969799;
  margin-bottom: 24px;
}
.intro {
  padding: 0 8px 24px;
  text-align: left;
}
.intro p {
  font-size: 14px;
  color: #646566;
  line-height: 1.8;
  margin: 0;
}
.info-group {
  margin-top: 8px;
}
</style>
