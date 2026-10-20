<template>
  <div class="page">
    <van-nav-bar title="志愿者工作台" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="body">
      <van-notice-bar left-icon="volume-o" text="欢迎参与流浪动物救助志愿工作！以下任务可协助完成。" />
      <van-tabs v-model:active="tab">
        <van-tab title="待协助救助">
          <van-cell-group inset>
            <van-cell
              v-for="item in list"
              :key="item.id"
              :title="item.location || '救助点'"
              :label="item.description"
              is-link
              @click="onTask(item)"
            >
              <template #value>
                <van-tag type="danger" v-if="item.urgency === '紧急' || item.urgency === '特急'">{{ item.urgency }}</van-tag>
                <van-tag v-else>{{ item.status }}</van-tag>
              </template>
            </van-cell>
            <van-empty v-if="!loading && list.length === 0" description="暂无任务" />
          </van-cell-group>
        </van-tab>
        <van-tab title="我的服务">
          <van-cell-group inset>
            <van-cell title="服务说明" label="遛狗、送养陪同、拍照宣传、物资整理等，具体由管理员安排。" />
            <van-cell title="打卡建议" label="参与活动后可在救助详情留言反馈，便于归档。" />
          </van-cell-group>
        </van-tab>
      </van-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { showToast } from 'vant'
import request from '@/api/request'

const tab = ref(0)
const list = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await request.get('/api/animals', { params: { page: 1, size: 20, status: '待领养' } })
    if (res.code === 200) list.value = res.data.records || []
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

function onTask(item) {
  showToast(`已记录意向：${item.name || item.location}`)
}

onMounted(load)
</script>

<style scoped>
.body { padding: 12px; }
</style>
