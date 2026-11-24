import { reactive } from 'vue'
import defaultSettings from '@/settings'

export interface ISettingsState {
  theme: string
  fixedHeader: boolean
  showSettings: boolean
  showTagsView: boolean
  showSidebarLogo: boolean
  sidebarTextTheme: boolean
}

const state = reactive<ISettingsState>({
  theme: '#2563eb',
  fixedHeader: defaultSettings.fixedHeader,
  showSettings: defaultSettings.showSettings,
  showTagsView: defaultSettings.showTagsView,
  showSidebarLogo: defaultSettings.showSidebarLogo,
  sidebarTextTheme: defaultSettings.sidebarTextTheme
})

export const SettingsModule = {
  get theme() {
    return state.theme
  },
  get fixedHeader() {
    return state.fixedHeader
  },
  get showSettings() {
    return state.showSettings
  },
  get showTagsView() {
    return state.showTagsView
  },
  get showSidebarLogo() {
    return state.showSidebarLogo
  },
  get sidebarTextTheme() {
    return state.sidebarTextTheme
  },
  ChangeSetting(payload: { key: keyof ISettingsState; value: any }) {
    const { key, value } = payload
    if (Object.prototype.hasOwnProperty.call(state, key)) {
      (state as any)[key] = value
    }
  }
}

export default state
