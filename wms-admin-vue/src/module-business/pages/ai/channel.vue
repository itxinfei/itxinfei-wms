<template>
  <SimpleCrud
    ref="crudRef"
    title="链路"
    add-text="新增链路"
    dialog-width="760px"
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
      <span class="channel-hint">选厂商预设自动填协议和地址；Key 只写不读；模型可手填或从上游拉取</span>
    </template>
    <template #field-model="{ form }">
      <div class="model-field">
        <el-select
          v-model="form.model"
          filterable
          allow-create
          default-first-option
          placeholder="选择或直接输入模型 ID"
          class="model-select"
        >
          <el-option v-for="item in modelOptions(form)" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button :loading="fetchingModel" @click="fetchModels(form)">拉取模型</el-button>
      </div>
      <div v-if="modelHintOf(form)" class="field-hint">{{ modelHintOf(form) }}</div>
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
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import SimpleCrud from '@/components/simple-crud/index.vue'
import request from '@/utils/request_1'

const crudRef = ref<{ reload: () => void }>()
const providers = ref<any[]>([])
const fetchedModels = ref<string[]>([])
const fetchedProvider = ref('')
const fetchingModel = ref(false)

const providerMap = computed<Record<string, any>>(() => {
  const map: Record<string, any> = {}
  providers.value.forEach(item => {
    map[item.id] = item
  })
  return map
})

const providerOptions = computed(() => {
  if (providers.value.length) {
    return providers.value.map(item => ({
      label: item.name,
      value: item.id
    }))
  }
  return [
    { label: 'OpenAI 兼容', value: 'custom' },
    { label: 'Anthropic Claude', value: 'anthropic' },
    { label: 'hcnsec 中转站', value: 'hcnsec' }
  ]
})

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
    minWidth: 210,
    subFields: [{ prop: 'providerName' }, { prop: 'baseUrl' }],
    subSeparator: ' · '
  },
  { prop: 'model', label: '模型', minWidth: 150 },
  { prop: 'apiKeyMasked', label: '密钥', minWidth: 100 },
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

const fields = computed(() => [
  { prop: 'name', label: '通道名称', required: true, maxlength: 64, placeholder: '例如 OpenRouter 免费 / hcnsec 备用' },
  {
    prop: 'provider',
    label: '厂商',
    type: 'select' as const,
    required: true,
    filterable: true,
    options: providerOptions.value,
    placeholder: '选择厂商预设',
    onChange: (value: any, form: Record<string, any>) => applyProvider(form, value)
  },
  {
    prop: 'protocol',
    label: '协议',
    type: 'select' as const,
    required: true,
    options: [
      { label: 'OpenAI Chat Completions', value: 'openai' },
      { label: 'Anthropic Messages', value: 'anthropic' },
      { label: 'Azure OpenAI', value: 'azure' }
    ],
    defaultValue: 'openai'
  },
  {
    prop: 'baseUrl',
    label: '地址',
    required: true,
    maxlength: 255,
    placeholder: '选厂商后自动填，也可手动改成中转站 /v1 根地址'
  },
  { prop: 'model', label: '模型', type: 'slot' as const, required: true },
  {
    prop: 'apiKey',
    label: 'API Key',
    maxlength: 1024,
    placeholder: '留空保持原密钥；本地 Ollama / vLLM 可留空'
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
])

function applyProvider(form: Record<string, any>, providerId: string) {
  const preset = providerMap.value[providerId]
  if (!preset) {
    return
  }
  form.protocol = preset.protocol || 'openai'
  form.baseUrl = preset.baseUrl || ''
  form.model = preset.defaultModel || ''
  fetchedProvider.value = ''
  fetchedModels.value = []
}

function modelOptions(form: Record<string, any>) {
  const preset = providerMap.value[form.provider]
  const presetModels = preset?.defaultModel ? [preset.defaultModel] : []
  const fetched = fetchedProvider.value === form.provider ? fetchedModels.value : []
  return [...new Set([...presetModels, ...fetched])]
}

function modelHintOf(form: Record<string, any>) {
  return providerMap.value[form.provider]?.modelHint || ''
}

async function fetchModels(form: Record<string, any>) {
  if (!form.baseUrl) {
    ElMessage.warning('先填通道地址')
    return
  }
  fetchingModel.value = true
  try {
    const res: any = await request.post('/ai/channel/models', {
      id: form.id,
      provider: form.provider,
      protocol: form.protocol,
      baseUrl: form.baseUrl,
      apiKey: form.apiKey,
      model: form.model
    })
    const data = res.data || {}
    if (data.ok) {
      fetchedProvider.value = form.provider
      fetchedModels.value = data.models || []
      if (!form.model && fetchedModels.value.length) {
        form.model = fetchedModels.value[0]
      }
      ElMessage.success(data.message || '已拉取模型列表')
    } else {
      ElMessage.warning(data.message || '拉取失败，请手填模型 ID')
    }
  } catch {
    // 请求层已提示
  } finally {
    fetchingModel.value = false
  }
}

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

onMounted(async () => {
  try {
    const res: any = await request.get('/ai/channel/providers')
    providers.value = res.data || []
  } catch {
    // 预设加载失败时仍可用兜底选项
  }
})
</script>

<style scoped>
.channel-hint {
  font-size: var(--font-12);
  color: var(--wms-text-secondary);
  margin-right: var(--space-2);
}

.model-field {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  width: 100%;
  min-width: 0;
}

.model-select {
  flex: 1 1 0;
  min-width: 0;
}

.field-hint {
  margin-top: var(--space-1);
  font-size: var(--font-12);
  line-height: var(--line-18);
  color: var(--wms-text-secondary);
}
</style>
