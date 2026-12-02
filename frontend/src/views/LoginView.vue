<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const email = ref('')
const password = ref('')
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

async function submit(): Promise<void> {
  try {
    await auth.login(email.value, password.value)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    await router.replace(redirect)
  } catch {
    // The auth store exposes a user-facing error message.
  }
}
</script>

<template>
  <div class="login-shell">
    <section class="login-card" aria-labelledby="login-title">
      <p class="eyebrow">Moment</p>
      <h1 id="login-title">只面对此刻的一件事。</h1>
      <p class="muted">任务留在后台，当前行动放在前台。</p>

      <form @submit.prevent="submit">
        <div class="field">
          <label for="email">邮箱</label>
          <input
            id="email"
            v-model="email"
            class="input"
            type="email"
            autocomplete="username"
            required
          />
        </div>
        <div class="field">
          <label for="password">密码</label>
          <input
            id="password"
            v-model="password"
            class="input"
            type="password"
            autocomplete="current-password"
            required
          />
        </div>
        <p v-if="auth.error" class="inline-error" role="alert">{{ auth.error }}</p>
        <button class="button button--primary" type="submit" :disabled="auth.busy">
          {{ auth.busy ? '正在登录…' : '进入 Moment' }}
        </button>
      </form>
    </section>
  </div>
</template>
