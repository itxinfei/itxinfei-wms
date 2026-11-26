import os from 'node:os'
import path from 'node:path'
import { spawnSync } from 'node:child_process'

const gate = path.join(os.homedir(), '.aiglobal', 'ui-kit', 'layout-gate', 'audit.mjs')
const args = [gate, '--config', path.resolve('ui-layout.json'), ...process.argv.slice(2)]
const result = spawnSync(process.execPath, args, { stdio: 'inherit' })
process.exit(result.status ?? 2)
