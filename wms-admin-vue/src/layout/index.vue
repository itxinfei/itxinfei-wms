<template>
  <div class="layout">
    <aside class="layout-aside">
      <div class="layout-logo">
        <span class="logo-mark">心</span>
        <span class="logo-text">心飞 WMS</span>
      </div>
      <el-menu :default-active="activeMenu" class="layout-menu" router>
        <el-menu-item v-for="menu in menus" :key="menu.path" :index="menu.path">
          <el-icon v-if="menu.icon"><component :is="menu.icon" /></el-icon>
          <span>{{ menu.title }}</span>
        </el-menu-item>      </el-menu>
    </aside>

    <div class="layout-main">
      <header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="AppModule.ToggleSideBar()">
            <Fold />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentTitle">{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-tag v-if="UserModule.tenantName" type="info" effect="plain" size="small">
            租户：{{ UserModule.tenantName }}
          </el-tag>
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-entry">
              <el-avatar :size="24" class="user-avatar">{{ avatarText }}</el-avatar>
              <span class="user-name">{{ UserModule.name || '未登录' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="layout-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as ElIcons from '@element-plus/icons-vue'
import { ArrowDown, Fold } from '@element-plus/icons-vue'
import request from '@/utils/request_1'
import { UserModule } from '@/store/modules/user'
import { AppModule, DeviceType } from '@/store/modules/app'
import { resetRouter } from '@/router'

const iconMap = ElIcons as unknown as Record<string, Component>

defineOptions({ name: 'Layout' })

const route = useRoute()
const router = useRouter()

const activeMenu = computed(() => route.path)
const aiEnabled = ref(false)

const menus = computed(() => {
  // 依赖当前路径，保证动态挂载的路由在导航后能刷新菜单
  void route.path
  return router
    .getRoutes()
    .filter(r => r.meta && r.meta.title && !r.meta.hidden && r.path.startsWith('/'))
    .filter(r => r.path !== '/ai' || aiEnabled.value)
    .map(r => ({
      path: r.path,
      title: r.meta.title as string,
      icon: iconMap[(r.meta.icon as string) || ''] || null
    }))
})

const currentTitle = computed(() => (route.meta.title as string) || '')

const avatarText = computed(() => (UserModule.name || 'U').slice(0, 1))

function handleCommand(command: string) {
  if (command === 'logout') {
    UserModule.LogOut().finally(() => {
      resetRouter()
      router.push('/login')
    })
  }
}

function resizeHandler() {
  AppModule.ToggleDevice(window.innerWidth < 992 ? DeviceType.Mobile : DeviceType.Desktop)
  if (window.innerWidth < 992) {
    AppModule.CloseSideBar()
  }
}

onMounted(() => {
  resizeHandler()
  window.addEventListener('resize', resizeHandler)
  request({ url: '/ai/status', method: 'get' })
    .then((res: any) => { aiEnabled.value = !!res.data?.enabled })
    .catch(() => { aiEnabled.value = false })
})

onUnmounted(() => window.removeEventListener('resize', resizeHandler))
</script>

<style scoped>
.layout {
  display: flex;
  height: 100%;
}

.layout-aside {
  width: 208px;
  flex: 0 0 208px;
  background: #ffffff;
  border-right: 1px solid var(--wms-border);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: width 0.2s;
}

.layout-logo {
  height: 56px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 16px;
  border-bottom: 1px solid var(--wms-border);
}

.logo-mark {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  background: var(--wms-primary);
  color: #fff;
  font-size: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.logo-text {
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.layout-menu {
  border-right: none;
  flex: 1;
  overflow-y: auto;
}

.layout-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.layout-header {
  height: 56px;
  flex: 0 0 56px;
  background: #ffffff;
  border-bottom: 1px solid var(--wms-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.collapse-btn {
  cursor: pointer;
  color: var(--wms-text-secondary);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.user-avatar {
  background: var(--wms-primary-light);
  color: var(--wms-primary);
  font-size: 12px;
}

.user-name {
  font-size: 13px;
  color: var(--wms-text);
}

.layout-content {
  flex: 1;
  overflow: auto;
  background: var(--wms-bg);
}

@media (max-width: 992px) {
  .layout-aside {
    width: 0;
    flex: 0 0 0;
    border-right: none;
  }
}
</style>
