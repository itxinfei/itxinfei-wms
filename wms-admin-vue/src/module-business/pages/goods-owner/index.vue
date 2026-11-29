<template>
  <SimpleCrud
    title="货主"
    :page-api="getOwnerList"
    :add-api="addOwner"
    :update-api="updateOwner"
    :delete-api="deleteOwner"
    :columns="columns"
    :fields="fields"
    :actions-width="200"
    dialog-width="600px"
  >
    <template #row-actions="{ row }">
      <el-button link type="primary" @click="openAuth(row)">授权库位</el-button>
    </template>
  </SimpleCrud>

  <el-dialog
    v-model="authVisible"
    :title="`货主授权：${authOwner?.name || ''}`"
    width="860px"
    destroy-on-close
  >
    <div class="auth-grid">
      <div class="auth-panel">
        <div class="panel-title">
          已授权库位
          <span class="panel-count">{{ authRows.length }}</span>
        </div>
        <el-table v-loading="authLoading" :data="authRows" border size="small" max-height="380">
          <el-table-column prop="warehouseName" label="仓库" min-width="100" show-overflow-tooltip />
          <el-table-column prop="areaName" label="库区" min-width="100" show-overflow-tooltip />
          <el-table-column prop="locationCode" label="库位" min-width="110" show-overflow-tooltip />
          <el-table-column label="操作" width="70">
            <template #default="{ row }">
              <el-button link type="danger" @click="removeAuth(row)">移除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无授权库位" :image-size="60" />
          </template>
        </el-table>
      </div>

      <div class="auth-panel">
        <div class="panel-title">新增授权</div>
        <el-select
          v-model="authWarehouseId"
          placeholder="选择仓库"
          clearable
          class="auth-select"
          @change="loadAuthTree"
        >
          <el-option
            v-for="item in warehouses"
            :key="String(item.id)"
            :label="`${item.code} ${item.name}`"
            :value="item.id"
          />
        </el-select>
        <div v-loading="treeLoading" class="tree-box">
          <el-tree
            v-if="authTree.length"
            ref="treeRef"
            :data="authTree"
            node-key="value"
            show-checkbox
            default-expand-all
            :props="{ label: 'label', children: 'children' }"
            @check="refreshSelectedCount"
          />
          <el-empty v-else description="请选择仓库后选择库位" :image-size="60" />
        </div>
        <div class="tree-footer">
          已选 <strong>{{ selectedCount }}</strong> 个库位
          <el-button type="primary" size="small" :loading="batchLoading" :disabled="selectedCount === 0" @click="batchAuthorize">
            批量授权
          </el-button>
        </div>
      </div>
    </div>
    <template #footer>
      <el-button @click="authVisible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import SimpleCrud from '@/components/simple-crud/index.vue'
import {
  addOwner,
  batchOwnerLocation,
  deleteOwner,
  deleteOwnerLocation,
  getOwnerList,
  getOwnerLocationList,
  getTreeList,
  updateOwner
} from '@/module-business/api/owner'
import { getAllWarehouse } from '@/module-base/api/warehouse'

defineOptions({ name: 'GoodsOwner' })

const columns = [
  { prop: 'code', label: '货主编码 / 名称', minWidth: 190, type: 'stack' as const, subFields: [{ prop: 'name' }] },
  { prop: 'personName', label: '联系人', width: 90 },
  { prop: 'phone', label: '联系电话', width: 110 },
  { prop: 'address', label: '地址', minWidth: 120 },
  { prop: 'settleType', label: '结算方式', width: 80 },
  { prop: 'allocationStrategy', label: '出库分配', width: 100, type: 'tag' as const, map: { FEFO: '效期优先', FIFO: '先进先出' } },
  { prop: 'status', label: '状态', width: 80, align: 'center' as const, type: 'tag' as const, map: { 1: '启用', 0: '停用' } }
]

const fields = [
  { prop: 'code', label: '货主编码', required: true, maxlength: 50 },
  { prop: 'name', label: '货主名称', required: true, maxlength: 100 },
  { prop: 'personName', label: '联系人', maxlength: 50 },
  { prop: 'phone', label: '联系电话', maxlength: 20 },
  { prop: 'address', label: '地址', maxlength: 255 },
  { prop: 'settleType', label: '结算方式', maxlength: 50 },
  {
    prop: 'allocationStrategy',
    label: '出库分配',
    type: 'select' as const,
    required: true,
    defaultValue: 'FEFO',
    options: [
      { label: '效期优先 FEFO', value: 'FEFO' },
      { label: '先进先出 FIFO', value: 'FIFO' }
    ]
  },
  { prop: 'status', label: '状态', type: 'switch' as const },
  { prop: 'remark', label: '备注', type: 'textarea' as const, maxlength: 255 }
]

const authVisible = ref(false)
const authOwner = ref<any>(null)
const authRows = ref<any[]>([])
const authLoading = ref(false)
const warehouses = ref<any[]>([])
const authWarehouseId = ref<any>('')
const authTree = ref<any[]>([])
const treeLoading = ref(false)
const treeRef = ref<any>()
const selectedCount = ref(0)
const batchLoading = ref(false)

async function openAuth(owner: any) {
  authOwner.value = owner
  authVisible.value = true
  authRows.value = []
  authWarehouseId.value = ''
  authTree.value = []
  selectedCount.value = 0
  await Promise.all([loadAuthRows(), loadWarehouses()])
}

async function loadAuthRows() {
  if (!authOwner.value) {
    return
  }
  authLoading.value = true
  try {
    const res: any = await getOwnerLocationList({
      ownerId: authOwner.value.id,
      current: 1,
      size: 200
    })
    authRows.value = res.data?.records || []
  } finally {
    authLoading.value = false
  }
}

async function loadWarehouses() {
  if (warehouses.value.length) {
    return
  }
  const res: any = await getAllWarehouse({})
  warehouses.value = res.data || []
}

async function loadAuthTree() {
  authTree.value = []
  selectedCount.value = 0
  if (!authWarehouseId.value) {
    return
  }
  treeLoading.value = true
  try {
    const res: any = await getTreeList(String(authWarehouseId.value))
    authTree.value = res.data || []
    await nextTick()
    const authorized = authRows.value
      .filter(item => String(item.warehouseId) === String(authWarehouseId.value))
      .map(item => String(item.locationId))
    treeRef.value?.setCheckedKeys(authorized)
    refreshSelectedCount()
  } finally {
    treeLoading.value = false
  }
}

function leafNodes() {
  const nodes = treeRef.value?.getCheckedNodes(true) || []
  return nodes.filter((node: any) => (node.children || []).length === 0)
}

function areaIdOf(locationId: any) {
  const area = authTree.value.find((item: any) =>
    (item.children || []).some((child: any) => String(child.value) === String(locationId))
  )
  return area?.value ?? ''
}

function refreshSelectedCount() {
  selectedCount.value = leafNodes().length
}

async function batchAuthorize() {
  const nodes = leafNodes()
  if (!nodes.length) {
    ElMessage.warning('请选择要授权的库位')
    return
  }
  batchLoading.value = true
  try {
    const idStrArray = nodes.map((node: any) => {
      const areaId = areaIdOf(node.value)
      return `${authWarehouseId.value},${areaId},${node.value}`
    })
    const res: any = await batchOwnerLocation({
      ownerId: authOwner.value.id,
      idStrArray
    })
    const added = Number(res.data?.added || 0)
    ElMessage.success(added > 0 ? `已新增授权 ${added} 个库位` : '所选库位已全部授权')
    await loadAuthRows()
    refreshSelectedCount()
  } finally {
    batchLoading.value = false
  }
}

async function removeAuth(row: any) {
  try {
    await ElMessageBox.confirm(`确认移除库位「${row.locationCode}」的授权？`, '提示', {
      type: 'warning',
      confirmButtonText: '移除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await deleteOwnerLocation({ id: row.id })
  ElMessage.success('已移除')
  await loadAuthRows()
  if (authWarehouseId.value) {
    loadAuthTree()
  }
}
</script>

<style scoped>
.auth-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
}
.auth-panel {
  border: 1px solid #eef2f7;
  border-radius: 8px;
  padding: 12px;
  min-width: 0;
}
.panel-title {
  font-size: 13px;
  font-weight: 600;
  color: #374151;
  margin-bottom: 10px;
}
.panel-count {
  margin-left: 6px;
  color: #8a94a6;
  font-weight: 400;
}
.auth-select {
  width: 100%;
  margin-bottom: 10px;
}
.tree-box {
  min-height: 260px;
  max-height: 320px;
  overflow: auto;
  border: 1px solid #eef2f7;
  border-radius: 6px;
  padding: 8px;
}
.tree-footer {
  margin-top: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: #6b7280;
}
.tree-footer strong {
  color: #2563eb;
}
</style>
