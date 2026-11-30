<template>
  <div class="wms-page">
    <div v-if="notFound" class="wms-panel">
      <el-empty description="出库单不存在或已删除">
        <el-button type="primary" @click="router.push('/outbound')">返回出库单列表</el-button>
      </el-empty>
    </div>
    <template v-else>
    <div class="wms-panel">
      <div class="wms-toolbar">
        <span class="wms-section-title">出库单 {{ header.code }}</span>
        <el-tag size="small" :type="header.status === 6 ? 'success' : header.status === 3 ? 'info' : 'warning'">
          {{ statusText(header.status) }}
        </el-tag>
        <div class="wms-toolbar-right">
          <el-dropdown v-if="header.code" trigger="click" @command="printOutbound">
            <el-button type="primary" plain>打印单据</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="A4">A4 打印</el-dropdown-item>
                <el-dropdown-item command="A5">A5 打印</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-button @click="router.push('/outbound')">返回列表</el-button>
          <el-button v-if="header.status === 1" type="primary" @click="createPicking">生成拣货</el-button>
          <el-button v-if="header.status === 1 || header.status === 2" type="danger" plain @click="cancel">取消</el-button>
        </div>
      </div>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="仓库">{{ header.warehouseName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="货主">{{ header.ownerName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="承运商">{{ header.carrierName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="出库类型">{{ outTypeText(header.type) }}</el-descriptions-item>
        <el-descriptions-item label="计划出库">{{ formatTime(header.planOutTime) || '—' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatTime(header.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="收货人">{{ header.receiverName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ header.receiverPhone || '—' }}</el-descriptions-item>
        <el-descriptions-item label="收货地址">{{ header.receiverAddress || '—' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="3">{{ header.remark || '—' }}</el-descriptions-item>
      </el-descriptions>
      <DocumentStageBar
        :stages="stages"
        :active-index="stageIndex"
        :canceled="Number(header.status) === 3"
        :next-action="nextAction"
      />
    </div>

    <div class="wms-panel">
      <div class="wms-section-title wms-section-title--gap">出库明细</div>
      <el-table :data="lists" border size="small">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="goodsCode" label="货品编码" width="150" />
        <el-table-column prop="goodsName" label="货品名称" min-width="180" />
        <el-table-column prop="outboundNum" label="计划数量" width="110" align="right" />
        <el-table-column prop="pickingNum" label="实拣数量" width="110" align="right" />
        <el-table-column prop="differenceNum" label="差异" width="100" align="right">
          <template #default="{ row }">{{ header.status === 3 ? '—' : lineDiff(row) }}</template>
        </el-table-column>
        <el-table-column prop="batchNo" label="批次" width="120">
          <template #default="{ row }">{{ row.batchNo || '—' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">{{ header.status === 3 ? '已取消' : row.status === 2 ? '已分配' : '待分配' }}</template>
        </el-table-column>
      </el-table>
    </div>

    <div v-if="shortages.length" class="wms-panel">
      <div class="wms-section-title wms-section-title--gap">缺货记录</div>
      <el-table :data="shortages" border size="small">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="goodsCode" label="货品编码" width="150" />
        <el-table-column prop="goodsName" label="货品名称" min-width="180" />
        <el-table-column prop="planNum" label="应拣数量" width="110" align="right" />
        <el-table-column prop="pickedNum" label="实拣数量" width="110" align="right" />
        <el-table-column prop="shortageNum" label="缺货数量" width="110" align="right" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 0 ? 'danger' : row.status === 1 ? 'success' : 'info'">
              {{ row.status === 0 ? '待补发' : row.status === 1 ? '已补发' : '已关闭' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="primary" @click="markShortage(row)">标记已补发</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import DocumentStageBar from '@/components/document-stage-bar/index.vue'
import request from '@/utils/request_1'
import { confirmDialog, promptDialog } from '@/utils/dialog'
import { printDocument } from '@/utils/print-document'

defineOptions({ name: 'OutboundDetail' })
const route = useRoute()
const router = useRouter()
const header = ref<any>({})
const lists = ref<any[]>([])
const shortages = ref<any[]>([])
const stages = ref<any[]>([])
const notFound = ref(false)
const id = route.params.id
const statusText = (s: number) => ({ 1: '新建', 2: '拣货中', 3: '已取消', 4: '拣货完成', 5: '交接中', 6: '交接完成' } as any)[s] || '未知'
const stageIndex = computed(() => [1, 2, 4, 5, 6].indexOf(Number(header.value.status)))
const nextAction = computed(() => {
  const status = Number(header.value.status)
  if (status === 1) return '生成拣货任务并锁定库存'
  if (status === 2) return '继续拣货，全部完成后创建交接任务'
  if (status === 4) return '分配承运商并创建交接任务'
  if (status === 5) return '继续交接，完成后扣减库存并结束出库'
  if (status === 3) return '单据已取消，不可继续作业'
  return ''
})
const formatTime = (v?: string) => (v || '').replace('T', ' ').slice(0, 16)
const outTypeMap: Record<string, string> = { SALE: '销售出库', RETURN: '退货出库', TRANSFER: '调拨出库', OTHER: '其他出库' }
const outTypeText = (v?: string) => (v ? outTypeMap[v] || v : '—')
const lineDiff = (row: any) => Number(row.outboundNum || 0) - Number(row.pickingNum || 0)
async function load() {
  try {
    const res: any = await request({ url: `/outbound/detail/${id}`, method: 'get' })
    header.value = res.data?.header || {}
    lists.value = res.data?.lists || []
    stages.value = res.data?.stages || []
    if ((header.value.status || 0) >= 4) {
      const shortageRes: any = await request({ url: '/shortage/list', method: 'get', params: { masterId: id } })
      shortages.value = shortageRes.data || []
    } else {
      shortages.value = []
    }
  } catch {
    notFound.value = true
    header.value = {}
    lists.value = []
    shortages.value = []
    stages.value = []
  }
}
async function markShortage(row: any) {
  const value = await promptDialog('可填写补发说明', '标记已补发', { inputValue: '已补发货' })
  if (value === null) {
    return
  }
  await request({ url: '/shortage/status', method: 'put', data: { id: row.id, status: 1, remark: value } })
  ElMessage.success('已更新缺货状态')
  load()
}
async function createPicking() {
  if (!(await confirmDialog('生成拣货任务并锁定库存？', '确认'))) {
    return
  }
  const res: any = await request({ url: '/outbound/picking', method: 'post', data: [id] })
  ElMessage.success(`已生成：${(res.data?.results || []).join(',')}`)
  load()
}
async function cancel() {
  const value = await promptDialog('请填写取消原因', '取消出库单', { inputValue: '手工取消' })
  if (value === null) {
    return
  }
  await request({ url: '/outbound/cancel', method: 'put', data: { id, reason: value } })
  ElMessage.success('已取消')
  load()
}

function printOutbound(paper: 'A4' | 'A5' = 'A4') {
  try {
    const planTotal = lists.value.reduce((sum, row) => sum + Number(row.outboundNum || 0), 0)
    const pickedTotal = lists.value.reduce((sum, row) => sum + Number(row.pickingNum || 0), 0)
    printDocument({
      title: '出库单',
      code: header.value.code,
      paper,
      meta: [
        { label: '仓库', value: header.value.warehouseName },
        { label: '货主', value: header.value.ownerName },
        { label: '承运商', value: header.value.carrierName },
        { label: '出库类型', value: outTypeText(header.value.type) },
        { label: '计划出库', value: formatTime(header.value.planOutTime) },
        { label: '创建时间', value: formatTime(header.value.createTime) },
        { label: '收货人', value: header.value.receiverName },
        { label: '联系电话', value: header.value.receiverPhone },
        { label: '收货地址', value: header.value.receiverAddress }
      ],
      columns: [
        { key: 'index', label: '#', align: 'center', width: '5%' },
        { key: 'goodsCode', label: '货品编码', width: '15%' },
        { key: 'goodsName', label: '货品名称', width: '24%' },
        { key: 'outboundNum', label: '计划数量', align: 'right', width: '11%' },
        { key: 'pickingNum', label: '实拣数量', align: 'right', width: '11%' },
        { key: 'differenceNum', label: '差异', align: 'right', width: '10%' },
        { key: 'batchNo', label: '批次', width: '14%' },
        { key: 'statusText', label: '状态', align: 'center', width: '10%' }
      ],
      rows: lists.value.map((row, index) => ({
        ...row,
        index: index + 1,
        differenceNum: Number(row.outboundNum || 0) - Number(row.pickingNum || 0),
        statusText: header.value.status === 3 ? '已取消' : row.status === 2 ? '已分配' : '待分配'
      })),
      totals: [
        { label: '计划合计', value: planTotal },
        { label: '实拣合计', value: pickedTotal },
        { label: '差异合计', value: planTotal - pickedTotal }
      ],
      remark: header.value.remark,
      signatures: ['制单', '仓管', '承运人', '收货人']
    })
  } catch (error: any) {
    ElMessage.error(error?.message || '打印失败')
  }
}

onMounted(load)
</script>

<style scoped></style>
