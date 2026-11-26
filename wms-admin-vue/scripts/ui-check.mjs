import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import stylelint from 'stylelint'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const baselinePath = path.join(root, '.ui-guard-baseline.json')
const update = process.argv.includes('--update-baseline')
const files = 'src/**/*.{vue,scss,css}'

const styleReport = await stylelint.lint({
  files,
  cwd: root,
  configFile: path.join(root, 'stylelint.config.cjs'),
  formatter: 'json'
})
const reports = JSON.parse(styleReport.report || '[]')

const parseErrors = reports.flatMap(item =>
  (item.parseErrors || []).map(error => ({ file: item.source, ...error }))
)
if (parseErrors.length) {
  console.error('UI guard: 样式文件解析失败，先修语法')
  parseErrors.slice(0, 10).forEach(error => console.error(`  ${rel(error.file)}: ${error.text}`))
  process.exit(1)
}

const lineCache = new Map()
function sourceLine(file, line) {
  if (!lineCache.has(file)) {
    lineCache.set(file, fs.readFileSync(file, 'utf8').split(/\r?\n/))
  }
  return lineCache.get(file)[line - 1] || ''
}

function rel(file) {
  return path.relative(root, file).replaceAll('\\', '/')
}

function normalize(value) {
  return value.trim().replace(/\s+/g, ' ')
}

const styleMap = new Map()
for (const item of reports) {
  for (const warning of item.warnings || []) {
    const key = [rel(item.source), warning.rule, normalize(sourceLine(item.source, warning.line))].join('|')
    styleMap.set(key, (styleMap.get(key) || 0) + 1)
  }
}

function walk(dir) {
  const entries = fs.readdirSync(dir, { withFileTypes: true })
  for (const entry of entries) {
    const full = path.join(dir, entry.name)
    if (entry.isDirectory()) {
      if (['node_modules', 'dist', '.git'].includes(entry.name)) continue
      walk(full)
    } else if (entry.name.endsWith('.vue')) {
      const raw = fs.readFileSync(full, 'utf8')
      const inline = (raw.match(/\sstyle\s*=/g) || []).length
      const tables = (raw.match(/<el-table[\s>]/g) || []).length
      if (inline) inlineMap.set(rel(full), inline)
      if (tables && rel(full) !== 'src/components/simple-crud/index.vue') tableMap.set(rel(full), tables)
    }
  }
}
const inlineMap = new Map()
const tableMap = new Map()
walk(path.join(root, 'src'))

const current = {
  version: 1,
  style: Object.fromEntries([...styleMap.entries()].sort()),
  inline: Object.fromEntries([...inlineMap.entries()].sort()),
  elTable: Object.fromEntries([...tableMap.entries()].sort())
}

if (update) {
  fs.writeFileSync(baselinePath, `${JSON.stringify(current, null, 2)}\n`, 'utf8')
  console.log(`基线已更新: ${path.relative(root, baselinePath)}`)
  console.log(`  样式违规 ${styleMap.size} 类 / ${[...styleMap.values()].reduce((a, b) => a + b, 0)} 处`)
  console.log(`  内联 style ${inlineMap.size} 文件 / ${[...inlineMap.values()].reduce((a, b) => a + b, 0)} 处`)
  console.log(`  直写 el-table ${tableMap.size} 文件 / ${[...tableMap.values()].reduce((a, b) => a + b, 0)} 处`)
  process.exit(0)
}

if (!fs.existsSync(baselinePath)) {
  console.error(`缺少基线: ${path.relative(root, baselinePath)}，先执行 npm run ui:baseline`)
  process.exit(1)
}
const baseline = JSON.parse(fs.readFileSync(baselinePath, 'utf8'))

function newItems(currentMap, baselineMap, label) {
  const items = []
  for (const [key, count] of currentMap) {
    const allowed = baselineMap?.[key] || 0
    if (count > allowed) items.push(`${label} ${key} (+${count - allowed})`)
  }
  return items
}

const problems = [
  ...newItems(styleMap, baseline.style, '样式'),
  ...newItems(inlineMap, baseline.inline, '内联'),
  ...newItems(tableMap, baseline.elTable, '直写表格')
]

const styleTotal = [...styleMap.values()].reduce((a, b) => a + b, 0)
const inlineTotal = [...inlineMap.values()].reduce((a, b) => a + b, 0)
const tableTotal = [...tableMap.values()].reduce((a, b) => a + b, 0)

if (problems.length) {
  console.error(`UI guard: 新增 ${problems.length} 项违规`)
  problems.slice(0, 25).forEach(item => console.error(`  ${item}`))
  if (problems.length > 25) console.error(`  ... 另有 ${problems.length - 25} 项`)
  process.exit(1)
}

console.log(`UI guard PASS: 样式 ${styleTotal}、内联 ${inlineTotal}、直写表格 ${tableTotal} 均在基线内`)
