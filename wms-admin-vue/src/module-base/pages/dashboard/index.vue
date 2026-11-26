<template>
  <div class="wms-page dashboard">
    <section class="wms-panel pulse">
      <div class="pulse-main">
        <p class="pulse-date">{{ today }} · {{ weekday }}</p>
        <h3 class="pulse-title">{{ greeting }}，{{ UserModule.name || '管理员' }}</h3>
        <p class="pulse-desc">
          当前有 <b class="wms-num">{{ totalTodo }}</b> 项作业待处理，
          <span v-if="urgentTodo > 0">其中 <b class="wms-num warn">{{ urgentTodo }}</b> 项影响出库进度。</span>
          <span v-else>出库链路没有积压。</span>
        </p>
      </div>
      <div class="pulse-actions">
        <span class="pulse-updated">更新于 {{ updatedAt }}</span>
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button v-if="aiEnabled" type="primary" plain @click="router.push('/ai')">智能助手</el-button>
      </div>
    </section>

    <section class="stat-grid">
      <article v-for="item in stats" :key="item.key" class="wms-panel stat">
        <p class="stat-label">{{ item.label }}</p>
        <p class="stat-value wms-num">{{ item.value }}</p>
        <p class="stat-hint">{{ item.hint }}</p>
      </article>
    </section>

    <section class="main-grid">
      <div class="wms-panel todo-panel">
        <div class="wms-section-head">
          <h4 class="wms-section-title">作业待办</h4>
          <span class="wms-muted">合计 {{ totalTodo }} 项</span>
        </div>
        <div class="todo-list">
          <button
            v-for="item in visibleTodoCards"
            :key="item.key"
            type="button"
            class="todo-row"
            :class="{ 'is-hot': Number(todo[item.key] || 0) > 0 }"
            @click="router.push(item.path)"
          >
            <span class="todo-name">{{ item.label }}</span>
            <span class="todo-count wms-num">{{ todo[item.key] ?? 0 }}</span>
            <span class="todo-go">去处理</span>
            <el-icon class="todo-arrow"><ArrowRight /></el-icon>
          </button>
        </div>
      </div>

      <div class="wms-panel">
        <div class="wms-section-head">
          <h4 class="wms-section-title">快捷入口</h4>
          <span class="wms-muted">常用作业</span>
        </div>
        <div class="quick-list">
          <button
            v-for="link in visibleQuickLinks"
            :key="link.title"
            type="button"
            class="quick-row"
            @click="router.push(link.path)"
          >
            <span class="quick-icon"><el-icon><component :is="link.icon" /></el-icon></span>
            <span class="quick-text">
              <span class="quick-title">{{ link.title }}</span>
              <span class="quick-desc">{{ link.desc }}</span>
            </span>
            <el-icon class="quick-arrow"><ArrowRight /></el-icon>
          </button>
        </div>
      </div>
    </section>

    <section class="lower-grid">
      <div class="wms-panel">
        <div class="wms-section-head">
          <h4 class="wms-section-title">库区占用</h4>
          <el-button link type="primary" @click="router.push('/area')">库区管理</el-button>
        </div>
        <el-table :data="areas" size="small" border max-height="260">
          <el-table-column prop="areaName" label="库区" min-width="150" show-overflow-tooltip />
          <el-table-column prop="total" label="库位" width="72" align="right" />
          <el-table-column prop="used" label="占用" width="72" align="right" />
          <el-table-column label="占用率" min-width="150">
            <template #default="{ row }">
              <div class="rate-cell">
                <span class="rate-track"><span class="rate-fill" :class="{ 'is-full': row.rate >= 90 }" :style="{ width: rateWidth(row.rate) }"></span></span>
                <span class="rate-value wms-num">{{ row.rate }}%</span>
              </div>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="还没有库区数据" :image-size="64" />
          </template>
        </el-table>
      </div>

      <div class="wms-panel">
        <div class="wms-section-head">
          <h4 class="wms-section-title">库存占用 Top10</h4>
          <span class="wms-muted">在库数量，不含冻结</span>
        </div>
        <div class="stock-cols">
          <div class="stock-col">
            <p class="stock-col-title">按货主</p>
            <template v-if="stockUse.owner?.length">
              <div v-for="(item, index) in stockUse.owner" :key="item.name" class="stock-row">
                <span class="stock-rank wms-num">{{ index + 1 }}</span>
                <span class="stock-name" :title="item.name">{{ item.name }}</span>
                <span class="stock-track"><span class="stock-fill owner" :style="{ width: barWidth(item.qty, stockUse.owner) }"></span></span>
                <span class="stock-qty wms-num">{{ formatQty(item.qty) }}</span>
                <span class="stock-meta">{{ item.locations || 0 }} 库位 · {{ item.locationRate || 0 }}%</span>
              </div>
            </template>
            <el-empty v-else description="暂无库存" :image-size="56" />
          </div>
          <div class="stock-col">
            <p class="stock-col-title">按货品</p>
            <template v-if="stockUse.goods?.length">
              <div v-for="(item, index) in stockUse.goods" :key="item.name" class="stock-row">
                <span class="stock-rank wms-num">{{ index + 1 }}</span>
                <span class="stock-name" :title="item.name">{{ item.name }}</span>
                <span class="stock-track"><span class="stock-fill goods" :style="{ width: barWidth(item.qty, stockUse.goods) }"></span></span>
                <span class="stock-qty wms-num">{{ formatQty(item.qty) }}</span>
                <span class="stock-meta">{{ item.locations || 0 }} 库位 · {{ item.locationRate || 0 }}%</span>
              </div>
            </template>
            <el-empty v-else description="暂无库存" :image-size="56" />
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Box, Checked, Monitor, TakeawayBox } from '@element-plus/icons-vue'
import request from '@/utils/request_1'
import { UserModule } from '@/store/modules/user'

defineOptions({ name: 'Dashboard' })
const router = useRouter()
const loading = ref(false)
const todo = ref<any>({})
const sum = ref<any>({})
const areas = ref<any[]>([])
const stockUse = ref<any>({ owner: [], goods: [] })
const aiEnabled = ref(false)
const updatedAt = ref('--:--')

const now = new Date()
const today = now.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
const weekday = now.toLocaleDateString('zh-CN', { weekday: 'long' })
const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜间好'
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const todoCards = [
  { key: 'picking', label: '待拣货', path: '/picking', route: 'PickingTask' },
  { key: 'handover', label: '待交接', path: '/handover', route: 'HandoverTask' },
  { key: 'receiving', label: '待收货', path: '/receiving', route: 'ListInTaskReceive' },
  { key: 'grounding', label: '待上架', path: '/grounding', route: 'ListInTaskAdd' },
  { key: 'increaseDecrease', label: '待审损益', path: '/loss-profit', route: 'StorageLossProfit' }
]
const quickLinks = [
  { title: '出库管理', desc: '出库单、拣货、交接', path: '/outbound', route: 'OutboundList', icon: TakeawayBox },
  { title: '盘点管理', desc: '盘点单、任务、损益', path: '/check', route: 'CheckList', icon: Checked },
  { title: '库存查询', desc: '库存分布与流水', path: '/stock', route: 'StockList', icon: Box },
  { title: '物联网监控', desc: '设备、报警与曲线', path: '/iot', route: 'IotManage', icon: Monitor }
]

const visibleTodoCards = computed(() => todoCards.filter(item => router.hasRoute(item.route)))
const visibleQuickLinks = computed(() => quickLinks.filter(item => router.hasRoute(item.route)))
const totalTodo = computed(() =>
  visibleTodoCards.value.reduce((total, item) => total + Number(todo.value[item.key] || 0), 0)
)
const urgentTodo = computed(() => Number(todo.value.picking || 0) + Number(todo.value.handover || 0))

const stats = computed(() => [
  { key: 'inbound', label: '今日入库单', value: sum.value.inbound ?? 0, hint: `已收 ${sum.value.receivedNum ?? 0} 件` },
  { key: 'outbound', label: '今日出库单', value: sum.value.outbound ?? 0, hint: `已发 ${sum.value.shippedNum ?? 0} 件` },
  { key: 'todo', label: '待处理作业', value: totalTodo.value, hint: '收货 / 上架 / 拣货 / 交接 / 损益' },
  { key: 'diff', label: '今日盘盈亏', value: sum.value.checkDiff ?? 0, hint: '已审核损益数量合计' }
])

function formatQty(value: any) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 3 })
}

function barWidth(value: any, list: any[]) {
  const max = Math.max(...list.map(item => Number(item.qty) || 0), 1)
  const percent = Math.max(2, Math.round((Number(value) || 0) * 100 / max))
  return `${Math.min(percent, 100)}%`
}

function rateWidth(value: any) {
  return `${Math.min(Math.max(Number(value) || 0, 0), 100)}%`
}

async function load() {
  loading.value = true
  try {
    const [t, s, a, su, ai]: any = await Promise.all([
      request({ url: '/home/todo', method: 'get' }),
      request({ url: '/home/sumList', method: 'get' }),
      request({ url: '/home/areaUseStatus', method: 'get' }),
      request({ url: '/home/stockUseStatus', method: 'get' }),
      request({ url: '/ai/status', method: 'get' }).catch(() => ({ data: { enabled: false } }))
    ])
    todo.value = t.data || {}
    sum.value = s.data || {}
    areas.value = a.data || []
    stockUse.value = su.data || { owner: [], goods: [] }
    aiEnabled.value = !!ai.data?.enabled
    updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.pulse {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.pulse-main {
  min-width: 0;
}

.pulse-date {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: 18px;
}

.pulse-title {
  margin: var(--space-1) 0;
  font-size: 20px;
  line-height: 28px;
  font-weight: 600;
  letter-spacing: -0.01em;
}

.pulse-desc {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-13);
  line-height: 20px;
}

.pulse-desc b {
  color: var(--wms-text);
  font-weight: 600;
}

.pulse-desc b.warn {
  color: var(--wms-warning);
}

.pulse-actions {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex: none;
}

.pulse-updated {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  font-variant-numeric: tabular-nums;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
}

.stat {
  padding: var(--space-3) var(--space-4);
}

.stat-label {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: 18px;
}

.stat-value {
  margin: var(--space-1) 0 var(--space-1);
  font-size: var(--font-24);
  line-height: 32px;
  font-weight: 600;
  letter-spacing: -0.02em;
}

.stat-hint {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: 18px;
}

.main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr);
  gap: var(--space-3);
  align-items: start;
}

.todo-list {
  display: flex;
  flex-direction: column;
}

.todo-row {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  height: 48px;
  padding: 0 var(--space-2);
  border: 0;
  border-bottom: 1px solid var(--wms-border);
  background: transparent;
  color: var(--wms-text);
  font: inherit;
  text-align: left;
  cursor: pointer;
}

.todo-row:last-child {
  border-bottom: 0;
}

.todo-row:hover {
  background: var(--wms-panel-alt);
}

.todo-name {
  font-size: var(--font-13);
}

.todo-count {
  margin-left: auto;
  font-size: 18px;
  font-weight: 600;
  line-height: 24px;
  color: var(--wms-text-secondary);
}

.todo-row.is-hot .todo-count {
  color: var(--wms-danger);
}

.todo-go {
  width: 48px;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  text-align: right;
}

.todo-arrow {
  color: var(--wms-text-placeholder);
  font-size: 12px;
}

.quick-list {
  display: flex;
  flex-direction: column;
}

.quick-row {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  height: 56px;
  padding: 0 var(--space-2);
  border: 0;
  border-bottom: 1px solid var(--wms-border);
  background: transparent;
  color: var(--wms-text);
  font: inherit;
  text-align: left;
  cursor: pointer;
}

.quick-row:last-child {
  border-bottom: 0;
}

.quick-row:hover {
  background: var(--wms-panel-alt);
}

.quick-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: var(--radius-sm);
  background: var(--wms-primary-light);
  color: var(--wms-primary);
  font-size: 16px;
}

.quick-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.quick-title {
  font-size: var(--font-13);
  font-weight: 600;
  line-height: 18px;
}

.quick-desc {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: 18px;
}

.quick-arrow {
  margin-left: auto;
  color: var(--wms-text-placeholder);
  font-size: 12px;
}

.lower-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: var(--space-3);
  align-items: start;
}

.rate-cell {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.rate-track {
  flex: 1;
  height: 6px;
  border-radius: 3px;
  background: var(--wms-border);
  overflow: hidden;
}

.rate-fill {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: var(--wms-primary);
}

.rate-fill.is-full {
  background: var(--wms-warning);
}

.rate-value {
  width: 36px;
  flex: none;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  text-align: right;
}

.stock-cols {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: var(--space-5);
}

.stock-col-title {
  margin: 0 0 var(--space-2);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  font-weight: 500;
  line-height: 18px;
}

.stock-row {
  display: grid;
  grid-template-columns: 18px minmax(0, 112px) minmax(40px, 1fr) 48px;
  grid-template-rows: auto auto;
  align-items: center;
  gap: 2px var(--space-2);
  padding: var(--space-1) 0;
}

.stock-rank {
  grid-row: span 2;
  color: var(--wms-text-placeholder);
  font-size: var(--font-12);
  text-align: right;
}

.stock-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-13);
  line-height: 18px;
}

.stock-track {
  height: 6px;
  border-radius: 3px;
  background: var(--wms-border);
  overflow: hidden;
}

.stock-fill {
  display: block;
  height: 100%;
  border-radius: 3px;
}

.stock-fill.owner {
  background: var(--wms-primary);
}

.stock-fill.goods {
  background: var(--wms-success);
}

.stock-qty {
  font-size: var(--font-13);
  font-weight: 600;
  line-height: 18px;
  text-align: right;
}

.stock-meta {
  grid-column: 2 / -1;
  color: var(--wms-text-secondary);
  font-size: 11px;
  line-height: 16px;
}

@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .main-grid,
  .lower-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 720px) {
  .pulse {
    flex-direction: column;
  }
  .pulse-actions {
    width: 100%;
    justify-content: flex-end;
  }
  .stat-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .stock-cols {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
