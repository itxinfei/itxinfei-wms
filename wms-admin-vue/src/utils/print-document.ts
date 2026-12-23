export type PrintAlign = 'left' | 'right' | 'center'
export type PrintPaper = 'A4' | 'A5'

export interface PrintColumn {
  key: string
  label: string
  align?: PrintAlign
  width?: string
}

export interface PrintMeta {
  label: string
  value?: string | number | null
}

export interface PrintTotal {
  label: string
  value?: string | number | null
}

export interface PrintOptions {
  title: string
  code: string
  paper?: PrintPaper
  meta: PrintMeta[]
  columns: PrintColumn[]
  rows: Record<string, any>[]
  totals?: PrintTotal[]
  remark?: string
  signatures?: string[]
}

function escapeHtml(value: unknown): string {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;')
}

function cellValue(value: unknown): string {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  if (typeof value === 'number') {
    return Number.isInteger(value) ? String(value) : value.toLocaleString('zh-CN', { maximumFractionDigits: 3 })
  }
  return String(value)
}

function tableRow(cells: string[], tag: 'td' | 'th', columns: PrintColumn[]): string {
  return `<tr>${cells
    .map((cell, index) => {
      const column = columns[index]
      const style = column?.width ? ` style="width:${escapeHtml(column.width)}"` : ''
      const align = column?.align ? ` class="align-${column.align}"` : ''
      return `<${tag}${style}${align}>${cell}</${tag}>`
    })
    .join('')}</tr>`
}

export function buildPrintHtml(options: PrintOptions): string {
  const paper = options.paper === 'A5' ? 'A5' : 'A4'
  const pageSize = paper === 'A5' ? 'A5 portrait' : 'A4 portrait'
  const pageMargin = paper === 'A5' ? '8mm' : '12mm'
  const bodyClass = paper === 'A5' ? ' class="paper-a5"' : ''
  const columns = options.columns
  const head = tableRow(columns.map(column => escapeHtml(column.label)), 'th', columns)
  const body = options.rows.length
    ? options.rows
        .map(row => tableRow(columns.map(column => escapeHtml(cellValue(row[column.key]))), 'td', columns))
        .join('')
    : `<tr><td class="empty" colspan="${columns.length}">无明细</td></tr>`
  const meta = options.meta
    .map(item => `<div class="meta-item"><span>${escapeHtml(item.label)}</span><b>${escapeHtml(cellValue(item.value))}</b></div>`)
    .join('')
  const totals = (options.totals || [])
    .map(item => `<div class="total-item"><span>${escapeHtml(item.label)}</span><b>${escapeHtml(cellValue(item.value))}</b></div>`)
    .join('')
  const signatures = (options.signatures || ['制单', '仓管', '交接人', '日期'])
    .map(item => `<div class="sign-item"><span>${escapeHtml(item)}：</span><i></i></div>`)
    .join('')

  return `<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8" />
<title>${escapeHtml(options.title)} ${escapeHtml(options.code)}</title>
<style>
  @page { size: ${pageSize}; margin: ${pageMargin}; }
  * { box-sizing: border-box; }
  body { margin: 0; color: #111827; font-family: 'Noto Sans SC', 'PingFang SC', 'Microsoft YaHei', sans-serif; font-size: 12px; line-height: 1.5; }
  .doc { width: 100%; }
  .head { display: flex; align-items: flex-start; justify-content: space-between; padding-bottom: 14px; border-bottom: 2px solid #111827; }
  .brand { display: flex; align-items: baseline; gap: 8px; }
  .brand-mark { font-size: 20px; font-weight: 700; letter-spacing: 2px; }
  .brand-name { font-size: 12px; color: #4b5563; }
  .title { text-align: right; }
  .title h1 { margin: 0; font-size: 22px; letter-spacing: 4px; }
  .title p { margin: 4px 0 0; font-size: 12px; color: #4b5563; }
  .meta { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 6px 18px; padding: 12px 0; border-bottom: 1px solid #d1d5db; }
  .meta-item { display: flex; gap: 6px; min-width: 0; }
  .meta-item span { flex: 0 0 auto; color: #6b7280; }
  .meta-item b { font-weight: 500; word-break: break-all; }
  table { width: 100%; margin-top: 12px; border-collapse: collapse; table-layout: fixed; }
  th, td { border: 1px solid #9ca3af; padding: 6px 5px; vertical-align: top; word-break: break-word; }
  th { background: #f3f4f6; font-weight: 600; text-align: center; font-size: 11px; }
  thead { display: table-header-group; }
  tr { page-break-inside: avoid; }
  .align-right { text-align: right; }
  .align-center { text-align: center; }
  .align-left { text-align: left; }
  .empty { height: 60px; text-align: center; color: #6b7280; }
  .totals { display: flex; justify-content: flex-end; gap: 22px; padding: 10px 0; border-bottom: 1px solid #d1d5db; }
  .total-item { display: flex; gap: 8px; }
  .total-item span { color: #6b7280; }
  .totals b { font-size: 14px; }
  .remark { margin-top: 10px; min-height: 34px; }
  .remark span { color: #6b7280; }
  .sign { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 18px; margin-top: 34px; }
  .sign-item { display: flex; align-items: flex-end; gap: 6px; }
  .sign-item i { flex: 1; border-bottom: 1px solid #111827; height: 18px; }
  .foot { margin-top: 20px; color: #9ca3af; font-size: 10px; text-align: right; }
  body.paper-a5 { font-size: 10px; }
  body.paper-a5 .head { padding-bottom: 8px; }
  body.paper-a5 .brand-mark { font-size: 16px; }
  body.paper-a5 .brand-name { font-size: 10px; }
  body.paper-a5 .title h1 { font-size: 18px; letter-spacing: 3px; }
  body.paper-a5 .title p { font-size: 10px; }
  body.paper-a5 .meta { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 4px 12px; padding: 8px 0; }
  body.paper-a5 table { margin-top: 8px; }
  body.paper-a5 th, body.paper-a5 td { padding: 3px 3px; }
  body.paper-a5 th, body.paper-a5 td { font-size: 9px; }
  body.paper-a5 th { font-size: 10px; }
  body.paper-a5 .totals { gap: 12px; padding: 7px 0; }
  body.paper-a5 .totals b { font-size: 12px; }
  body.paper-a5 .remark { margin-top: 6px; min-height: 26px; }
  body.paper-a5 .sign { margin-top: 18px; gap: 10px; }
  body.paper-a5 .foot { margin-top: 10px; }
</style>
</head>
<body${bodyClass}>
<div class="doc">
  <div class="head">
    <div class="brand"><span class="brand-mark">心飞 WMS</span><span class="brand-name">仓储作业单据</span></div>
    <div class="title"><h1>${escapeHtml(options.title)}</h1><p>单号：${escapeHtml(options.code)}</p></div>
  </div>
  <div class="meta">${meta}</div>
  <table>
    <thead>${head}</thead>
    <tbody>${body}</tbody>
  </table>
  ${totals ? `<div class="totals">${totals}</div>` : ''}
  <p class="remark"><span>备注：</span>${escapeHtml(options.remark || '—')}</p>
  <div class="sign">${signatures}</div>
  <div class="foot">打印时间：${escapeHtml(new Date().toLocaleString('zh-CN', { hour12: false }))}</div>
</div>
</body>
</html>`
}

export function printDocument(options: PrintOptions): void {
  const win = window.open('', '_blank', 'width=900,height=1200')
  if (!win) {
    throw new Error('打印窗口被浏览器拦截，请允许本站弹窗后重试')
  }
  win.document.open()
  win.document.write(buildPrintHtml(options))
  win.document.close()
  win.focus()
  win.onafterprint = () => win.close()
  window.setTimeout(() => win.print(), 80)
}
