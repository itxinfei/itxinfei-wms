<template>
  <div class="not-found">
    <p class="code">404</p>
    <p class="wms-muted">页面不存在或已被移除</p>
    <el-button type="primary" @click="$router.push('/')">返回工作台</el-button>
  </div>
</template>

<script setup lang="ts">
defineOptions({ name: 'NotFound' })
</script>

<style scoped>
.not-found {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
}

.code {
  font-size: 48px;
  font-weight: 600;
  margin: 0;
  color: var(--wms-primary);
}
</style>
