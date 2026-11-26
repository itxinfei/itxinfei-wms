export interface CsvColumn<T> {
  key: keyof T | string
  label: string
  format?: (row: T) => string | number | null | undefined
}

function cell(value: unknown) {
  let text = value === null || value === undefined ? '' : String(value)
  if (/^[=+@]/.test(text) || /^-[^\d.]/.test(text)) {
    text = `'${text}`
  }
  return `"${text.replace(/"/g, '""')}"`
}

/** 导出带 BOM 的 UTF-8 CSV，Excel 直接打开不乱码。 */
export function downloadCsv<T extends Record<string, any>>(
  filename: string,
  rows: T[],
  columns: CsvColumn<T>[]
) {
  const header = columns.map(column => cell(column.label)).join(',')
  const body = rows.map(row =>
    columns
      .map(column => cell(column.format ? column.format(row) : row[column.key as keyof T]))
      .join(',')
  )
  const blob = new Blob([`\ufeff${[header, ...body].join('\r\n')}`], {
    type: 'text/csv;charset=utf-8;'
  })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}
