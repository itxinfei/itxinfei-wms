import os from 'node:os'
import path from 'node:path'
import { spawnSync } from 'node:child_process'

const gate = path.join(os.homedir(), '.aiglobal', 'ui-kit', 'layout-gate', 'audit.mjs')
const passthrough = []
let config = 'ui-layout.json'

for (let i = 2; i < process.argv.length; i++) {
  const arg = process.argv[i]
  if (arg === '--config') config = process.argv[++i]
  else passthrough.push(arg)
}

const args = [gate, '--config', path.resolve(config), ...passthrough]
const result = spawnSync(process.execPath, args, { stdio: 'inherit' })
process.exit(result.status ?? 2)
