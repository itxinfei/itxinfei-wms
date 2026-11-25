import { request } from './request'

export interface QueueItem {
  id: string
  createdAt: number
  retries: number
  status: 'pending' | 'failed' | 'conflict'
  payload: any
  message?: string
}

const KEY = 'pda.queue'
const MAX_RETRY = 3
const RETRY_DELAYS = [1000, 5000, 30000]
let retryTimer: any = null

export function getQueue(): QueueItem[] {
  return (uni.getStorageSync(KEY) || []) as QueueItem[]
}
function save(items: QueueItem[]) {
  uni.setStorageSync(KEY, items)
}
export function enqueue(payload: any) {
  const items = getQueue()
  items.push({ id: `${payload.clientSeq}`, createdAt: Date.now(), retries: 0, status: 'pending', payload })
  save(items)
}
export function removeQueueItem(id: string) {
  save(getQueue().filter(i => i.id !== id))
}
export function resetQueueItem(id: string) {
  const items = getQueue()
  const target = items.find(i => i.id === id)
  if (target && target.status !== 'conflict') {
    target.retries = 0
    target.status = 'pending'
    target.message = ''
    save(items)
  }
}

/** 串行上传；force=true 时忽略自动重试次数上限，供设置页手动重传。 */
export async function flushQueue(force = false): Promise<{ ok: number; fail: number; conflict: number; skipped: number }> {
  const ordered = getQueue().sort((a, b) => a.createdAt - b.createdAt)
  let ok = 0, fail = 0, conflict = 0, skipped = 0
  for (const item of ordered) {
    if (item.status === 'conflict') { conflict++; continue }
    if (!force && item.retries >= MAX_RETRY) { skipped++; continue }
    try {
      await request({ url: '/pda/submit', method: 'POST', data: item.payload })
      removeQueueItem(item.id)
      ok++
    } catch (e: any) {
      const message = e?.message || '提交失败'
      const conflictFlag = String(message).includes('状态已变化') || String(message).includes('已被')
      const current = getQueue()
      const target = current.find(i => i.id === item.id)
      if (target) {
        target.retries += 1
        target.message = message
        target.status = conflictFlag ? 'conflict' : 'failed'
        save(current)
      }
      conflictFlag ? conflict++ : fail++
    }
  }
  if (fail > 0 && !force) scheduleRetry(ordered)
  return { ok, fail, conflict, skipped }
}

function scheduleRetry(items: QueueItem[]) {
  if (retryTimer) return
  const next = getQueue()
    .filter(i => i.status === 'failed' && i.retries < MAX_RETRY)
    .sort((a, b) => a.retries - b.retries)[0]
  if (!next) return
  const delay = RETRY_DELAYS[Math.min(next.retries - 1, RETRY_DELAYS.length - 1)]
  retryTimer = setTimeout(async () => {
    retryTimer = null
    await flushQueue(false)
  }, delay)
}
