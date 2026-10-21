<template>
  <div id="app">
    <AppHeader v-if="showLayout" />
    <main class="app-main" :class="{ 'full-page': !showLayout }">
      <router-view />
    </main>
    <AppFooter v-if="showLayout" />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppHeader from '@/components/AppHeader.vue'
import AppFooter from '@/components/AppFooter.vue'

const route = useRoute()

// 登录、注册、404 页面不显示头部和底部
const showLayout = computed(() => {
  const hideLayoutRoutes = ['Login', 'Register', 'NotFound']
  return !hideLayoutRoutes.includes(route.name)
})
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

#app {
  width: 100%;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--fx-bg);
}

.app-main {
  flex: 1;
}

.app-main.full-page {
  min-height: 100vh;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  color: var(--fx-ink);
  background: var(--fx-bg);
}

a {
  text-decoration: none;
  color: inherit;
}
</style>
