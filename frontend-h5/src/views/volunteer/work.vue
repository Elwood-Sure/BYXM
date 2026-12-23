<template>
  <div class="page">
    <van-nav-bar title="工作人员工作台" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="body">
      <van-notice-bar left-icon="volume-o" text="您已通过志愿者申请，可参与家访等派遣任务。" />
      <van-empty v-if="error" description="加载失败，请稍后重试">
        <van-button type="primary" size="small" @click="load">重试</van-button>
      </van-empty>
      <van-tabs v-else v-model:active="tab" @change="load">
        <van-tab title="我的任务">
          <van-cell-group inset>
            <van-cell
              v-for="item in myAssigned"
              :key="'a' + item.applyId"
              :title="`家访 · ${item.animalName || '动物#' + item.animalId}`"
              :label="`${fmtTime(item.visitTime)} · ${item.address || ''}`"
            >
              <template #value>
                <template v-if="canReport(item)">
                  <van-button size="mini" type="success" @click.stop="onResult(item, true)">通过</van-button>
                  <van-button size="mini" type="danger" style="margin-left:4px" @click.stop="onResult(item, false)">投不通过</van-button>
                </template>
                <van-tag v-else type="primary">主责</van-tag>
              </template>
            </van-cell>
            <van-cell
              v-for="item in myJoined"
              :key="'j' + item.applyId"
              :title="`家访 · ${item.animalName || '动物#' + item.animalId}`"
              :label="`${fmtTime(item.visitTime)} · ${item.address || ''}`"
            >
              <template #value>
                <template v-if="canReport(item)">
                  <van-button size="mini" type="success" @click.stop="onResult(item, true)">通过</van-button>
                  <van-button size="mini" type="danger" style="margin-left:4px" @click.stop="onResult(item, false)">投不通过</van-button>
                </template>
                <van-tag v-else type="success">已报名</van-tag>
              </template>
            </van-cell>
            <van-empty v-if="!loading && myAssigned.length + myJoined.length === 0" description="暂无任务" />
          </van-cell-group>
        </van-tab>
        <van-tab title="可参加的家访">
          <van-cell-group inset>
            <van-cell
              v-for="item in openList"
              :key="item.applyId"
              :title="`家访 · ${item.animalName || '动物#' + item.animalId}`"
              :label="`${fmtTime(item.visitTime)} · ${item.shelterLocation || item.address || ''}`"
            >
              <template #value>
                <van-button
                  v-if="item.isAssignee"
                  size="mini"
                  disabled
                >主责</van-button>
                <van-button
                  v-else-if="item.signed"
                  size="mini"
                  type="default"
                  :loading="canceling === item.applyId"
                  @click.stop="onCancel(item)"
                >取消报名</van-button>
                <van-button
                  v-else
                  size="mini"
                  type="primary"
                  :loading="joining === item.applyId"
                  @click.stop="onJoin(item)"
                >报名参加</van-button>
              </template>
            </van-cell>
            <van-empty v-if="!loading && openList.length === 0" description="暂无可报名的家访" />
          </van-cell-group>
        </van-tab>
      </van-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { showToast } from 'vant'
import request from '@/api/request'

const tab = ref(0)
const loading = ref(false)
const error = ref(false)
const joining = ref(null)
const canceling = ref(null)
const myAssigned = ref([])
const myJoined = ref([])
const openList = ref([])

function canReport(item) {
  return item.status === '家访中'
}

async function onResult(item, passed) {
  let note = ''
  if (!passed) {
    note = window.prompt('请填写不通过原因（必填）\n例如：居住空间不足 / 家人不同意 / 环境不安全') || ''
    if (!note.trim()) {
      showToast('不通过必须填写原因')
      return
    }
  } else {
    note = window.prompt('请填写家访意见（可选）') || ''
  }
  try {
    const res = await request.post(`/api/home-visits/${item.applyId}/result`, { passed, note })
    if (res.code === 200) {
      showToast(passed ? '已投票：通过' : '已投票：不通过')
      load()
    }
  } catch (e) {}
}

function fmtTime(t) {
  if (!t) return '时间待定'
  return String(t).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  error.value = false
  try {
    if (tab.value === 0) {
      const res = await request.get('/api/home-visits/my')
      if (res.code === 200) {
        myAssigned.value = res.data?.assigned || []
        myJoined.value = res.data?.joined || []
      }
    } else {
      const res = await request.get('/api/home-visits/open', { params: { page: 1, size: 50 } })
      if (res.code === 200) openList.value = res.data?.records || []
    }
  } catch (e) {
    error.value = true
  } finally {
    loading.value = false
  }
}

async function onJoin(item) {
  joining.value = item.applyId
  try {
    const res = await request.post(`/api/home-visits/${item.applyId}/signup`)
    if (res.code === 200) {
      showToast('报名成功')
      load()
    }
  } catch (e) {
  } finally {
    joining.value = null
  }
}

async function onCancel(item) {
  canceling.value = item.applyId
  try {
    const res = await request.delete(`/api/home-visits/${item.applyId}/signup`)
    if (res.code === 200) {
      showToast('已取消报名')
      load()
    }
  } catch (e) {
  } finally {
    canceling.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.body { padding: 12px; }
</style>
