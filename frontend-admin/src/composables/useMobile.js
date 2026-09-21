import { ref, onMounted, onBeforeUnmount } from 'vue'

// 共享移动端断点判断：<768px 视为手机
export function useMobile() {
  const isMobile = ref(false)
  function check() {
    isMobile.value = window.matchMedia('(max-width: 768px)').matches
  }
  onMounted(() => {
    check()
    window.addEventListener('resize', check)
  })
  onBeforeUnmount(() => window.removeEventListener('resize', check))
  return { isMobile }
}