<template>
  <div class="stage-bar">
    <div v-if="canceled" class="stage-canceled">当前单据已取消</div>
    <el-steps :active="canceled ? 0 : activeIndex + 1" finish-status="success" align-center>
      <el-step
        v-for="(stage, index) in stages"
        :key="`${index}-${stage.label}`"
        :title="stage.label"
        :description="timeText(stage, index)"
      />
    </el-steps>
    <p v-if="nextAction" class="stage-next">下一步：{{ nextAction }}</p>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  stages: Array<{ label: string; time?: string | null }>
  activeIndex: number
  canceled?: boolean
  nextAction?: string
}>()

function timeText(stage: { time?: string | null }, index: number) {
  if (stage.time) {
    return String(stage.time).replace('T', ' ').slice(0, 16)
  }
  return index <= 0 ? '已创建' : '待开始'
}
</script>

<style scoped>
.stage-bar {
  padding: var(--space-3) 0 var(--space-2);
  border-bottom: 1px solid var(--wms-border);
}

.stage-canceled {
  margin-bottom: var(--space-2);
  padding: var(--space-1) var(--space-2);
  border-left: 2px solid var(--wms-danger);
  background: var(--wms-panel-alt);
  color: var(--wms-danger-strong);
  font-size: var(--font-12);
}

.stage-next {
  margin: var(--space-2) 0 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}
</style>
