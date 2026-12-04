<script setup lang="ts">
import { computed } from 'vue'
import type { Task } from '../types'
import { formatLocalDateTime, formatTime } from '../utils/date'

const props = defineProps<{
  task: Task
  timezone: string
  locked?: boolean
}>()

defineEmits<{
  complete: []
  edit: []
}>()

const scheduleLabel = computed(() => {
  if (!props.task.scheduledStartAt || !props.task.scheduledEndAt) {
    return ''
  }
  return `${formatTime(props.task.scheduledStartAt, props.timezone)} – ${formatTime(props.task.scheduledEndAt, props.timezone)}`
})

const deadlineLabel = computed(() => props.task.deadlineAt
  ? formatLocalDateTime(props.task.deadlineAt, props.timezone)
  : '')
</script>

<template>
  <article :class="['task-card', { 'task-card--locked': locked }]">
    <div class="task-card-kicker">
      <span v-if="locked">当前计划</span>
      <span v-else-if="task.overdue">已超过计划时间</span>
      <span v-else>现在可以做</span>
      <span v-if="scheduleLabel">· {{ scheduleLabel }}</span>
    </div>
    <h1 id="home-title">{{ task.title }}</h1>
    <div class="task-meta">
      <span v-if="task.type === 'ROAMING'">漫游任务</span>
      <span v-if="deadlineLabel">{{ task.overdue ? '原计划' : '截止' }} {{ deadlineLabel }}</span>
      <span v-if="task.estimatedDurationMin">预估 {{ task.estimatedDurationMin }} 分钟</span>
    </div>
    <div class="task-actions">
      <button class="button button--primary" type="button" @click="$emit('complete')">完成</button>
      <button class="button button--quiet" type="button" @click="$emit('edit')">编辑</button>
    </div>
  </article>
</template>
