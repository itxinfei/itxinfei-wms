import { request } from './request'
import { dbGet, dbSet } from './offline'

export interface QueueItem {
  id: string
  createdAt: number
  retries: number
  status: 'pending' | 'submitting' | 'failed' | 'conflict'
  payload: any
  message?: string
}

const KEY = 'pda.queue'
const MAX_RETRY = 3
const RETRY_DELAYS = [1000, 5000, 30000]
let retryTimer: any = null
let flushing: Promise<{ ok: number; fail: number; conflict: number; skipped: number }> | null = null

export async function getQueue(): Promise<QueueItem[]> {
  return (await dbGet<QueueItem[]>(KEY)) || []
}

async function save(items: QueueItem[]) {
  await dbSet(KEY, items)
}

export async function enqueue(payload: any): Promise<void> {
  const items = await getQueue()
  if (items.some(i => i.id === payload.clientSeq)) return
  items.push({ id: `${payload.clientSeq}`, createdAt: Date.now(), retries: 0, status: 'pending', payload })
  await save(items)
}

export async function removeQueueItem(id: string): Promise<void> {
  await save((await getQueue()).filter(i => i.id !== id))
}

export async function resetQueueItem(id: string): Promise<void> {
  const items = await getQueue()
  const target = items.find(i => i.id === id)
  if (target && target.status !== 'conflict') {
    target.retries = 0
    target.status = 'pending'
    target.message = ''
    await save(items)
  }
}

/** 串行上传；同一时刻只允许一个 flush，force=true 时忽略重试次数上限。 */
export async function flushQueue(force = false): Promise<{ ok: number; fail: number; conflict: number; skipped: number }> {
  if (flushing) return flushing
  flushing = doFlush(force)
  try {
    return await flushing
  } finally {
    flushing = null
  }
}

async function doFlush(force: boolean): Promise<{ ok: number; fail: number; conflict: number; skipped: number }> {
  const ordered = (await getQueue()).sort((a, b) => a.createdAt - b.createdAt)
  let ok = 0, fail = 0, conflict = 0, skipped = 0
  for (const item of ordered) {
    if (item.status === 'conflict') { conflict++; continue }
    if (!force && item.retries >= MAX_RETRY) { skipped++; continue }
    const current = await getQueue()
    const running = current.find(i => i.id === item.id)
    if (running) {
      running.status = 'submitting'
      await save(current)
    }
    try {
      await request({ url: '/pda/submit', method: 'POST', data: item.payload })
      await removeQueueItem(item.id)
      ok++
    } catch (e: any) {
      const message = e?.message || '提交失败'
      const conflictFlag = e?.code === 409 || e?.httpStatus === 409
        || String(message).includes('状态已变化') || String(message).includes('已被')
      const items = await getQueue()
      const target = items.find(i => i.id === item.id)
      if (target) {
        target.retries += 1
        target.message = message
        target.status = conflictFlag ? 'conflict' : 'failed'
        await save(items)
      }
      conflictFlag ? conflict++ : fail++
    }
  }
  if (fail > 0 && !force) scheduleRetry()
  return { ok, fail, conflict, skipped }
}

async function scheduleRetry() {
  if (retryTimer) return
  const next = (await getQueue())
    .filter(i => i.status === 'failed' && i.retries < MAX_RETRY)
    .sort((a, b) => a.retries - b.retries)[0]
  if (!next) return
  const delay = RETRY_DELAYS[Math.min(Math.max(next.retries - 1, 0), RETRY_DELAYS.length - 1)]
  retryTimer = setTimeout(async () => {
    retryTimer = null
    await flushQueue(false)
  }, delay)
}
