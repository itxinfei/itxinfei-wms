import JsBarcode from 'jsbarcode'

export type BarcodeLabelSize = '60x40' | '50x30' | '100x150'

export interface BarcodeLabelItem {
  title: string
  subtitle?: string
  code: string
  barcode: string
  meta?: string[]
}

export interface BarcodeLabelOptions {
  size?: BarcodeLabelSize
  copies?: number
}

export const BARCODE_LABEL_SIZES: Record<BarcodeLabelSize, { widthMm: number; heightMm: number; label: string }> = {
  '60x40': { widthMm: 60, heightMm: 40, label: '60 × 40 mm' },
  '50x30': { widthMm: 50, heightMm: 30, label: '50 × 30 mm' },
  '100x150': { widthMm: 100, heightMm: 150, label: '100 × 150 mm' }
}

function escapeHtml(value: unknown): string {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;')
}

/** 13 位纯数字走 EAN13，其它走 CODE128；编码失败时退回 CODE128。 */
export function buildBarcodeSvg(value: string): { svg: string; format: string } {
  const text = String(value || '').trim()
  if (!text) {
    throw new Error('条码内容不能为空')
  }
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg') as unknown as SVGSVGElement
  const preferEan = /^\d{13}$/.test(text)
  const attempts = preferEan ? ['EAN13', 'CODE128'] : ['CODE128']
  let lastError: unknown
  for (const format of attempts) {
    try {
      JsBarcode(svg, text, {
        format,
        width: 1.6,
        height: 44,
        displayValue: true,
        fontSize: 14,
        margin: 2,
        background: '#ffffff',
        lineColor: '#000000'
      })
      return { svg: svg.outerHTML, format }
    } catch (error) {
      lastError = error
    }
  }
  throw lastError instanceof Error ? lastError : new Error('条码生成失败')
}

function labelHtml(item: BarcodeLabelItem, svg: string): string {
  const meta = (item.meta || []).filter(Boolean)
  return `<div class="label">
  <div class="label-head">${escapeHtml(item.title)}</div>
  ${item.subtitle ? `<div class="label-sub">${escapeHtml(item.subtitle)}</div>` : ''}
  ${meta.length ? `<div class="label-meta">${meta.map(line => `<span>${escapeHtml(line)}</span>`).join('')}</div>` : ''}
  <div class="label-code">${svg}</div>
</div>`
}

export function buildBarcodeLabelHtml(items: BarcodeLabelItem[], options: BarcodeLabelOptions = {}): string {
  const size = BARCODE_LABEL_SIZES[options.size || '60x40']
  const copies = Math.max(1, Math.min(50, Number(options.copies || 1)))
  if (!items.length) {
    throw new Error('没有可打印的条码')
  }
  const labels: string[] = []
  for (const item of items) {
    const { svg } = buildBarcodeSvg(item.barcode || item.code)
    for (let index = 0; index < copies; index += 1) {
      labels.push(labelHtml(item, svg))
    }
  }
  return `<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8" />
<title>条码标签</title>
<style>
  @page { size: ${size.widthMm}mm ${size.heightMm}mm; margin: 0; }
  * { box-sizing: border-box; }
  body { margin: 0; color: #111827; font-family: 'Noto Sans SC', 'PingFang SC', 'Microsoft YaHei', sans-serif; }
  .label {
    width: ${size.widthMm}mm;
    height: ${size.heightMm}mm;
    padding: 3mm 3.5mm;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    overflow: hidden;
    page-break-after: always;
    break-after: page;
  }
  .label:last-child { page-break-after: auto; break-after: auto; }
  .label-head { font-size: 12px; font-weight: 700; line-height: 1.25; word-break: break-all; }
  .label-sub { color: #4b5563; font-size: 9px; line-height: 1.3; word-break: break-all; }
  .label-meta { display: flex; flex-wrap: wrap; gap: 2px 10px; color: #6b7280; font-size: 8px; line-height: 1.3; }
  .label-code { flex: 1; min-height: 0; display: flex; align-items: center; justify-content: center; padding-top: 2mm; }
  .label-code svg { display: block; width: 100%; height: auto; max-height: 100%; }
  @media print { body { -webkit-print-color-adjust: exact; print-color-adjust: exact; } }
</style>
</head>
<body>${labels.join('')}</body>
</html>`
}

export function printBarcodeLabels(items: BarcodeLabelItem[], options: BarcodeLabelOptions = {}): void {
  const win = window.open('', '_blank', 'width=760,height=900')
  if (!win) {
    throw new Error('打印窗口被浏览器拦截，请允许本站弹窗后重试')
  }
  win.document.open()
  win.document.write(buildBarcodeLabelHtml(items, options))
  win.document.close()
  win.focus()
  win.onafterprint = () => win.close()
  window.setTimeout(() => win.print(), 80)
}
