<template>
  <div class="wms-page">
    <div v-if="notFound" class="wms-panel">
      <el-empty description="盘点单不存在或已删除">
        <el-button type="primary" @click="router.push('/check')">返回盘点单列表</el-button>
      </el-empty>
    </div>
    <template v-else>
    <div class="wms-panel">
      <div class="wms-toolbar">
        <span class="wms-section-title">盘点单 {{ header.code }}</span>
        <el-tag size="small" type="warning">{{ statusText(header.status) }}</el-tag>
        <div class="wms-toolbar-right">
          <el-button @click="router.push('/check')">返回列表</el-button>
          <el-button v-if="header.status === 1" type="primary" @click="createTask">生成盘点任务</el-button>
        </div>
      </div>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="仓库">{{ header.warehouseName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="货主">{{ header.ownerName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="库区">{{ header.areaName || '全部' }}</el-descriptions-item>
        <el-descriptions-item label="盘点类型">{{ checkTypeText(header.type) }}</el-descriptions-item>
        <el-descriptions-item label="盘点维度">{{ checkDimensionText(header.dimension) }}</el-descriptions-item>
        <el-descriptions-item label="计划时间">{{ fmt(header.planCheckTime) }}</el-descriptions-item>
        <el-descriptions-item label="货品数">{{ header.goodsTotal ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="库位数">{{ header.locationTotal ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ header.remark || '—' }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="wms-panel">
      <div class="wms-section-title wms-section-title--gap">盘点任务</div>
      <el-table :data="tasks" border size="small">
        <el-table-column prop="code" label="任务号" min-width="200" />
        <el-table-column prop="type" label="轮次" min-width="80"><template #default="{ row }">{{ row.checkNum === 1 ? '初盘' : '复盘' }}</template></el-table-column>
        <el-table-column prop="areaName" label="库区" min-width="220" />
        <el-table-column prop="stockTotal" label="库存条数" min-width="100" align="right" />
        <el-table-column prop="checkTotal" label="已盘条数" min-width="100" align="right" />
        <el-table-column prop="differenceNum" label="差异数" min-width="90" align="right">
          <template #default="{ row }">{{ row.status === 0 ? '—' : row.differenceNum }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" min-width="90" align="center">
          <template #default="{ row }"><el-tag size="small" :type="['info','warning','success'][row.status]">{{ ['待盘点','盘点中','已完成'][row.status] }}</el-tag></template>
        </el-table-column>
      </el-table>
    </div>

    <div class="wms-panel">
      <div class="wms-section-title wms-section-title--gap">盘点清单</div>
      <el-table :data="lists" border size="small" max-height="420">
        <el-table-column prop="locationCode" label="库位" width="120" />
        <el-table-column prop="goodsCode" label="货品编码" width="140" />
        <el-table-column prop="goodsName" label="货品名称" min-width="160" />
        <el-table-column prop="batchNo" label="批次" width="120" />
        <el-table-column prop="stockNum" label="账面数量" width="100" align="right" />
        <el-table-column prop="checkNum" label="实盘数量" width="100" align="right">
          <template #default="{ row }">{{ row.checkNum ?? '—' }}</template>
        </el-table-column>
        <el-table-column prop="differenceNum" label="差异" width="90" align="right" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">{{ ['待盘','已盘','已复盘'][row.status] || '未知' }}</template>
        </el-table-column>
      </el-table>
    </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'

defineOptions({ name: 'CheckDetail' })
const route = useRoute()
const router = useRouter()
const header = ref<any>({})
const lists = ref<any[]>([])
const tasks = ref<any[]>([])
const notFound = ref(false)
const id = route.params.id
const fmt = (v?: string) => (v ? v.replace('T', ' ').slice(0, 16) : '—')
const statusText = (s: number) => ({ 1: '新建', 2: '一盘', 3: '一盘完成', 4: '复盘', 5: '复盘完成', 6: '已取消' } as any)[s] || '未知'
const checkTypeMap: Record<string, string> = { ALL: '全盘', PLAN: '计划盘点', TEMP: '临时盘点', all: '全盘' }
const checkDimensionMap: Record<string, string> = { GOODS: '货品', HP: '货品', OWNER: '货主', LOCATION: '库位' }
const checkTypeText = (v?: string) => (v ? checkTypeMap[v] || v : '—')
const checkDimensionText = (v?: string) => (v ? checkDimensionMap[v] || v : '—')
async function load() {
  try {
    const res: any = await request({ url: `/check/detail/${id}`, method: 'get' })
    header.value = res.data?.header || {}
    lists.value = res.data?.lists || []
    tasks.value = res.data?.checkTaskEntity2 ? [res.data.checkTaskEntity2] : []
    if (res.data?.checkTaskEntity1 && res.data.checkTaskEntity1.id !== res.data.checkTaskEntity2?.id) tasks.value.push(res.data.checkTaskEntity1)
  } catch {
    notFound.value = true
    header.value = {}
    lists.value = []
    tasks.value = []
  }
}
async function createTask() {
  const res: any = await request({ url: '/check/task', method: 'post', data: [id] })
  if (res.data?.errors?.length) ElMessage.warning(res.data.errors.join('；'))
  else ElMessage.success('已生成盘点任务')
  load()
}
onMounted(load)
</script>

<style scoped></style>
