<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()

async function signOut(): Promise<void> {
  await auth.logout()
  await router.replace({ name: 'login' })
}
</script>

<template>
  <header class="topbar">
    <RouterLink class="brand" to="/" aria-label="Moment 首页">
      <span class="brand-mark" aria-hidden="true"></span>
      <span>Moment</span>
    </RouterLink>
    <div class="desktop-nav">
      <RouterLink to="/tasks">全部任务</RouterLink>
      <button class="text-button" type="button" @click="signOut">退出</button>
    </div>
  </header>

  <nav class="bottom-nav" aria-label="主导航">
    <RouterLink to="/">
      <span aria-hidden="true">◉</span>
      此刻
    </RouterLink>
    <RouterLink to="/tasks">
      <span aria-hidden="true">≡</span>
      任务
    </RouterLink>
    <button type="button" @click="signOut">
      <span aria-hidden="true">↪</span>
      退出
    </button>
  </nav>
</template>
