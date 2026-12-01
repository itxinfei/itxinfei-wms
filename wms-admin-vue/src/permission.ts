import router, { registerAsyncRoutes } from '@/router'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { UserModule } from '@/store/modules/user'
import { PermissionModule } from '@/store/modules/permission'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login']

router.beforeEach(async (to, _from, next) => {
  NProgress.start()

  if (UserModule.token) {
    if (to.path === '/login') {
      next({ path: '/' })
      return
    }
    if (!UserModule.name) {
      try {
        await UserModule.GetUserInfo()
        const permitted = PermissionModule.GenerateRoutes(UserModule.roles, UserModule.permissions)
        registerAsyncRoutes(permitted)
        // 路由已按权限挂载，重新解析当前地址，避免深链落到 404
        next({ ...to, replace: true })
      } catch (e) {
        UserModule.ResetToken()
        next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
      }
      return
    }
    // 登录接口已带回用户信息，这里直接按真实 permissions 挂载路由
    const permitted = PermissionModule.GenerateRoutes(UserModule.roles, UserModule.permissions)
    const justRegistered = registerAsyncRoutes(permitted)
    if (justRegistered) {
      // 动态路由刚挂上，原地址的匹配结果还是旧的；重新解析一次，避免带 hash 的深链停在 404
      next({ ...to, replace: true })
    } else {
      next()
    }
  } else if (whiteList.includes(to.path)) {
    next()
  } else {
    next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
  }
})

router.afterEach(to => {
  NProgress.done()
  const title = to.meta.title
  const suffix = import.meta.env.VITE_DEMO === 'true' ? ' · 演示' : ''
  document.title = title ? `${title} - 心飞 WMS${suffix}` : `心飞 WMS${suffix}`
})
