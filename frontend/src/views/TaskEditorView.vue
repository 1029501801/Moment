<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, ApiError } from '../api/client'
import { useAuthStore } from '../stores/auth'
import { useTaskStore } from '../stores/tasks'
import type { TaskPayload, TaskType } from '../types'
import { instantToLocalInput, localInputToInstant } from '../utils/date'
import { clearDraft, loadDraft, saveDraft } from '../utils/draft'

interface EditorForm {
  title: string
  type: TaskType
  deadlineAt: string
  scheduledStartAt: string
  scheduledEndAt: string
  estimatedDurationMin: number | ''
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const taskStore = useTaskStore()
const titleInput = ref<HTMLInputElement | null>(null)
const loading = ref(true)
const error = ref('')
const version = ref(0)
const hydrated = ref(false)
let draftTimer: number | null = null

const editing = computed(() => typeof route.params.id === 'string')
const draftKey = computed(() => editing.value ? `task-${route.params.id}` : 'task-new')
const timezone = computed(() => auth.user?.timezone || 'Asia/Shanghai')

const form = reactive<EditorForm>({
  title: '',
  type: route.query.type === 'ROAMING' ? 'ROAMING' : 'NORMAL',
  deadlineAt: '',
  scheduledStartAt: '',
  scheduledEndAt: '',
  estimatedDurationMin: ''
})

onMounted(async () => {
  try {
    if (editing.value) {
      const task = await api.task(String(route.params.id))
      form.title = task.title
      form.type = task.type
      form.deadlineAt = task.deadlineAt ? instantToLocalInput(task.deadlineAt, timezone.value) : ''
      form.scheduledStartAt = task.scheduledStartAt
        ? instantToLocalInput(task.scheduledStartAt, timezone.value)
        : ''
      form.scheduledEndAt = task.scheduledEndAt
        ? instantToLocalInput(task.scheduledEndAt, timezone.value)
        : ''
      form.estimatedDurationMin = task.estimatedDurationMin ?? ''
      version.value = task.version
    } else {
      const draft = await loadDraft<EditorForm>(draftKey.value)
      if (draft) {
        Object.assign(form, draft)
      }
    }
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '无法加载任务'
  } finally {
    loading.value = false
    hydrated.value = true
    await nextTick()
    titleInput.value?.focus()
  }
})

watch(form, () => {
  if (!hydrated.value) {
    return
  }
  if (draftTimer !== null) {
    window.clearTimeout(draftTimer)
  }
  draftTimer = window.setTimeout(() => {
    void saveDraft(draftKey.value, { ...form })
  }, 250)
})

watch(() => form.type, type => {
  if (type === 'ROAMING') {
    form.deadlineAt = ''
  }
})

onBeforeUnmount(() => {
  if (draftTimer !== null) {
    window.clearTimeout(draftTimer)
  }
})

function buildPayload(): TaskPayload | null {
  error.value = ''
  if (!form.title.trim()) {
    error.value = '先写下任务名称。'
    return null
  }
  if ((form.scheduledStartAt && !form.scheduledEndAt)
      || (!form.scheduledStartAt && form.scheduledEndAt)) {
    error.value = '执行时段需要同时填写开始和结束时间。'
    return null
  }
  if (form.scheduledStartAt && form.scheduledEndAt
      && form.scheduledEndAt <= form.scheduledStartAt) {
    error.value = '结束时间必须晚于开始时间，且首版不能跨午夜。'
    return null
  }

  return {
    title: form.title.trim(),
    type: form.type,
    deadlineAt: form.type !== 'ROAMING' && form.deadlineAt
      ? localInputToInstant(form.deadlineAt, timezone.value)
      : null,
    scheduledStartAt: form.scheduledStartAt
      ? localInputToInstant(form.scheduledStartAt, timezone.value)
      : null,
    scheduledEndAt: form.scheduledEndAt
      ? localInputToInstant(form.scheduledEndAt, timezone.value)
      : null,
    estimatedDurationMin: form.estimatedDurationMin === ''
      ? null
      : Number(form.estimatedDurationMin)
  }
}

async function save(): Promise<void> {
  const payload = buildPayload()
  if (!payload) {
    return
  }
  try {
    if (editing.value) {
      await taskStore.updateTask(String(route.params.id), {
        ...payload,
        version: version.value
      })
    } else {
      await taskStore.createTask(payload)
    }
    await clearDraft(draftKey.value)
    await router.replace({ name: 'home' })
  } catch (cause) {
    if (cause instanceof ApiError && cause.message) {
      error.value = cause.message
      return
    }
    error.value = '保存失败，草稿仍保留在本机。'
  }
}
</script>

<template>
  <section class="editor-page" aria-labelledby="editor-title">
    <div class="page-header">
      <div>
        <p class="eyebrow">{{ editing ? '编辑任务' : '记录一件事' }}</p>
        <h1 id="editor-title" class="editor-title">
          {{ editing ? '调整安排。' : '先写下来。' }}
        </h1>
      </div>
      <RouterLink class="quiet-link" to="/">返回</RouterLink>
    </div>

    <div v-if="loading" class="skeleton" aria-label="正在加载任务"></div>

    <form v-else @submit.prevent="save">
      <div class="form-grid">
        <div class="field">
          <label for="task-title">任务名称</label>
          <input
            id="task-title"
            ref="titleInput"
            v-model="form.title"
            class="input"
            maxlength="200"
            placeholder="例如：写完实验报告的第一节"
            required
          />
          <small>名称是唯一必填内容，其他安排都可以稍后补充。</small>
        </div>

        <div class="field">
          <span class="field-label">任务类型</span>
          <div class="segmented" role="group" aria-label="任务类型">
            <button type="button" :aria-pressed="form.type === 'NORMAL'" @click="form.type = 'NORMAL'">
              普通任务
            </button>
            <button type="button" :aria-pressed="form.type === 'ROAMING'" @click="form.type = 'ROAMING'">
              漫游任务
            </button>
          </div>
          <small v-if="form.type === 'ROAMING'">
            漫游任务没有截止时间，可进入随机入口，也可以设置一次执行时段。
          </small>
        </div>

        <div v-if="form.type === 'NORMAL'" class="field">
          <label for="deadline">截止时间（可选）</label>
          <input id="deadline" v-model="form.deadlineAt" class="input" type="datetime-local" />
          <small>超过这个时间只会温和提示，不会清空任务或强迫完成。</small>
        </div>

        <div class="field">
          <span class="field-label">安排执行时段（可选）</span>
          <div class="form-row">
            <div class="field">
              <label for="schedule-start">开始</label>
              <input id="schedule-start" v-model="form.scheduledStartAt" class="input" type="datetime-local" />
            </div>
            <div class="field">
              <label for="schedule-end">结束</label>
              <input id="schedule-end" v-model="form.scheduledEndAt" class="input" type="datetime-local" />
            </div>
          </div>
          <small>时段内首页会聚焦这项任务，但允许你在确认后暂时离开。首版不支持跨午夜和重叠时段。</small>
        </div>

        <div class="field">
          <label for="duration">预估耗时（可选）</label>
          <input
            id="duration"
            v-model.number="form.estimatedDurationMin"
            class="input"
            type="number"
            min="1"
            max="1440"
            inputmode="numeric"
            placeholder="分钟"
          />
        </div>

        <p v-if="error" class="inline-error" role="alert">{{ error }}</p>
      </div>

      <div class="form-actions">
        <RouterLink class="button button--quiet" to="/">取消</RouterLink>
        <button class="button button--primary" type="submit" :disabled="taskStore.saving">
          {{ taskStore.saving ? '保存中…' : '保存任务' }}
        </button>
      </div>
    </form>
  </section>
</template>
