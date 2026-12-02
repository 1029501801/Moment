<script setup lang="ts">
import { onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppNav from './components/AppNav.vue'
import { useAuthStore } from './stores/auth'
import { useTaskStore } from './stores/tasks'

const auth = useAuthStore()
const tasks = useTaskStore()
const route = useRoute()
const router = useRouter()

function handleUnauthorized(): void {
  auth.clear()
  void router.replace({ name: 'login' })
}

onMounted(() => {
  window.addEventListener('moment:unauthorized', handleUnauthorized)
  window.addEventListener('online', tasks.setOnlineState)
  window.addEventListener('offline', tasks.setOnlineState)
})

onBeforeUnmount(() => {
  window.removeEventListener('moment:unauthorized', handleUnauthorized)
  window.removeEventListener('online', tasks.setOnlineState)
  window.removeEventListener('offline', tasks.setOnlineState)
  tasks.stopRefreshLoop()
})
</script>

<template>
  <div class="app-shell">
    <AppNav v-if="auth.isAuthenticated && route.name !== 'login'" />
    <div v-if="tasks.offline" class="offline-banner" role="status">
      当前处于离线状态。你可以查看最近数据，重新联网后再保存修改。
    </div>
    <main :class="['app-main', { 'app-main--with-nav': auth.isAuthenticated && route.name !== 'login' }]">
      <RouterView />
    </main>
  </div>
</template>
