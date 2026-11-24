import { reactive } from 'vue'
import { getSidebarStatus, getSize, setSidebarStatus, setSize } from '@/utils/cookies'

export enum DeviceType {
  Mobile,
  Desktop
}

export interface IAppState {
  device: DeviceType
  sidebar: {
    opened: boolean
    withoutAnimation: boolean
  }
  size: string
}

const state = reactive<IAppState>({
  device: DeviceType.Desktop,
  sidebar: {
    opened: getSidebarStatus() !== 'closed',
    withoutAnimation: false
  },
  size: getSize() || 'default'
})

/**
 * 保持与 Vue2 版本 `AppModule` 相同的调用面（getter + 方法），页面迁移时不用改调用。
 * 内部用 reactive 单例，不再依赖 Vuex。
 */
export const AppModule = {
  get device() {
    return state.device
  },
  get sidebar() {
    return state.sidebar
  },
  get size() {
    return state.size
  },
  set size(value: string) {
    state.size = value
    setSize(value)
  },
  ToggleSideBar(withoutAnimation = false) {
    state.sidebar.opened = !state.sidebar.opened
    state.sidebar.withoutAnimation = withoutAnimation
    setSidebarStatus(state.sidebar.opened ? 'opened' : 'closed')
  },
  CloseSideBar(withoutAnimation = false) {
    state.sidebar.opened = false
    state.sidebar.withoutAnimation = withoutAnimation
    setSidebarStatus('closed')
  },
  ToggleDevice(device: DeviceType) {
    state.device = device
  },
  SetSize(size: string) {
    state.size = size
    setSize(size)
  }
}

export default state
