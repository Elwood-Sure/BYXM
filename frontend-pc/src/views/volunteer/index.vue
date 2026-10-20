<template>
  <div class="vol-page">
    <el-card shadow="never">
      <template #header>
        <h2>志愿者 / 义工</h2>
      </template>
      <p v-if="approved">您已是认证志愿者，可进入工作台参与协助任务。</p>
      <p v-else-if="status === '待审核'">报名已提交，等待管理员审核。</p>
      <p v-else>欢迎报名成为志愿者：遛狗、送养、拍照、活动协助。</p>
      <el-space>
        <el-button v-if="approved" type="primary" @click="goWork">进入志愿者工作台</el-button>
        <el-button v-else type="primary" @click="goApply">申请成为志愿者</el-button>
        <el-button @click="$router.back()">返回</el-button>
      </el-space>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyVolunteerStatusApi } from '@/api/volunteer'

const router = useRouter()
const status = ref('')
const approved = ref(false)

function goApply() { router.push('/volunteer/apply') }
function goWork() {
  // 简化：PC 工作台与 H5 同思路，跳到申请页展示说明或后续扩展
  router.push('/volunteer/apply')
}

onMounted(async () => {
  try {
    const res = await getMyVolunteerStatusApi()
    if (res.code === 200 && res.data) {
      status.value = res.data.status || ''
      approved.value = !!res.data.approved
    }
  } catch (e) {}
})
</script>

<style scoped>
.vol-page { padding: 24px; }
</style>
