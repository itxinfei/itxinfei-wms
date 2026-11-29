<template>
  <div class="stage-filter">
    <span class="stage-filter-label">阶段</span>
    <button type="button" class="stage-chip" :class="{ active: modelValue === '' }" @click="select('')">
      全部 <b>{{ allCount }}</b>
    </button>
    <button
      v-for="item in options"
      :key="item.value"
      type="button"
      class="stage-chip"
      :class="{ active: modelValue === item.value }"
      @click="select(item.value)"
    >
      {{ item.label }} <b>{{ counts[item.value] || 0 }}</b>
    </button>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

type StageOption = { label: string; value: number | string }

const props = defineProps<{
  modelValue: number | string
  options: StageOption[]
  counts: Record<string, number>
  total?: number
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: number | string): void
  (e: 'change', value: number | string): void
}>()

const allCount = computed(() => {
  const sum = Object.values(props.counts || {}).reduce((acc, count) => acc + Number(count || 0), 0)
  return sum || props.total || 0
})

function select(value: number | string) {
  const next = props.modelValue === value ? '' : value
  emit('update:modelValue', next)
  emit('change', next)
}
</script>

<style scoped>
.stage-filter {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-1);
  padding-top: var(--space-2);
}

.stage-filter-label {
  margin-right: var(--space-1);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.stage-chip {
  min-height: var(--space-5);
  padding: 0 var(--space-2);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  background: var(--wms-panel);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
  cursor: pointer;
}

.stage-chip:hover {
  border-color: var(--wms-border-strong);
  color: var(--wms-text);
}

.stage-chip.active {
  border-color: var(--wms-primary);
  background: var(--wms-primary-light);
  color: var(--wms-primary);
}

.stage-chip b {
  margin-left: var(--space-1);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
</style>
