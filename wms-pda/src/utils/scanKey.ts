// 手持机物理扫描键兼容：多数设备默认把扫描结果模拟成键盘输入 + 回车。
// 这里按“连续快速按键”识别扫描流，避免把人工逐字输入误判成扫码。
const MIN_LENGTH = 3
const MAX_DURATION_MS = 800

let buffer = ''
let firstAt = 0
let lastAt = 0
let lastTarget: EventTarget | null = null

function push(code: string, at: number) {
  if (!buffer || at - lastAt > 120) {
    buffer = ''
    firstAt = at
  }
  buffer += code
  lastAt = at
}

function clearFocusedInput() {
  const el = lastTarget as HTMLElement | null
  if (!el || el.tagName !== 'INPUT' && el.tagName !== 'TEXTAREA') return
  ;(el as HTMLInputElement).value = ''
  el.dispatchEvent(new Event('input', { bubbles: true }))
  el.dispatchEvent(new Event('change', { bubbles: true }))
}

export function installScanKey() {
  if (typeof window === 'undefined') return
  const w = window as any
  if (w.__xfScanKeyInstalled) return
  w.__xfScanKeyInstalled = true

  window.addEventListener('keydown', (event: KeyboardEvent) => {
    if (event.key === 'Escape') {
      buffer = ''
      return
    }
    const now = Date.now()
    lastTarget = event.target
    if (event.key === 'Enter') {
      const value = buffer.trim()
      const fast = firstAt > 0 && now - firstAt <= MAX_DURATION_MS
      buffer = ''
      firstAt = 0
      if (value.length >= MIN_LENGTH && fast) {
        event.preventDefault()
        clearFocusedInput()
        window.dispatchEvent(new CustomEvent('xf-scan', { detail: { code: value } }))
      }
      return
    }
    if (event.key.length === 1) push(event.key, now)
  })
}

export function onScan(handler: (code: string) => void) {
  if (typeof window === 'undefined') return () => {}
  const listener = (event: Event) => handler(((event as CustomEvent).detail?.code || '').trim())
  window.addEventListener('xf-scan', listener)
  return () => window.removeEventListener('xf-scan', listener)
}
