import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import '@/styles/shell.scss'

import App from '@/App.vue'
import router from '@/router'
import '@/permission'

const app = createApp(App)

async function bootstrap() {
  if (import.meta.env.VITE_DEMO === 'true') {
    const { installDemo } = await import('@/demo')
    await installDemo()
  }

  app.use(ElementPlus, { locale: zhCn, size: 'default' })
  // router.install 会立即触发首次导航，演示登录必须在这之前完成
  app.use(router)
  app.mount('#app')
}

void bootstrap()
