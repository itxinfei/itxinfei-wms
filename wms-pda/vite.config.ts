import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'
import { fileURLToPath, URL } from 'node:url'
import { readFileSync } from 'node:fs'

const pkg = JSON.parse(readFileSync(fileURLToPath(new URL('./package.json', import.meta.url)), 'utf8'))

export default defineConfig({
  plugins: [uni()],
  // 版本号从 package.json 注入，避免在源码里直接 import JSON（Vite 8/rolldown
  // 对 Vue SFC 内联脚本引用的 JSON 模块导出解析不一致）。
  define: {
    __APP_VERSION__: JSON.stringify(pkg.version),
  },
  server: { port: 5180, host: true }
})
