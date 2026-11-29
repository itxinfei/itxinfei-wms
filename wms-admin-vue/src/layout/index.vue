<template>
  <div class="layout">
    <aside class="layout-aside" :class="{ 'is-collapsed': menuCollapsed }">
      <div class="layout-logo">
        <img class="logo-mark-img" src="/img/brand/xfwms-app-icon.svg" alt="心飞 WMS" />
        <span v-if="!menuCollapsed" class="logo-text">心飞 WMS</span>
      </div>
      <el-menu
        ref="menuRef"
        :key="menuCollapsed ? 'menu-collapsed' : 'menu-expanded'"
        :default-active="activeMenu"
        :default-openeds="defaultOpeneds"
        :collapse="menuCollapsed"
        unique-opened
        router
        class="layout-menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><Odometer /></el-icon>
          <span>工作台</span>
        </el-menu-item>
        <el-sub-menu v-for="group in menuGroups" :key="group.key" :index="group.key">
          <template #title>
            <el-icon><component :is="group.icon" /></el-icon>
            <span class="group-title">{{ group.title }}</span>
          </template>
          <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
            <span>{{ item.title }}</span>
          </el-menu-item>
        </el-sub-menu>
      </el-menu>
    </aside>

    <div class="layout-main">
      <header class="layout-header">
        <div class="header-left">
          <button class="icon-btn" type="button" :title="menuCollapsed ? '展开菜单' : '收起菜单'" @click="toggleSideBar">
            <el-icon><component :is="menuCollapsed ? Expand : Fold" /></el-icon>
          </button>
          <div class="page-ident">
            <h2 class="page-title">{{ currentTitle || '心飞 WMS' }}</h2>
            <el-breadcrumb v-if="currentGroupTitle" separator="/" class="page-crumb">
              <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
              <el-breadcrumb-item>{{ currentGroupTitle }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>
        </div>
        <div class="header-right">
          <span v-if="UserModule.tenantName" class="tenant-chip">
            <el-icon><OfficeBuilding /></el-icon>
            {{ UserModule.tenantName }}
          </span>
          <span class="header-divider"></span>
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-entry">
              <el-avatar :size="26" class="user-avatar">{{ avatarText }}</el-avatar>
              <span class="user-name">{{ UserModule.name || '未登录' }}</span>
              <el-icon class="user-caret"><ArrowDown /></el-icon>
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
import { computed, nextTick, onMounted, onUnmounted, ref, watch, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as ElIcons from '@element-plus/icons-vue'
import { ArrowDown, Expand, Fold, Odometer, OfficeBuilding } from '@element-plus/icons-vue'
import request from '@/utils/request_1'
import { UserModule } from '@/store/modules/user'
import { AppModule, DeviceType } from '@/store/modules/app'
import { resetRouter } from '@/router'
import { FALLBACK_GROUP, MENU_GROUPS } from '@/config/menu'

const iconMap = ElIcons as unknown as Record<string, Component>

defineOptions({ name: 'Layout' })

const route = useRoute()
const router = useRouter()

const activeMenu = computed(() => route.path)
const aiEnabled = ref(false)
const menuRef = ref<{ open: (index: string) => void } | null>(null)
const menuCollapsed = computed(() => AppModule.device === DeviceType.Desktop && !AppModule.sidebar.opened)

/** 当前账号已挂载、且应该在菜单里出现的页面路由 */
const menuRoutes = computed(() => {
  // 依赖当前路径，保证动态挂载的路由在导航后能刷新菜单
  void route.path
  return router
    .getRoutes()
    .filter(r => r.meta && r.meta.title && !r.meta.hidden && r.path.startsWith('/'))
    .filter(r => r.path !== '/ai' || aiEnabled.value)
})

/** 按 MENU_GROUPS 归类；没有登记的页面落到「其他」，只保留有内容的分组 */
const menuGroups = computed(() => {
  const routes = menuRoutes.value
  const byName = new Map(routes.map(r => [String(r.name || ''), r]))
  const used = new Set<string>()
  const groups = MENU_GROUPS.map(group => {
    const items = group.routes
      .map(name => byName.get(name))
      .filter((r): r is (typeof routes)[number] => !!r)
      .map(r => {
        used.add(String(r.name))
        return { path: r.path, title: r.meta.title as string }
      })
    return { key: group.key, title: group.title, icon: iconMap[group.icon] || null, items }
  }).filter(group => group.items.length)

  const rest = routes
    .filter(r => !used.has(String(r.name)) && r.path !== '/dashboard')
    .map(r => ({ path: r.path, title: r.meta.title as string }))
  if (rest.length) {
    groups.push({ key: FALLBACK_GROUP.key, title: FALLBACK_GROUP.title, icon: iconMap[FALLBACK_GROUP.icon] || null, items: rest })
  }
  return groups
})

/** 当前页面所在的分组，进页面时自动展开 */
const activeGroupKey = computed(() => menuGroups.value.find(g => g.items.some(item => item.path === route.path))?.key || '')

/** 面包屑里的分组层级 */
const currentGroupTitle = computed(() => menuGroups.value.find(g => g.key === activeGroupKey.value)?.title || '')

const defaultOpeneds = computed(() => (activeGroupKey.value ? [activeGroupKey.value] : []))

function openActiveGroup() {
  const key = activeGroupKey.value
  if (key && !menuCollapsed.value) {
    menuRef.value?.open(key)
  }
}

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

/** 切换页面时展开当前页面所属分组（unique-opened 会自动收起其他分组；展开/折叠菜单时整棵重建，由 default-openeds 兜底） */
watch(
  () => route.path,
  () => nextTick(openActiveGroup),
  { flush: 'post' }
)

function resizeHandler() {
  const width = window.innerWidth
  AppModule.ToggleDevice(width < 992 ? DeviceType.Mobile : DeviceType.Desktop)

  // 992–1279：窗口放不下 208 侧栏 + 表格时折成 48px 图标栏；1280 起保留完整菜单
  const narrow = width >= 992 && width < 1280
  if (narrow && !wasNarrow && AppModule.sidebar.opened) {
    autoClosed = true
    AppModule.SetSideBar(false, true, false)
  } else if (!narrow && wasNarrow && autoClosed) {
    autoClosed = false
    if (!AppModule.sidebar.opened) AppModule.SetSideBar(true, true, false)
  }
  wasNarrow = narrow
}

function toggleSideBar() {
  autoClosed = false
  AppModule.ToggleSideBar()
}

let wasNarrow = false
let autoClosed = false

function onAiStatusChanged(event: Event) {
  const detail = (event as CustomEvent<{ enabled?: boolean }>).detail
  aiEnabled.value = Boolean(detail?.enabled)
}

onMounted(() => {
  resizeHandler()
  window.addEventListener('resize', resizeHandler)
  window.addEventListener('wms:ai-status', onAiStatusChanged)
  nextTick(openActiveGroup)
  request({ url: '/ai/status', method: 'get' })
    .then((res: any) => { aiEnabled.value = !!res.data?.enabled })
    .catch(() => { aiEnabled.value = false })
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeHandler)
  window.removeEventListener('wms:ai-status', onAiStatusChanged)
})
</script>

<style scoped>
.layout {
  display: flex;
  height: 100%;
}

.layout-aside {
  width: 208px;
  flex: 0 0 208px;
  background: var(--wms-panel);
  border-right: 1px solid var(--wms-border);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.layout-aside.is-collapsed {
  width: 48px;
  flex: 0 0 48px;
}

.layout-aside.is-collapsed .layout-logo {
  padding: 0;
  justify-content: center;
}

.layout-aside.is-collapsed .layout-menu {
  padding: var(--space-1) 0;
}

.layout-logo {
  height: 56px;
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: 0 var(--space-4);
  border-bottom: 1px solid var(--wms-border);
}

.logo-mark-img {
  width: 24px;
  height: 24px;
  flex: 0 0 24px;
  display: block;
}

.logo-text {
  font-size: var(--font-14);
  font-weight: 600;
  letter-spacing: 0.5px;
}

.layout-menu {
  border-right: none;
  flex: 1;
  overflow-y: auto;
  padding: var(--space-1) var(--space-2);
  --el-menu-bg-color: var(--wms-panel);
  --el-menu-text-color: var(--wms-text);
  --el-menu-hover-bg-color: var(--wms-panel-alt);
  --el-menu-item-height: 38px;
  --el-menu-sub-item-height: 34px;
  --el-menu-base-level-padding: 12px;
  --el-menu-level-padding: 32px;
  --el-menu-icon-width: 20px;
}

.layout-menu :deep(.el-menu-item),
.layout-menu :deep(.el-sub-menu__title) {
  margin: 2px 0;
  border-radius: var(--radius-sm);
  font-size: var(--font-13);
}

.layout-menu :deep(.el-menu-item:hover),
.layout-menu :deep(.el-sub-menu__title:hover) {
  background: var(--wms-panel-alt);
}

.layout-menu :deep(.el-menu-item.is-active) {
  background: var(--wms-primary-light);
  color: var(--wms-primary);
  font-weight: 600;
}

.layout-menu :deep(.el-sub-menu.is-active > .el-sub-menu__title) {
  color: var(--wms-text);
  font-weight: 600;
}

.layout-menu :deep(.el-sub-menu .el-menu-item) {
  color: var(--wms-text-secondary);
}

.layout-menu :deep(.el-sub-menu .el-menu-item.is-active) {
  color: var(--wms-primary);
}

.group-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 折叠后子菜单以浮层展示，浮层挂在 body 上，需要全局样式 */
:global(.el-menu--popup) {
  --el-menu-item-height: 36px;
  --el-menu-sub-item-height: 34px;
  --el-menu-base-level-padding: 12px;
  --el-menu-icon-width: 20px;
  min-width: 168px;
  padding: var(--space-1);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-md);
}

:global(.el-menu--popup .el-menu-item) {
  margin: 1px 0;
  border-radius: var(--radius-sm);
  font-size: var(--font-13);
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
  background: var(--wms-panel);
  border-bottom: 1px solid var(--wms-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-4);
  gap: var(--space-3);
}

.header-left {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}

.icon-btn {
  width: 32px;
  height: 32px;
  flex: none;
  padding: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--wms-text-secondary);
  cursor: pointer;
  transition: background-color 0.2s, color 0.2s;
}

.icon-btn:hover {
  background: var(--wms-panel-alt);
  color: var(--wms-text);
}

.page-ident {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 2px;
  min-width: 0;
}

.page-title {
  margin: 0;
  font-size: var(--font-16);
  font-weight: 600;
  line-height: var(--line-24);
  color: var(--wms-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.page-crumb {
  font-size: var(--font-12);
  line-height: 16px;
}

.page-crumb :deep(.el-breadcrumb__inner),
.page-crumb :deep(.el-breadcrumb__inner.is-link) {
  color: var(--wms-text-secondary);
  font-weight: 400;
}

.page-crumb :deep(.el-breadcrumb__separator) {
  margin: 0 var(--space-1);
  color: var(--wms-border-strong);
}

.header-right {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex: none;
}

.tenant-chip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  height: 26px;
  padding: 0 var(--space-2);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
  background: var(--wms-panel);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: 1;
  white-space: nowrap;
}

.tenant-chip .el-icon {
  font-size: var(--font-14);
}

.header-divider {
  width: 1px;
  height: 18px;
  background: var(--wms-border);
}

.user-entry {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  height: 36px;
  padding: 0 var(--space-2);
  border-radius: var(--radius-sm);
  cursor: pointer;
  outline: none;
  transition: background-color 0.2s;
}

.user-entry:hover {
  background: var(--wms-panel-alt);
}

.user-avatar {
  flex: none;
  background: var(--wms-primary-light);
  color: var(--wms-primary);
  font-size: var(--font-12);
}

.user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-13);
  color: var(--wms-text);
}

.user-caret {
  font-size: var(--font-12);
  color: var(--wms-text-secondary);
}

.layout-content {
  flex: 1;
  overflow: auto;
  background: var(--wms-bg);
}

@media (max-width: 992px) {
  .layout-aside,
  .layout-aside.is-collapsed {
    width: 0;
    flex: 0 0 0;
    border-right: none;
  }
}
</style>
