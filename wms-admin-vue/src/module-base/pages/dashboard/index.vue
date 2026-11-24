<template>
  <div class="wms-page">
    <div class="wms-panel welcome">
      <div>
        <h3 class="wms-page-title">你好，{{ UserModule.name || '管理员' }}</h3>
        <p class="wms-muted">
          {{ UserModule.tenantName || '当前租户' }} · 今日是 {{ today }}
        </p>
      </div>
      <el-tag type="success" effect="plain">M1 骨架已就绪</el-tag>
    </div>

    <div class="stat-grid">
      <div v-for="item in stats" :key="item.label" class="wms-panel stat-card">
        <p class="stat-label">{{ item.label }}</p>
        <p class="stat-value">{{ item.value }}</p>
        <p class="wms-muted">{{ item.hint }}</p>
      </div>
    </div>

    <div class="two-col">
      <div class="wms-panel">
        <h4 class="panel-title">快捷入口</h4>
        <div class="quick-links">
          <div v-for="link in quickLinks" :key="link.title" class="quick-link">
            <p class="quick-title">{{ link.title }}</p>
            <p class="wms-muted">{{ link.desc }}</p>
          </div>
        </div>
      </div>

      <div class="wms-panel">
        <h4 class="panel-title">系统信息</h4>
        <el-descriptions :column="1" size="small" border>
          <el-descriptions-item label="后端">Spring Boot 4.2.0 / JDK 25</el-descriptions-item>
          <el-descriptions-item label="认证">sa-token 1.46（Redis 会话）</el-descriptions-item>
          <el-descriptions-item label="多租户">tenant_id 行级隔离</el-descriptions-item>
          <el-descriptions-item label="前端">Vue 3.5 / Vite 7 / Element Plus</el-descriptions-item>
        </el-descriptions>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { UserModule } from '@/store/modules/user'

defineOptions({ name: 'Dashboard' })

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit'
})

const stats = [
  { label: '仓库总数', value: '—', hint: '接口：GET /warehouse/page' },
  { label: '今日入库单', value: '—', hint: 'M2 接入' },
  { label: '今日出库单', value: '—', hint: 'M2 接入' },
  { label: '待处理任务', value: '—', hint: 'M2 接入' }
]

const quickLinks = [
  { title: '仓库管理', desc: '新增、编辑、启停用仓库' },
  { title: '入库管理', desc: '收货、上架、入库单' },
  { title: '出库管理', desc: '拣货、复核、发货' },
  { title: '盘点管理', desc: '盘点计划与差异处理' }
]
</script>

<style scoped>
.welcome {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.stat-label {
  margin: 0;
  font-size: 12px;
  color: var(--wms-text-secondary);
}

.stat-value {
  margin: 8px 0 4px;
  font-size: 24px;
  font-weight: 600;
  line-height: 32px;
}

.two-col {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 12px;
}

.panel-title {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
}

.quick-links {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.quick-link {
  border: 1px solid var(--wms-border);
  border-radius: 4px;
  padding: 12px;
}

.quick-title {
  margin: 0 0 4px;
  font-size: 13px;
  font-weight: 600;
}

@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .two-col {
    grid-template-columns: 1fr;
  }
}
</style>
