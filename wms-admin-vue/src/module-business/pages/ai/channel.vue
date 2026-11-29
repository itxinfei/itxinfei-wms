<template>
  <SimpleCrud
    ref="crudRef"
    title="链路"
    add-text="新增链路"
    dialog-width="640px"
    :page-api="pageApi"
    :add-api="addApi"
    :update-api="updateApi"
    :delete-api="deleteApi"
    :columns="columns"
    :fields="fields"
    :filters="filters"
    :actions-width="200"
  >
    <template #toolbar>
      <span class="channel-hint">Key 只写不读，留空保持原值；保存后下一个对话生效</span>
    </template>
    <template #row-actions="{ row }">
      <el-button link type="primary" :loading="row.__testing" @click="testRow(row)">测试</el-button>
      <el-button link :type="row.enabled === 1 ? 'warning' : 'success'" :loading="row.__toggling" @click="toggleRow(row)">
        {{ row.enabled === 1 ? '停用' : '启用' }}
      </el-button>
    </template>
  </SimpleCrud>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import SimpleCrud from '@/components/simple-crud/index.vue'
import request from '@/utils/request_1'

const crudRef = ref<{ reload: () => void }>()

const pageApi = (params: any) => request.get('/ai/channel/page', { params })
const addApi = async (data: any) => {
  const res = await request.post('/ai/channel', data)
  await syncAiStatus()
  return res
}
const updateApi = async (data: any) => {
  const res = await request.put('/ai/channel', data)
  await syncAiStatus()
  return res
}
const deleteApi = async (params: any) => {
  const res = await request.delete('/ai/channel', { params })
  await syncAiStatus()
  return res
}

async function syncAiStatus() {
  try {
    const res: any = await request.get('/ai/status')
    window.dispatchEvent(new CustomEvent('wms:ai-status', { detail: { enabled: !!res.data?.enabled } }))
  } catch {
    // 状态同步失败不影响配置保存
  }
}

const filters = [{ prop: 'like_name', label: '通道名称', type: 'input' as const }]

const columns = [
  {
    prop: 'name',
    label: '通道',
    type: 'stack' as const,
    minWidth: 190,
    subFields: [{ prop: 'baseUrl' }]
  },
  { prop: 'model', label: '模型', minWidth: 150 },
  { prop: 'apiKeyMasked', label: '密钥', minWidth: 110 },
  { prop: 'priority', label: '优先级', minWidth: 70, align: 'center' as const },
  {
    prop: 'enabled',
    label: '启用',
    type: 'tag' as const,
    minWidth: 80,
    align: 'center' as const,
    map: { '1': '启用', '0': '停用' }
  },
  {
    prop: 'lastStatus',
    label: '最近状态',
    type: 'status' as const,
    minWidth: 90,
    align: 'center' as const,
    statusMap: {
      UP: { label: '可用', type: 'success' as const },
      DOWN: { label: '异常', type: 'danger' as const },
      UNKNOWN: { label: '未测', type: 'info' as const }
    }
  },
  { prop: 'lastCheckedTime', label: '最近检查', type: 'time' as const, minWidth: 120 }
]

const fields = [
  { prop: 'name', label: '通道名称', required: true, maxlength: 64 },
  {
    prop: 'provider',
    label: '协议',
    type: 'select' as const,
    defaultValue: 'openai',
    options: [
      { label: 'OpenAI 兼容', value: 'openai' },
      { label: '火山方舟', value: 'ark' },
      { label: 'Ollama', value: 'ollama' },
      { label: '自定义', value: 'custom' }
    ]
  },
  {
    prop: 'baseUrl',
    label: '地址',
    required: true,
    maxlength: 255,
    placeholder: '如 https://api.hcnsec.cn/v1'
  },
  { prop: 'model', label: '模型 ID', required: true, maxlength: 128 },
  {
    prop: 'apiKey',
    label: 'API Key',
    maxlength: 1024,
    placeholder: '留空保持原密钥'
  },
  { prop: 'priority', label: '优先级', type: 'number' as const, required: true, defaultValue: 10 },
  { prop: 'timeoutSeconds', label: '超时秒', type: 'number' as const, defaultValue: 60 },
  {
    prop: 'temperature',
    label: '温度',
    type: 'number' as const,
    precision: 2,
    defaultValue: 0.2
  },
  {
    prop: 'enabled',
    label: '状态',
    type: 'select' as const,
    defaultValue: 1,
    options: [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 }
    ]
  },
  { prop: 'remark', label: '备注', type: 'textarea' as const, maxlength: 255 }
]

async function testRow(row: any) {
  row.__testing = true
  try {
    const res: any = await request.post('/ai/channel/test', { id: row.id })
    const data = res.data || {}
    if (data.ok) {
      ElMessage.success(`连接成功，${data.costMs}ms`)
    } else {
      ElMessage.error(data.message || '连接失败')
    }
    crudRef.value?.reload()
  } catch {
    // 请求层已提示
  } finally {
    row.__testing = false
  }
}

async function toggleRow(row: any) {
  row.__toggling = true
  try {
    const enabled = row.enabled === 1 ? 0 : 1
    await request.put('/ai/channel', { id: row.id, enabled })
    await syncAiStatus()
    ElMessage.success(enabled === 1 ? '已启用' : '已停用')
    crudRef.value?.reload()
  } catch {
    // 请求层已提示
  } finally {
    row.__toggling = false
  }
}
</script>

<style scoped>
.channel-hint {
  font-size: var(--font-12);
  color: var(--wms-text-secondary);
  margin-right: var(--space-2);
}
</style>
