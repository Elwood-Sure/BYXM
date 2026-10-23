import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getUnreadCountApi, markAllReadApi } from '@/api/message'
import { getToken } from '@/utils/auth'

export const useMessageStore = defineStore('message', () => {
  const unreadCount = ref(0)

  /**
   * 拉取未读消息数量
   */
  async function fetchUnreadCount() {
    if (!getToken()) {
      unreadCount.value = 0
      return
    }
    try {
      const res = await getUnreadCountApi()
      if (res.code === 200) {
        unreadCount.value = res.data?.count ?? res.data ?? 0
      }
    } catch (error) {
      console.error('获取未读消息数失败:', error)
    }
  }

  /**
   * 全部已读后清零
   */
  let timer = null
  let last = 0

  /**
   * 轮询未读，新增时 showToast 提醒（站内推送）
   */
  function startPolling(interval = 30000) {
    stopPolling()
    fetchUnreadCount()
    timer = setInterval(async () => {
      const prev = unreadCount.value
      await fetchUnreadCount()
      if (unreadCount.value > prev && prev !== 0) {
        try {
          const { showToast } = await import('vant')
          showToast(`您有 ${unreadCount.value} 条未读消息`)
        } catch (e) {}
      }
    }, interval)
  }

  function stopPolling() {
    if (timer) {
      clearInterval(timer)
      timer = null
    }
  }

  async function markAllRead() {
    try {
      const res = await markAllReadApi()
      if (res.code === 200) {
        unreadCount.value = 0
      }
    } catch (error) {
      console.error('全部已读失败:', error)
    }
  }

  /**
   * 减少未读计数（单条已读时调用）
   */
  function decrementUnread() {
    if (unreadCount.value > 0) {
      unreadCount.value -= 1
    }
  }

  /**
   * 重置
   */
  function reset() {
    unreadCount.value = 0
  }

  return {
    unreadCount,
    fetchUnreadCount,
    markAllRead,
    startPolling,
    stopPolling,
    decrementUnread,
    reset
  }
})
