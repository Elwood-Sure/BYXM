<template>
  <van-tabbar v-model="active" route fixed placeholder>
    <van-tabbar-item to="/" icon="home-o">首页</van-tabbar-item>
    <van-tabbar-item to="/animals" icon="cluster-o">动物</van-tabbar-item>
    <van-tabbar-item to="/rescue/report" icon="newspaper-o">救助</van-tabbar-item>
    <van-tabbar-item to="/volunteer" icon="friends-o">义工</van-tabbar-item>
    <van-tabbar-item to="/profile" icon="user-o">
      <template #icon>
        <van-badge :content="badgeContent" :show="showBadge" :max="99">
          <van-icon name="user-o" size="20" />
        </van-badge>
      </template>
      我的
    </van-tabbar-item>
  </van-tabbar>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useMessageStore } from '@/stores/message'
import { getToken } from '@/utils/auth'

const active = ref(0)
const messageStore = useMessageStore()

const showBadge = computed(() => {
  return messageStore.unreadCount > 0
})

const badgeContent = computed(() => {
  return messageStore.unreadCount
})

let timer = null

function startPolling() {
  if (timer) return
  timer = setInterval(() => {
    if (getToken()) {
      messageStore.fetchUnreadCount()
    }
  }, 60000) // 每60秒刷新一次
}

function stopPolling() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

onMounted(() => {
  if (getToken()) {
    messageStore.fetchUnreadCount()
  }
  startPolling()
})

onBeforeUnmount(stopPolling)
</script>

<style scoped>
</style>
