<template>
  <div v-loading="loading" class="wms-page dashboard">
    <section v-if="iotP1 > 0" class="wms-panel p1-banner">
      <el-icon class="p1-icon"><WarningFilled /></el-icon>
      <div class="p1-text">
        <b>P1 报警待处理</b>
        <span>当前有 {{ iotP1 }} 条 P1 报警，先确认冷链、温控和影响作业的告警。</span>
      </div>
      <el-button type="danger" plain @click="router.push({ path: '/iot', query: { tab: 'alarm' } })">查看报警</el-button>
    </section>

    <section class="wms-panel ops-board">
      <div class="ops-main">
        <div v-if="loadError" class="ops-error" role="alert">
          <span>{{ loadError }}</span>
          <el-button link type="primary" @click="load">重新加载</el-button>
        </div>
        <div class="ops-head">
          <div class="ops-intro">
            <p class="ops-date"><time>{{ today }} {{ weekday }}</time></p>
            <h3 class="ops-title"><span class="wms-num">{{ totalTodo }}</span> 项作业待处理</h3>
            <p class="ops-desc">
              <span v-if="urgentTodo > 0">其中 <b class="wms-num warn">{{ urgentTodo }}</b> 项影响出库进度。</span>
              <span v-else>出库链路没有积压。</span>
            </p>
          </div>
          <div class="ops-actions">
            <span class="ops-updated">更新于 {{ updatedAt }}</span>
            <el-button :loading="loading" @click="load">刷新</el-button>
            <el-button v-if="aiEnabled" type="primary" plain @click="router.push('/ai')">智能助手</el-button>
          </div>
        </div>

        <div class="queue-groups">
          <section v-for="group in visibleTodoGroups" :key="group.key" class="queue-group">
            <div class="queue-group-head">
              <h4 class="queue-group-title">{{ group.title }}</h4>
              <span class="queue-group-count wms-num">{{ group.total }}</span>
            </div>
            <div class="todo-list">
              <button
                v-for="item in group.items"
                :key="item.key"
                type="button"
                class="todo-row"
                :class="{ 'is-hot': Number(todo[item.key] || 0) > 0, 'is-urgent': item.urgent }"
                @click="router.push(item.path)"
              >
                <span class="todo-name">{{ item.label }}</span>
                <span class="todo-count wms-num">{{ todo[item.key] ?? 0 }}</span>
                <span class="todo-go">{{ Number(todo[item.key] || 0) > 0 ? '去处理' : '查看' }}</span>
              </button>
            </div>
          </section>
        </div>
      </div>

      <aside class="ops-side">
        <h4 class="ops-side-title">今日流量</h4>
        <div v-if="trafficEmpty" class="traffic-empty">
          <p class="traffic-empty-title">今天还没有入库、出库和盘盈亏记录</p>
          <p class="traffic-empty-hint">
            <template v-if="totalTodo > 0">待处理的 {{ totalTodo }} 项作业已进入队列，处理后会在这里累计。</template>
            <template v-else>有作业后，这里按入库、出库和盘盈亏累计。</template>
          </p>
        </div>
        <div v-else class="metric-list">
          <div v-for="item in stats" :key="item.key" class="metric-row">
            <span class="metric-label">{{ item.label }}</span>
            <strong class="metric-value wms-num">{{ item.value }}</strong>
            <span class="metric-hint">{{ item.hint }}</span>
          </div>
        </div>
        <div class="ops-links">
          <h4 class="ops-links-title">常用入口</h4>
          <div class="ops-link-grid">
            <button
              v-for="link in visibleQuickLinks"
              :key="link.title"
              type="button"
              class="ops-link"
              @click="router.push(link.path)"
            >
              {{ link.title }}
            </button>
          </div>
        </div>
      </aside>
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
          <h4 class="wms-section-title">库存占用前十</h4>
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
                <span class="stock-meta">{{ item.locations || 0 }} 个库位，占用 {{ item.locationRate || 0 }}%</span>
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
                <span class="stock-meta">{{ item.locations || 0 }} 个库位，占用 {{ item.locationRate || 0 }}%</span>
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
import { WarningFilled } from '@element-plus/icons-vue'
import request from '@/utils/request_1'

defineOptions({ name: 'Dashboard' })
const router = useRouter()
const loading = ref(false)
const loadError = ref('')
const todo = ref<any>({})
const sum = ref<any>({})
const areas = ref<any[]>([])
const stockUse = ref<any>({ owner: [], goods: [] })
const aiEnabled = ref(false)
const iotOverview = ref<any>({})
const updatedAt = ref('--:--')

const now = new Date()
const today = now.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
const weekday = now.toLocaleDateString('zh-CN', { weekday: 'long' })

const todoGroups = [
  {
    key: 'outbound',
    title: '出库链路',
    items: [
      { key: 'picking', label: '待拣货', path: '/picking', route: 'PickingTask', urgent: true },
      { key: 'handover', label: '待交接', path: '/handover', route: 'HandoverTask', urgent: true }
    ]
  },
  {
    key: 'inbound',
    title: '入库链路',
    items: [
      { key: 'receiving', label: '待收货', path: '/receiving', route: 'ListInTaskReceive', urgent: false },
      { key: 'grounding', label: '待上架', path: '/grounding', route: 'ListInTaskAdd', urgent: false }
    ]
  },
  {
    key: 'inventory',
    title: '库存校准',
    items: [
      { key: 'increaseDecrease', label: '待审损益', path: '/loss-profit', route: 'StorageLossProfit', urgent: false }
    ]
  },
  {
    key: 'device',
    title: '设备巡检',
    items: [
      { key: 'offlineDevice', label: '离线设备', path: '/iot', route: 'IotManage', urgent: false }
    ]
  }
]

const visibleTodoGroups = computed(() =>
  todoGroups
    .map(group => {
      const items = group.items.filter(item => router.hasRoute(item.route))
      return {
        ...group,
        items,
        total: items.reduce((total, item) => total + Number(todo.value[item.key] || 0), 0)
      }
    })
    .filter(group => group.items.length)
)
const quickLinks = [
  { title: '出库管理', path: '/outbound', route: 'OutboundList' },
  { title: '盘点管理', path: '/check', route: 'CheckList' },
  { title: '库存查询', path: '/stock', route: 'StockList' },
  { title: '物联网监控', path: '/iot', route: 'IotManage' }
]
const visibleQuickLinks = computed(() => quickLinks.filter(item => router.hasRoute(item.route)))
const totalTodo = computed(() => visibleTodoGroups.value.reduce((total, group) => total + group.total, 0))
const urgentTodo = computed(() => Number(todo.value.picking || 0) + Number(todo.value.handover || 0))
const iotP1 = computed(() => Number(iotOverview.value.p1Alarm || 0))

const stats = computed(() => [
  { key: 'inbound', label: '今日入库单', value: sum.value.inbound ?? 0, hint: `已收 ${sum.value.receivedNum ?? 0} 件` },
  { key: 'outbound', label: '今日出库单', value: sum.value.outbound ?? 0, hint: `已发 ${sum.value.shippedNum ?? 0} 件` },
  { key: 'diff', label: '今日盘盈亏', value: sum.value.checkDiff ?? 0, hint: '已审核损益数量合计' }
])
const trafficEmpty = computed(() => stats.value.every(item => Number(item.value) === 0))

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
  loadError.value = ''
  void request({ url: '/iot/overview', method: 'get' })
    .then((r: any) => {
      iotOverview.value = r.data || {}
    })
    .catch(() => {
      iotOverview.value = {}
    })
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
  } catch {
    loadError.value = '工作台数据加载失败，当前显示的是上一次结果。'
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.p1-banner {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  border-color: var(--wms-danger-soft);
  background: var(--wms-danger-light);
}

.p1-icon {
  flex: none;
  color: var(--wms-danger);
  font-size: var(--font-18);
}

.p1-text {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  gap: 2px;
}

.p1-text b {
  color: var(--wms-danger-strong);
  font-size: var(--font-13);
  line-height: var(--line-20);
}

.p1-text span {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.ops-board {
  display: grid;
  grid-template-columns: minmax(0, 1.65fr) minmax(248px, 0.72fr);
  gap: var(--space-5);
  align-items: stretch;
}

.ops-main {
  min-width: 0;
}

.ops-error {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-sm);
  background: var(--wms-danger-light);
  color: var(--wms-danger-strong);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.ops-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--wms-border);
}

.ops-intro {
  min-width: 0;
}

.ops-date {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.ops-title {
  margin: var(--space-1) 0;
  font-size: var(--font-24);
  line-height: var(--line-32);
  font-weight: 600;
  letter-spacing: -0.02em;
}

.ops-desc {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-13);
  line-height: var(--line-20);
}

.ops-desc b {
  color: var(--wms-text);
  font-weight: 600;
}

.ops-desc b.warn {
  color: var(--wms-warning);
}

.ops-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-2);
  flex: none;
  flex-wrap: wrap;
}

.ops-updated {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
  font-variant-numeric: tabular-nums;
}

.queue-groups {
  padding-top: var(--space-1);
}

.queue-group-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-2);
  margin: var(--space-4) 0 var(--space-1);
}

.queue-group-title {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  font-weight: 500;
  line-height: var(--line-18);
}

.queue-group-count {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.ops-side {
  display: flex;
  flex-direction: column;
  min-width: 0;
  padding-left: var(--space-5);
  border-left: 1px solid var(--wms-border);
}

.ops-side-title {
  margin: 0;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  font-weight: 500;
  line-height: var(--line-18);
}

.metric-list {
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: space-between;
  margin-top: var(--space-2);
}

.traffic-empty {
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-1);
  min-height: 160px;
  padding: var(--space-4) 0;
}

.traffic-empty-title {
  margin: 0;
  color: var(--wms-text);
  font-size: var(--font-13);
  line-height: var(--line-20);
}

.traffic-empty-hint {
  margin: 0;
  max-width: 30ch;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-20);
}

.metric-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  grid-template-rows: auto auto;
  align-items: center;
  column-gap: var(--space-3);
  row-gap: var(--space-1);
  padding: var(--space-3) 0;
  border-top: 1px solid var(--wms-border);
}

.metric-row:first-child {
  padding-top: var(--space-2);
  border-top: 0;
}

.metric-row:last-child {
  padding-bottom: 0;
}

.metric-label,
.metric-hint {
  overflow: hidden;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.metric-value {
  grid-column: 2;
  grid-row: 1 / span 2;
  font-size: var(--font-24);
  line-height: var(--line-32);
  font-weight: 600;
  letter-spacing: -0.02em;
}

.ops-links {
  margin-top: var(--space-4);
  padding-top: var(--space-3);
  border-top: 1px solid var(--wms-border);
}

.ops-links-title {
  margin: 0 0 var(--space-2);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  font-weight: 500;
  line-height: var(--line-18);
}

.ops-link-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-2);
}

.ops-link {
  width: 100%;
  padding: var(--space-2);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  background: var(--wms-panel-alt);
  color: var(--wms-text);
  font: inherit;
  font-size: var(--font-12);
  line-height: var(--line-18);
  text-align: left;
  cursor: pointer;
}

.ops-link:hover {
  background: var(--wms-primary-light);
  border-color: var(--wms-primary-soft);
  color: var(--wms-primary);
}

.ops-link:active {
  background: var(--wms-primary-light);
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

.todo-row:active {
  background: var(--wms-primary-light);
}

.todo-name {
  font-size: var(--font-13);
  white-space: nowrap;
}

.todo-count {
  margin-left: auto;
  font-size: var(--font-18);
  font-weight: 600;
  line-height: var(--line-24);
  color: var(--wms-text-secondary);
  white-space: nowrap;
}

.todo-row.is-hot .todo-count {
  color: var(--wms-warning-strong);
}

.todo-row.is-hot.is-urgent .todo-count {
  color: var(--wms-danger);
}

.todo-go {
  width: 48px;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  text-align: right;
  white-space: nowrap;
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
  line-height: var(--line-18);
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
  line-height: var(--line-18);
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
  background: var(--wms-primary-soft);
}

.stock-qty {
  font-size: var(--font-13);
  font-weight: 600;
  line-height: var(--line-18);
  text-align: right;
}

.stock-meta {
  grid-column: 2 / -1;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

@media (max-width: 1200px) {
  .ops-board {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-4);
  }
  .ops-side {
    padding-top: var(--space-4);
    padding-left: 0;
    border-top: 1px solid var(--wms-border);
    border-left: 0;
  }
  .metric-list {
    display: grid;
    flex: none;
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .traffic-empty {
    flex: none;
    min-height: 0;
    padding: var(--space-3) 0;
  }
  .metric-row {
    padding: 0 0 0 var(--space-4);
    border-top: 0;
  }
  .metric-row:first-child {
    padding-left: 0;
  }
  .metric-row + .metric-row {
    border-left: 1px solid var(--wms-border);
  }
  .ops-links {
    margin-top: var(--space-3);
  }
  .ops-link-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
  .lower-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 720px) {
  .ops-head {
    flex-direction: column;
  }
  .ops-actions {
    width: 100%;
    justify-content: flex-start;
  }
  .queue-group-head {
    margin-top: var(--space-3);
  }
  .metric-list {
    grid-template-columns: minmax(0, 1fr);
  }
  .metric-row {
    padding: var(--space-2) 0;
    border-top: 1px solid var(--wms-border);
    border-left: 0;
  }
  .metric-row:first-child {
    padding-top: 0;
    border-top: 0;
  }
  .ops-link-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .stock-cols {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
