import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd())
  const apiBase = env.VITE_API_BASE || 'http://127.0.0.1:8773'
  const bizBase = env.VITE_BIZ_BASE || 'http://127.0.0.1:8774'
  const isDemo = mode === 'demo'

  return {
    // 演示产物走相对路径，同一份 dist 可放在仓库 docs/demo 子目录直接打开
    base: isDemo ? '/xfwms/demo/admin/' : '/',
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      }
    },
    server: {
      port: 5173,
      host: true,
      proxy: {
        '/api/iot': {
          target: bizBase,
          changeOrigin: true,
          rewrite: path => path.replace(/^\/api/, '')
        },
        '/api/ai': {
          target: bizBase,
          changeOrigin: true,
          rewrite: path => path.replace(/^\/api/, '')
        },
        '/api': {
          target: apiBase,
          changeOrigin: true,
          rewrite: path => path.replace(/^\/api/, '')
        }
      }
    },
    build: {
      outDir: isDemo ? 'dist-demo' : 'dist',
      chunkSizeWarningLimit: 2000,
      sourcemap: false
    }
  }
})
