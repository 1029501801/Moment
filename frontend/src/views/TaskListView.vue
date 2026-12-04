<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useTaskStore } from '../stores/tasks'
import type { Task, TaskStatus } from '../types'
import { formatLocalDateTime, formatTime } from '../utils/date'
import { enablePush, pushIsSupported } from '../utils/push'

const taskStore = useTaskStore()
const auth = useAuthStore()
const router = useRouter()
const activeStatus = ref<TaskStatus>('PENDING')
const actionError = ref('')
const feedback = ref('')
const pushBusy = ref(false)

const timezone = computed(() => auth.user?.timezone || 'Asia/Shanghai')
const tabs: Array<{ value: TaskStatus; label: string }> = [
  { value: 'PENDING', label: '待完成' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'ARCHIVED', label: '已归档' }
]

onMounted(() => taskStore.loadTasks(activeStatus.value))

async function selectTab(status: TaskStatus): Promise<void> {
  activeStatus.value = status
  await taskStore.loadTasks(status)
}

function taskDetail(task: Task): string {
  if (task.scheduledStartAt && task.scheduledEndAt) {
    return `${formatTime(task.scheduledStartAt, timezone.value)} – ${formatTime(task.scheduledEndAt, timezone.value)}`
  }
  if (task.deadlineAt) {
    return `截止 ${formatLocalDateTime(task.deadlineAt, timezone.value)}`
  }
  return task.type === 'ROAMING' ? '漫游任务' : '无期限'
}

async function complete(task: Task): Promise<void> {
  actionError.value = ''
  try {
    await taskStore.completeTask(task)
    await taskStore.loadTasks(activeStatus.value)
    feedback.value = '任务已完成。'
  } catch (cause) {
    actionError.value = cause instanceof Error ? cause.message : '操作失败'
  }
}

async function archive(task: Task): Promise<void> {
  actionError.value = ''
  try {
    await taskStore.archiveTask(task)
    await taskStore.loadTasks(activeStatus.value)
    feedback.value = '任务已归档。'
  } catch (cause) {
    actionError.value = cause instanceof Error ? cause.message : '操作失败'
  }
}

async function restore(task: Task): Promise<void> {
  actionError.value = ''
  try {
    await taskStore.restoreTask(task)
    await taskStore.loadTasks(activeStatus.value)
    feedback.value = '任务已恢复。'
  } catch (cause) {
    actionError.value = cause instanceof Error ? cause.message : '操作失败'
  }
}

async function turnOnPush(): Promise<void> {
  pushBusy.value = true
  actionError.value = ''
  try {
    const result = await enablePush()
    feedback.value = result === 'enabled'
      ? '提醒已开启。'
      : result === 'denied'
        ? '通知权限未开启。'
        : '当前浏览器不支持系统推送。'
  } catch (cause) {
    actionError.value = cause instanceof Error ? cause.message : '提醒开启失败'
  } finally {
    pushBusy.value = false
  }
}
</script>

<template>
  <section class="task-list-page" aria-labelledby="tasks-title">
    <div class="page-header">
      <div>
        <p class="eyebrow">后台</p>
        <h1 id="tasks-title">所有任务</h1>
      </div>
      <RouterLink class="button button--primary" :to="{ name: 'task-new' }">＋ 新任务</RouterLink>
    </div>

    <div class="list-tabs" role="group" aria-label="任务状态">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        type="button"
        :aria-pressed="activeStatus === tab.value"
        @click="selectTab(tab.value)"
      >
        {{ tab.label }}
      </button>
    </div>

    <p v-if="feedback" class="inline-success" role="status">{{ feedback }}</p>
    <p v-if="actionError || taskStore.error" class="inline-error" role="alert">
      {{ actionError || taskStore.error }}
    </p>

    <div v-if="taskStore.loading" class="skeleton" aria-label="正在加载任务"></div>

    <div v-else-if="taskStore.tasks.length === 0" class="empty-state" role="status">
      <h2>这里还是空的。</h2>
      <p class="muted">任务只需要一个名字，之后再做时间安排。</p>
    </div>

    <ul v-else class="list-panel task-list" role="list">
      <li v-for="task in taskStore.tasks" :key="task.id" class="task-row">
        <div>
          <h2>{{ task.title }}</h2>
          <p>{{ taskDetail(task) }}<span v-if="task.overdue"> · 已超过计划时间</span></p>
        </div>
        <div class="inline-actions">
          <button
            v-if="task.status === 'PENDING'"
            class="text-button"
            type="button"
            @click="complete(task)"
          >
            完成
          </button>
          <button
            v-if="task.status === 'PENDING'"
            class="text-button"
            type="button"
            @click="router.push({ name: 'task-edit', params: { id: task.id } })"
          >
            编辑
          </button>
          <button
            v-if="task.status === 'PENDING'"
            class="text-button"
            type="button"
            @click="archive(task)"
          >
            归档
          </button>
          <button
            v-if="task.status === 'ARCHIVED'"
            class="text-button"
            type="button"
            @click="restore(task)"
          >
            恢复
          </button>
        </div>
      </li>
    </ul>

    <div v-if="pushIsSupported()" class="inline-actions push-settings">
      <button class="button button--quiet" type="button" :disabled="pushBusy" @click="turnOnPush">
        {{ pushBusy ? '正在设置…' : '在这台设备开启时段提醒' }}
      </button>
    </div>
  </section>
</template>
