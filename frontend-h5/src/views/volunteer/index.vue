<template>
  <div class="page">
    <van-nav-bar title="志愿工作台" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="body">
      <van-loading v-if="loading" vertical>加载中...</van-loading>
      <div v-else-if="error" class="status-container">
        <van-empty description="加载失败，请稍后重试">
          <van-button type="primary" size="small" @click="loadStatus">重试</van-button>
        </van-empty>
      </div>
      <template v-else>
        <van-notice-bar
          v-if="status === '待审核'"
          left-icon="info-o"
          text="报名已提交，等待管理员审核"
        />
        <van-notice-bar
          v-else-if="status === '已拒绝'"
          left-icon="warning-o"
          text="报名未通过，可修改后重新报名"
        />
        <div class="cards">
          <div v-if="approved" class="card" @click="router.push('/volunteer/work')">
            <div class="title">工作人员工作台</div>
            <div class="desc">查看可协助的救助任务、打卡与反馈</div>
          </div>
          <div v-if="!approved" class="card primary" @click="router.push('/volunteer/apply')">
            <div class="title">申请成为志愿者</div>
            <div class="desc">遛狗 · 送养 · 拍照 · 活动协助</div>
          </div>
          <div class="card" @click="router.push('/volunteer/apply')">
            <div class="title">{{ approved ? '查看/更新报名信息' : '了解报名条件' }}</div>
            <div class="desc">服务类型与可服务时间</div>
          </div>
        </div>
        <p class="tip">状态：<b>{{ status || '未报名' }}</b>。管理员通过后即可进入工作台。</p>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/api/request'

const router = useRouter()
const loading = ref(true)
const error = ref(false)
const status = ref('')
const approved = ref(false)

async function loadStatus() {
  loading.value = true
  error.value = false
  try {
    const res = await request.get('/api/volunteers/status')
    if (res.code === 200 && res.data) {
      status.value = res.data.status || ''
      approved.value = !!res.data.approved
    }
  } catch (e) {
    error.value = true
  } finally {
    loading.value = false
  }
}

onMounted(loadStatus)
</script>

<style scoped>
.body { padding: 16px; }
.status-container { padding: 40px 16px; }
.cards { display: flex; flex-direction: column; gap: 12px; }
.card {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}
.card.primary { background: #e8f3ff; border: 1px solid #9ecbff; }
.title { font-size: 16px; font-weight: 600; margin-bottom: 4px; }
.desc { font-size: 13px; color: #666; }
.tip { margin-top: 16px; font-size: 13px; color: #999; }
</style>
