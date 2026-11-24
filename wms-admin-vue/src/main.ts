import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import '@/styles/shell.scss'

import App from '@/App.vue'
import router from '@/router'
import '@/permission'

const app = createApp(App)

app.use(ElementPlus, { locale: zhCn, size: 'default' })
app.use(router)
app.mount('#app')
