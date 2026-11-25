<template>
  <div class="wms-page">
    <div class="wms-panel welcome">
      <div>
        <h3 class="wms-page-title">你好，{{ UserModule.name || '管理员' }}</h3>
        <p class="wms-muted">{{ UserModule.tenantName || '当前租户' }} · 今日是 {{ today }}</p>
      </div>
      <el-button v-if="aiEnabled" type="primary" plain @click="router.push('/ai')">智能助手</el-button>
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
        <div class="panel-head"><h4 class="panel-title">作业待办</h4><el-button link type="primary" @click="load">刷新</el-button></div>
        <div class="todo-grid">
          <div v-for="item in visibleTodoCards" :key="item.key" class="todo" @click="router.push(item.path)">
            <p>{{ item.label }}</p><b>{{ todo[item.key] ?? 0 }}</b>
          </div>
        </div>
        <div class="panel-head" style="margin-top: 18px"><h4 class="panel-title">库区占用</h4></div>
        <el-table :data="areas" border size="small" max-height="240">
          <el-table-column prop="areaName" label="库区" min-width="120" />
          <el-table-column prop="total" label="库位总数" width="90" align="right" />
          <el-table-column prop="used" label="已占用" width="90" align="right" />
          <el-table-column prop="rate" label="占用率" width="90" align="right"><template #default="{ row }">{{ row.rate }}%</template></el-table-column>
        </el-table>
      </div>

      <div class="wms-panel">
        <h4 class="panel-title">快捷入口</h4>
        <div class="quick-links">
          <div v-for="link in visibleQuickLinks" :key="link.title" class="quick-link" @click="router.push(link.path)">
            <span class="quick-icon"><el-icon><component :is="link.icon" /></el-icon></span>
            <div class="quick-text">
              <p class="quick-title">{{ link.title }}</p>
              <p class="wms-muted">{{ link.desc }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="wms-panel">
      <div class="panel-head">
        <h4 class="panel-title">库存占用 Top10</h4>
        <span class="wms-muted">按在库数量统计，不含冻结与零库存</span>
      </div>
      <div class="stock-cols">
        <div class="stock-col">
          <p class="stock-col-title">按货主</p>
          <template v-if="stockUse.owner?.length">
            <div v-for="item in stockUse.owner" :key="item.name" class="stock-row">
              <span class="stock-name" :title="item.name">{{ item.name }}</span>
              <div class="stock-track">
                <div class="stock-fill owner" :style="{ width: barWidth(item.qty, stockUse.owner) }"></div>
              </div>
              <span class="stock-qty">
                {{ formatQty(item.qty) }} 件
                <span class="stock-loc">{{ item.locations || 0 }} 库位 · {{ item.locationRate || 0 }}%</span>
              </span>
            </div>
          </template>
          <el-empty v-else description="暂无库存" :image-size="60" />
        </div>
        <div class="stock-col">
          <p class="stock-col-title">按货品</p>
          <template v-if="stockUse.goods?.length">
            <div v-for="item in stockUse.goods" :key="item.name" class="stock-row">
              <span class="stock-name" :title="item.name">{{ item.name }}</span>
              <div class="stock-track">
                <div class="stock-fill goods" :style="{ width: barWidth(item.qty, stockUse.goods) }"></div>
              </div>
              <span class="stock-qty">
                {{ formatQty(item.qty) }} 件
                <span class="stock-loc">{{ item.locations || 0 }} 库位 · {{ item.locationRate || 0 }}%</span>
              </span>
            </div>
          </template>
          <el-empty v-else description="暂无库存" :image-size="60" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Box, Checked, Monitor, TakeawayBox } from '@element-plus/icons-vue'
import request from '@/utils/request_1'
import { UserModule } from '@/store/modules/user'

defineOptions({ name: 'Dashboard' })
const router = useRouter()
const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
const todo = ref<any>({})
const sum = ref<any>({})
const areas = ref<any[]>([])
const stockUse = ref<any>({ owner: [], goods: [] })
const aiEnabled = ref(false)
const stats = ref<any[]>([])

const todoCards = [
  { key: 'receiving', label: '待收货', path: '/receiving', route: 'ListInTaskReceive' },
  { key: 'grounding', label: '待上架', path: '/grounding', route: 'ListInTaskAdd' },
  { key: 'picking', label: '待拣货', path: '/picking', route: 'PickingTask' },
  { key: 'handover', label: '待交接', path: '/handover', route: 'HandoverTask' },
  { key: 'increaseDecrease', label: '待审损益', path: '/loss-profit', route: 'StorageLossProfit' }
]
const quickLinks = [
  { title: '出库管理', desc: '出库单、拣货、交接', path: '/outbound', route: 'OutboundList', icon: TakeawayBox },
  { title: '盘点管理', desc: '盘点单、任务、损益', path: '/check', route: 'CheckList', icon: Checked },
  { title: '库存查询', desc: '库存分布与流水', path: '/stock', route: 'StockList', icon: Box },
  { title: '物联网监控', desc: '设备、报警与曲线', path: '/iot', route: 'IotManage', icon: Monitor }
]

// 只展示当前账号有权限、已挂载的路由入口，避免受限账号点进 404
const visibleTodoCards = computed(() => todoCards.filter(item => router.hasRoute(item.route)))
const visibleQuickLinks = computed(() => quickLinks.filter(item => router.hasRoute(item.route)))

function formatQty(value: any) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 3 })
}

function barWidth(value: any, list: any[]) {
  const max = Math.max(...list.map(item => Number(item.qty) || 0), 1)
  const percent = Math.max(3, Math.round((Number(value) || 0) * 100 / max))
  return `${Math.min(percent, 100)}%`
}

async function load() {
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
  stats.value = [
    { label: '今日入库单', value: sum.value.inbound ?? 0, hint: `累计收货 ${sum.value.receivedNum ?? 0}` },
    { label: '今日出库单', value: sum.value.outbound ?? 0, hint: `累计发货 ${sum.value.shippedNum ?? 0}` },
    { label: '待处理作业', value: Object.values(todo.value).reduce((x: any, y: any) => x + Number(y || 0), 0), hint: '收货/上架/拣货/交接/损益' },
    { label: '今日盘盈亏', value: sum.value.checkDiff ?? 0, hint: '已审核损益数量合计' },
    { label: '库区总数', value: areas.value.length, hint: '来自库区占用统计' }
  ]
}
onMounted(load)
</script>

<style scoped>
.welcome { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.stat-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 12px; }
.stat-label { margin: 0; font-size: 12px; color: var(--wms-text-secondary); }
.stat-value { margin: 8px 0 4px; font-size: 24px; font-weight: 600; line-height: 32px; }
.two-col { display: grid; grid-template-columns: 1.2fr 1fr; gap: 12px; align-items: start; }
.panel-head { display: flex; justify-content: space-between; align-items: center; }
.panel-title { margin: 0 0 12px; font-size: 14px; font-weight: 600; }
.todo-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(110px, 1fr)); gap: 10px; }
.todo { border: 1px solid var(--wms-border); border-radius: 4px; padding: 12px; cursor: pointer; }
.todo p { margin: 0; font-size: 12px; color: var(--wms-text-secondary); }
.todo b { display: block; font-size: 20px; margin-top: 6px; color: #2563eb; }
.quick-links { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.quick-link { display: flex; align-items: center; gap: 10px; border: 1px solid var(--wms-border); border-radius: 4px; padding: 12px; cursor: pointer; transition: border-color 0.2s, background-color 0.2s; }
.quick-link:hover { border-color: #2563eb; background: #f8faff; }
.quick-icon { width: 32px; height: 32px; flex: none; display: flex; align-items: center; justify-content: center; border-radius: 4px; background: var(--wms-primary-light); color: #2563eb; font-size: 16px; }
.quick-text { min-width: 0; }
.quick-title { margin: 0; font-size: 13px; font-weight: 600; line-height: 20px; }
.stock-cols { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; }
.stock-col-title { margin: 0 0 10px; font-size: 13px; font-weight: 600; color: var(--wms-text-secondary); }
.stock-row { display: grid; grid-template-columns: 96px 1fr 122px; align-items: center; gap: 10px; margin-bottom: 9px; }
.stock-name { font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.stock-track { height: 10px; border-radius: 3px; background: #f0f2f5; overflow: hidden; }
.stock-fill { height: 100%; border-radius: 3px; }
.stock-fill.owner { background: #2563eb; }
.stock-fill.goods { background: #0f9f8f; }
.stock-qty { font-size: 13px; text-align: right; color: #303133; font-variant-numeric: tabular-nums; line-height: 1.3; }
.stock-loc { display: block; font-size: 11px; color: #909399; }
@media (max-width: 992px) { .stat-grid, .two-col { grid-template-columns: 1fr; } .stock-cols { grid-template-columns: 1fr; } }
</style>
