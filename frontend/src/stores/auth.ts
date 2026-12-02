import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { api } from '../api/client'
import type { AuthUser } from '../types'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<AuthUser | null>(null)
  const initialized = ref(false)
  const busy = ref(false)
  const error = ref('')
  const isAuthenticated = computed(() => user.value !== null)

  async function load(): Promise<boolean> {
    busy.value = true
    error.value = ''
    try {
      user.value = await api.me()
      return true
    } catch {
      user.value = null
      return false
    } finally {
      busy.value = false
      initialized.value = true
    }
  }

  async function login(email: string, password: string): Promise<void> {
    busy.value = true
    error.value = ''
    try {
      user.value = await api.login(email.trim(), password)
    } catch (cause) {
      error.value = cause instanceof Error ? cause.message : '登录失败'
      throw cause
    } finally {
      busy.value = false
    }
  }

  async function logout(): Promise<void> {
    try {
      await api.logout()
    } finally {
      user.value = null
      initialized.value = true
    }
  }

  function clear(): void {
    user.value = null
  }

  return {
    user,
    initialized,
    busy,
    error,
    isAuthenticated,
    load,
    login,
    logout,
    clear
  }
})
