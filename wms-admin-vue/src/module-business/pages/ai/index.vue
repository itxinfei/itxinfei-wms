<template>
  <div class="wms-page">
    <div class="wms-panel head">
      <div>
        <span class="title">仓储智能助手</span>
        <el-tag size="small" :type="status.enabled ? 'success' : 'info'" class="status-tag">
          {{ status.enabled ? '已启用' : '未启用（仅展示与审计可用）' }}
        </el-tag>
        <span class="meta">供应商 {{ status.provider || '-' }} / 模型 {{ status.model || '-' }}</span>
      </div>
      <div class="quota">
        <span>租户额度 {{ quota.tenantUsed ?? 0 }}/{{ quota.tenantQuota ?? 0 }}</span>
        <span>我的额度 {{ quota.userUsed ?? 0 }}/{{ quota.userQuota ?? 0 }}</span>
      </div>
    </div>

    <div class="layout">
      <div class="chat wms-panel">
        <div ref="chatBox" class="messages">
          <div v-if="!messages.length" class="empty">
            <el-empty description="可以问库存、待办、异常单据、空闲库位，我不会直接改数据" :image-size="80" />
          </div>
          <div v-for="(m, i) in messages" :key="i" :class="['msg', m.role]">
            <div class="bubble">
              <pre>{{ m.content }}</pre>
              <div v-if="m.role === 'assistant'" class="disclaimer">AI 生成，需人工复核</div>
              <div v-if="m.sources?.length" class="sources">来源：{{ m.sources.join('、') }}</div>
            </div>
          </div>
        </div>
        <div class="quick">
          <el-button v-for="q in quickQuestions" :key="q" size="small" plain @click="send(q)">{{ q }}</el-button>
        </div>
        <div class="editor">
          <el-input v-model="question" type="textarea" :rows="2" placeholder="输入问题，Enter 发送，Shift+Enter 换行" @keydown.enter.exact.prevent="send()" />
          <el-button type="primary" :loading="sending" @click="send()">发送</el-button>
          <el-button @click="newChat">新会话</el-button>
        </div>
      </div>

      <div class="side wms-panel">
        <div class="wms-toolbar"><span class="title">调用审计</span><div class="wms-toolbar-right"><el-button size="small" @click="loadLogs">刷新</el-button></div></div>
        <el-table :data="logs" border size="small" max-height="520">
          <el-table-column prop="createTime" label="时间" width="130"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
          <el-table-column label="场景" width="80">
          <template #default="{ row }">{{ sceneText(row.scene) }}</template>
        </el-table-column>
          <el-table-column prop="status" label="状态" width="80">
            <template #default="{ row }">
              <el-tag size="small" effect="plain" :type="row.status === 'SUCCESS' ? 'success' : 'danger'">
                {{ row.status === 'SUCCESS' ? '成功' : row.status === 'FAILED' ? '失败' : row.status || '—' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="question" label="问题" min-width="150" show-overflow-tooltip />
          <el-table-column prop="costMs" label="耗时ms" width="70" align="right">
            <template #default="{ row }">{{ row.costMs ?? '—' }}</template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'

defineOptions({ name: 'AiAssistant' })
const status = ref<any>({})
const quota = ref<any>({})
const logs = ref<any[]>([])
const messages = ref<any[]>([])
const question = ref('')
const sending = ref(false)
const conversationId = ref('')
const chatBox = ref<HTMLElement>()
const quickQuestions = ['今天有哪些待办？', '哪些单据异常？', '当前库存情况', '有哪些空闲库位？', '今日运营日报']
const fmt = (v?: string) => (v ? v.replace('T', ' ').slice(0, 16) : '—')
const sceneText = (v?: string) => {
  if (!v) return '—'
  return ({ chat: '对话', assistant: '助手', report: '报表' } as Record<string, string>)[v] || v
}

async function load() {
  const [s, q, l]: any = await Promise.all([
    request({ url: '/ai/status', method: 'get' }),
    request({ url: '/ai/quota', method: 'get' }),
    request({ url: '/ai/log/page', method: 'get', params: { current: 1, size: 50 } })
  ])
  status.value = s.data || {}
  quota.value = q.data || {}
  logs.value = l.data?.records || []
}
async function loadLogs() {
  const l: any = await request({ url: '/ai/log/page', method: 'get', params: { current: 1, size: 50 } })
  logs.value = l.data?.records || []
}
async function send(text?: string) {
  const q = (text ?? question.value).trim()
  if (!q || sending.value) return
  messages.value.push({ role: 'user', content: q })
  question.value = ''
  sending.value = true
  try {
    const res: any = await request({ url: '/ai/chat', method: 'post', data: { scene: 'assistant', question: q, conversationId: conversationId.value } })
    conversationId.value = res.data?.conversationId || conversationId.value
    messages.value.push({ role: 'assistant', content: res.data?.answer || '（无回答）', sources: res.data?.sources || [] })
    load()
  } catch (e: any) {
    messages.value.push({ role: 'assistant', content: e?.message || 'AI 暂不可用' })
  } finally {
    sending.value = false
    await nextTick()
    if (chatBox.value) chatBox.value.scrollTop = chatBox.value.scrollHeight
  }
}
onMounted(load)
function newChat() {
  conversationId.value = ''
  messages.value = []
}
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.status-tag { margin-left: var(--space-2); }
.title { font-size: 15px; font-weight: 600; }
.meta { margin-left: 12px; font-size: 12px; color: #909399; }
.quota { display: flex; gap: 18px; font-size: 12px; color: #606266; }
.layout { display: grid; grid-template-columns: minmax(0, 1fr) 560px; gap: 12px; }
.chat { display: flex; flex-direction: column; height: 640px; }
.messages { flex: 1; overflow: auto; padding: 4px; }
.empty { padding-top: 80px; }
.msg { display: flex; margin-bottom: 12px; }
.msg.user { justify-content: flex-end; }
.bubble { max-width: 78%; background: #f4f6f8; border-radius: 4px; padding: 10px 12px; }
.msg.user .bubble { background: #e8f1ff; }
.bubble pre { margin: 0; white-space: pre-wrap; word-break: break-word; font-family: inherit; font-size: 13px; line-height: 1.6; }
.sources { margin-top: 8px; font-size: 12px; color: #909399; }
.disclaimer { margin-top: 8px; font-size: 12px; color: #b45309; }
.quick { display: flex; flex-wrap: wrap; gap: 8px; padding: 8px 0; }
.editor { display: flex; gap: 8px; align-items: flex-end; }
.side { display: flex; flex-direction: column; gap: 8px; }
</style>
