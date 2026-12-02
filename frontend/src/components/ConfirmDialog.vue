<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'

const props = defineProps<{
  open: boolean
  title: string
  message: string
  confirmLabel: string
  cancelLabel?: string
}>()

const emit = defineEmits<{
  confirm: []
  cancel: []
}>()

const primaryButton = ref<HTMLButtonElement | null>(null)

watch(() => props.open, async open => {
  if (open) {
    await nextTick()
    primaryButton.value?.focus()
  }
})

function onKeydown(event: KeyboardEvent): void {
  if (event.key === 'Escape') {
    emit('cancel')
  }
}
</script>

<template>
  <div v-if="open" class="dialog-backdrop" @click.self="emit('cancel')" @keydown="onKeydown">
    <section class="dialog-card" role="dialog" aria-modal="true" :aria-labelledby="'dialog-title'">
      <p class="eyebrow">当前计划仍在进行</p>
      <h2 id="dialog-title">{{ title }}</h2>
      <p class="muted">{{ message }}</p>
      <div class="dialog-actions">
        <button class="button button--quiet" type="button" @click="emit('cancel')">
          {{ cancelLabel || '留在当前任务' }}
        </button>
        <button ref="primaryButton" class="button button--primary" type="button" @click="emit('confirm')">
          {{ confirmLabel }}
        </button>
      </div>
    </section>
  </div>
</template>
