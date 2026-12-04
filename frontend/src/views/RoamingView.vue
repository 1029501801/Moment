<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTaskStore } from '../stores/tasks'

const taskStore = useTaskStore()
const router = useRouter()
const error = ref('')
const drawing = ref(false)
const completing = ref(false)

onMounted(async () => {
  if (!taskStore.roamingTask) {
    await draw()
  }
})

async function draw(): Promise<void> {
  drawing.value = true
  error.value = ''
  try {
    await taskStore.drawRoaming()
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '暂时无法抽取漫游任务'
  } finally {
    drawing.value = false
  }
}

async function complete(): Promise<void> {
  if (!taskStore.roamingTask) {
    return
  }
  completing.value = true
  error.value = ''
  try {
    await taskStore.completeTask(taskStore.roamingTask)
    await router.push({ name: 'home' })
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '完成失败'
  } finally {
    completing.value = false
  }
}
</script>

<template>
  <section class="roaming-page" aria-labelledby="roaming-title">
    <div class="page-header">
      <div>
        <p class="eyebrow">随机漫游</p>
        <h1 id="roaming-title">换一个不紧急的入口。</h1>
      </div>
      <RouterLink class="quiet-link" to="/">返回</RouterLink>
    </div>

    <div v-if="drawing" class="skeleton" aria-label="正在抽取"></div>

    <div v-else-if="taskStore.roamingTask" class="roaming-panel">
      <p class="muted">不必比较，只决定要不要从这里开始。</p>
      <h2>{{ taskStore.roamingTask.title }}</h2>
      <p v-if="taskStore.roamingTask.estimatedDurationMin" class="muted">
        预估 {{ taskStore.roamingTask.estimatedDurationMin }} 分钟
      </p>
      <div class="task-actions">
        <button class="button button--primary" type="button" :disabled="completing" @click="complete">
          完成
        </button>
        <button class="button button--quiet" type="button" :disabled="drawing" @click="draw">
          换一个
        </button>
        <RouterLink class="button button--quiet" to="/">返回当前</RouterLink>
      </div>
    </div>

    <div v-else class="empty-state" role="status">
      <h2>没有可漫游的任务。</h2>
      <p class="muted">创建一项不带截止时间的漫游任务，它才会进入随机池。</p>
      <RouterLink class="button button--primary" :to="{ name: 'task-new', query: { type: 'ROAMING' } }">
        创建漫游任务
      </RouterLink>
    </div>

    <p v-if="error" class="inline-error" role="alert">{{ error }}</p>
  </section>
</template>
