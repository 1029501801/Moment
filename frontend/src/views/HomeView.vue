<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import TaskCard from '../components/TaskCard.vue'
import { useAuthStore } from '../stores/auth'
import { useTaskStore } from '../stores/tasks'
import { enablePush, pushIsSupported } from '../utils/push'

const auth = useAuthStore()
const taskStore = useTaskStore()
const router = useRouter()
const showLeaveDialog = ref(false)
const completing = ref(false)
const feedback = ref('')
const actionError = ref('')
const pushBusy = ref(false)

const timezone = computed(() => auth.user?.timezone || 'Asia/Shanghai')
const hasDashboard = computed(() => taskStore.dashboard !== null)

onMounted(async () => {
  if (!taskStore.dashboard) {
    await taskStore.loadDashboard()
  }
  taskStore.connectLiveSync()
  taskStore.startRefreshLoop()
  document.addEventListener('visibilitychange', refreshWhenVisible)
})

onBeforeUnmount(() => {
  document.removeEventListener('visibilitychange', refreshWhenVisible)
})

function refreshWhenVisible(): void {
  if (document.visibilityState === 'visible') {
    void taskStore.loadDashboard()
  }
}

async function completeCurrent(): Promise<void> {
  if (!taskStore.currentTask) {
    return
  }
  completing.value = true
  actionError.value = ''
  feedback.value = ''
  try {
    await taskStore.completeTask(taskStore.currentTask)
    feedback.value = '已完成，接下来按当前状态重新安排。'
  } catch (cause) {
    actionError.value = cause instanceof Error ? cause.message : '完成失败，请稍后重试'
  } finally {
    completing.value = false
  }
}

function requestRoaming(): void {
  if (taskStore.isLocked) {
    showLeaveDialog.value = true
    return
  }
  void router.push({ name: 'roam' })
}

function continueRoaming(): void {
  showLeaveDialog.value = false
  void router.push({ name: 'roam' })
}

async function turnOnPush(): Promise<void> {
  pushBusy.value = true
  actionError.value = ''
  try {
    const result = await enablePush()
    if (result === 'enabled') {
      feedback.value = '提醒已在一台设备上开启。'
    } else if (result === 'denied') {
      actionError.value = '通知权限未开启。你仍可在应用内看到正确的当前任务。'
    } else {
      actionError.value = '当前浏览器不支持系统推送。'
    }
  } catch (cause) {
    actionError.value = cause instanceof Error ? cause.message : '提醒开启失败'
  } finally {
    pushBusy.value = false
  }
}
</script>

<template>
  <section aria-labelledby="home-title">
    <div class="home-header">
      <div>
        <p class="eyebrow">此刻</p>
        <p class="home-intro">
          {{ taskStore.isLocked ? '先做这一件。' : '现在，做一件事。' }}
        </p>
      </div>
      <button
        v-if="pushIsSupported()"
        class="text-button"
        type="button"
        :disabled="pushBusy"
        @click="turnOnPush"
      >
        {{ pushBusy ? '设置中…' : '开启提醒' }}
      </button>
    </div>

    <div v-if="taskStore.loading && !hasDashboard" class="skeleton" aria-label="正在加载">
      <h1 id="home-title" class="visually-hidden">正在加载当前安排</h1>
    </div>

    <TaskCard
      v-else-if="taskStore.currentTask"
      :task="taskStore.currentTask"
      :timezone="timezone"
      :locked="taskStore.isLocked"
      @complete="completeCurrent"
      @edit="router.push({ name: 'task-edit', params: { id: taskStore.currentTask.id } })"
    />

    <div v-else-if="taskStore.error" class="error-state" role="alert">
      <h1 id="home-title">暂时没有拿到当前安排</h1>
      <p class="muted">{{ taskStore.error }}</p>
      <button class="button button--quiet" type="button" @click="taskStore.loadDashboard">
        再试一次
      </button>
    </div>

    <div v-else class="empty-state" role="status">
      <p class="eyebrow">留白</p>
      <h1 id="home-title">现在没有必须推进的任务。</h1>
      <p class="muted">记录一件想到的事，或者从漫游任务里找一个低压力入口。</p>
    </div>

    <p v-if="completing" class="inline-success" role="status">正在完成…</p>
    <p v-if="feedback" class="inline-success" role="status">{{ feedback }}</p>
    <p v-if="actionError" class="inline-error" role="alert">{{ actionError }}</p>

    <div class="home-actions">
      <RouterLink class="button button--primary" :to="{ name: 'task-new' }">＋ 记录一件事</RouterLink>
      <button class="button button--quiet" type="button" :disabled="taskStore.loading" @click="requestRoaming">
        随机漫游
        <span v-if="taskStore.dashboard?.roamingCandidateCount" class="muted">
          · {{ taskStore.dashboard.roamingCandidateCount }}
        </span>
      </button>
    </div>

    <ConfirmDialog
      :open="showLeaveDialog"
      title="暂时离开这段计划？"
      message="当前任务仍会保留，也不会被标记完成。漫游结果只在这个临时页面中出现。"
      confirm-label="看一下漫游任务"
      cancel-label="继续当前任务"
      @cancel="showLeaveDialog = false"
      @confirm="continueRoaming"
    />
  </section>
</template>
