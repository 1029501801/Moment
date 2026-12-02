import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { api } from '../api/client'
import type { Dashboard, Task, TaskPayload, TaskStatus, UpdateTaskPayload } from '../types'

const DASHBOARD_CACHE_KEY = 'moment.dashboard.v1'

function cachedDashboard(): Dashboard | null {
  try {
    const raw = localStorage.getItem(DASHBOARD_CACHE_KEY)
    return raw ? JSON.parse(raw) as Dashboard : null
  } catch {
    return null
  }
}

export const useTaskStore = defineStore('tasks', () => {
  const dashboard = ref<Dashboard | null>(cachedDashboard())
  const tasks = ref<Task[]>([])
  const loading = ref(false)
  const saving = ref(false)
  const error = ref('')
  const offline = ref(!navigator.onLine)
  const roamingTask = ref<Task | null>(null)
  let eventSource: EventSource | null = null
  let refreshTimer: number | null = null

  const currentTask = computed(() => dashboard.value?.currentTask ?? null)
  const isLocked = computed(() => dashboard.value?.mode === 'LOCKED')

  async function loadDashboard(): Promise<void> {
    loading.value = true
    error.value = ''
    try {
      dashboard.value = await api.dashboard()
      localStorage.setItem(DASHBOARD_CACHE_KEY, JSON.stringify(dashboard.value))
      offline.value = false
    } catch (cause) {
      offline.value = !navigator.onLine
      if (!dashboard.value) {
        error.value = cause instanceof Error ? cause.message : '暂时无法加载'
      }
    } finally {
      loading.value = false
    }
  }

  async function loadTasks(status?: TaskStatus): Promise<void> {
    loading.value = true
    error.value = ''
    try {
      tasks.value = await api.tasks(status)
    } catch (cause) {
      error.value = cause instanceof Error ? cause.message : '暂时无法加载任务'
    } finally {
      loading.value = false
    }
  }

  async function createTask(payload: TaskPayload): Promise<Task> {
    saving.value = true
    try {
      const created = await api.createTask(payload)
      await loadDashboard()
      return created
    } finally {
      saving.value = false
    }
  }

  async function updateTask(id: string, payload: UpdateTaskPayload): Promise<Task> {
    saving.value = true
    try {
      const updated = await api.updateTask(id, payload)
      await loadDashboard()
      return updated
    } finally {
      saving.value = false
    }
  }

  async function completeTask(task: Task): Promise<void> {
    await api.completeTask(task.id, task.version)
    if (roamingTask.value?.id === task.id) {
      roamingTask.value = null
    }
    await loadDashboard()
  }

  async function archiveTask(task: Task): Promise<void> {
    await api.archiveTask(task.id, task.version)
    await Promise.all([loadDashboard(), loadTasks('PENDING')])
  }

  async function restoreTask(task: Task): Promise<void> {
    await api.restoreTask(task.id, task.version)
    await Promise.all([loadDashboard(), loadTasks('ARCHIVED')])
  }

  async function drawRoaming(): Promise<Task | null> {
    loading.value = true
    try {
      roamingTask.value = await api.drawRoaming()
      return roamingTask.value
    } catch (cause) {
      if (cause && typeof cause === 'object' && 'status' in cause && cause.status === 204) {
        roamingTask.value = null
        return null
      }
      throw cause
    } finally {
      loading.value = false
    }
  }

  function connectLiveSync(): void {
    if (eventSource) {
      return
    }
    eventSource = new EventSource('/api/events')
    eventSource.addEventListener('revision', event => {
      const incoming = Number((event as MessageEvent).data)
      if (!Number.isNaN(incoming)
          && (!dashboard.value || incoming > dashboard.value.revision)) {
        void loadDashboard()
      }
    })
    eventSource.onerror = () => {
      eventSource?.close()
      eventSource = null
      window.setTimeout(connectLiveSync, 5000)
    }
  }

  function startRefreshLoop(): void {
    stopRefreshLoop()
    refreshTimer = window.setInterval(() => {
      if (document.visibilityState === 'visible' && navigator.onLine) {
        void loadDashboard()
      }
    }, 30_000)
  }

  function stopRefreshLoop(): void {
    if (refreshTimer !== null) {
      window.clearInterval(refreshTimer)
      refreshTimer = null
    }
  }

  function setOnlineState(): void {
    offline.value = !navigator.onLine
    if (navigator.onLine) {
      void loadDashboard()
    }
  }

  return {
    dashboard,
    tasks,
    currentTask,
    isLocked,
    roamingTask,
    loading,
    saving,
    error,
    offline,
    loadDashboard,
    loadTasks,
    createTask,
    updateTask,
    completeTask,
    archiveTask,
    restoreTask,
    drawRoaming,
    connectLiveSync,
    startRefreshLoop,
    stopRefreshLoop,
    setOnlineState
  }
})
