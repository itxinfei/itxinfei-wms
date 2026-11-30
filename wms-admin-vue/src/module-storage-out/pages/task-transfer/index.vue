<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="交接任务号" clearable class="filter-item" @keyup.enter="search" />
        <el-input v-model="query.like_outboundCode" placeholder="出库单号" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="任务状态" clearable class="filter-item">
          <el-option label="待分配" :value="0" /><el-option label="进行中" :value="1" /><el-option label="已完成" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="#" width="44" />
        <el-table-column label="交接任务 / 出库单" min-width="200">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.code">{{ row.code || '—' }}</span>
              <span class="wms-cell-sub" :title="row.outboundCode">{{ row.outboundCode || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="承运商" width="100" show-overflow-tooltip>
          <template #default="{ row }">{{ row.carrierName || '—' }}</template>
        </el-table-column>
        <el-table-column label="交接方式" width="90">
          <template #default="{ row }">{{ row.deliveryType || '—' }}</template>
        </el-table-column>
        <el-table-column label="司机" width="80">
          <template #default="{ row }">{{ row.driverName || '—' }}</template>
        </el-table-column>
        <el-table-column label="司机电话" width="100">
          <template #default="{ row }">{{ row.driverPhone || '—' }}</template>
        </el-table-column>
        <el-table-column prop="handoverName" label="交接人" min-width="110" show-overflow-tooltip />
        <el-table-column prop="status" label="状态 / 复核" width="120" align="center">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <el-tag size="small" effect="plain" :type="['info','warning','success'][row.status]">{{ ['待分配','进行中','已完成'][row.status] }}</el-tag>
              <span v-if="row.auditApprover" class="wms-cell-sub" :title="auditTitle(row)">复核 {{ row.actualNum ?? '—' }} · {{ row.auditApprover }}</span>
              <span v-else-if="row.mismatchReason" class="wms-cell-sub" :title="row.mismatchReason">差异待复核</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="150">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="primary" @click="distribute(row)">分派</el-button>
            <el-button v-if="row.status === 1 && canAudit" link type="warning" @click="audit(row)">复核</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="complete(row)">完成交接</el-button>
            <span v-if="row.status === 2" class="action-empty">—</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="wms-pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10,20,50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'
import { confirmDialog, promptDialog } from '@/utils/dialog'
import { UserModule } from '@/store/modules/user'

defineOptions({ name: 'HandoverTask' })
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', like_outboundCode: '', status: '' })
const canAudit = computed(() => {
  const permissions = UserModule.permissions || []
  return permissions.includes('*') || permissions.includes('handover:audit')
})
const auditTitle = (row: any) => `复核人：${row.auditApprover || '—'}，复核时间：${String(row.auditTime || '').replace('T', ' ').slice(0, 16)}`

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/handover/pageDetail', method: 'get', params: { current: page.current, size: page.size, ...query } })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => { Object.assign(query, { like_code: '', like_outboundCode: '', status: '' }); search() }

async function distribute(row: any) {
  const value = await promptDialog('请填写交接人', '分派交接任务', { inputValue: row.handoverName || '' })
  if (value === null) {
    return
  }
  await request({ url: '/handover/distribute', method: 'put', data: { id: row.id, handoverName: value } })
  ElMessage.success('已分派')
  load()
}
async function audit(row: any) {
  const num = await promptDialog('复核实交数量（重称/重数结果）', '交接前复核', {
    inputPattern: /^\d+(\.\d{1,3})?$/, inputErrorMessage: '请输入非负数量，最多 3 位小数', inputValue: String(row.actualNum ?? '')
  })
  if (num === null) {
    return
  }
  const reason = await promptDialog('差异原因（数量与应交不符时必填，无差异可留空）', '复核差异', {
    inputValue: row.mismatchReason || ''
  })
  if (reason === null) {
    return
  }
  await request({ url: '/handover/audit', method: 'put', data: { id: row.id, actualNum: Number(num), mismatchReason: reason } })
  ElMessage.success('复核结果已登记')
  load()
}
async function complete(row: any) {
  if (!(await confirmDialog('确认完成交接？完成后出库单将关闭并扣减库存。', '完成交接'))) {
    return
  }
  await request({ url: '/handover/complete', method: 'put', data: { id: row.id, handoverName: row.handoverName } })
  ElMessage.success('交接完成')
  load()
}
onMounted(load)
</script>

<style scoped>
.action-empty { color: var(--wms-text-placeholder); }
</style>

