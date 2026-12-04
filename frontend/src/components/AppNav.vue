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
    <div class="topbar-inner">
      <RouterLink class="brand" to="/" aria-label="Moment 首页">
        <span class="brand-mark" aria-hidden="true"></span>
        <span>Moment</span>
      </RouterLink>
      <div class="desktop-nav">
        <RouterLink to="/tasks">全部任务</RouterLink>
        <button class="text-button" type="button" @click="signOut">退出</button>
      </div>
    </div>
  </header>

  <nav class="bottom-nav" aria-label="主导航">
    <RouterLink to="/">
      <svg class="nav-icon" viewBox="0 0 24 24" aria-hidden="true">
        <path d="m3 10 9-7 9 7v9a2 2 0 0 1-2 2h-4v-7H9v7H5a2 2 0 0 1-2-2z" />
      </svg>
      此刻
    </RouterLink>
    <RouterLink to="/tasks">
      <svg class="nav-icon" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M9 6h11M9 12h11M9 18h11" />
        <path d="m3 6 1 1 2-2M3 12l1 1 2-2M3 18l1 1 2-2" />
      </svg>
      任务
    </RouterLink>
    <button type="button" @click="signOut">
      <svg class="nav-icon" viewBox="0 0 24 24" aria-hidden="true">
        <path d="m10 17 5-5-5-5M15 12H3" />
        <path d="M14 3h5a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-5" />
      </svg>
      退出
    </button>
  </nav>
</template>
