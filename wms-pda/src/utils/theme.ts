import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'

export function isDarkMode() {
  return uni.getStorageSync('pda.dark') === '1'
}

export function setDarkMode(value: boolean) {
  uni.setStorageSync('pda.dark', value ? '1' : '0')
}

/** 页面根节点绑定 .dark 即可启用深色配色 */
export function useTheme() {
  const isDark = ref(isDarkMode())
  onShow(() => {
    isDark.value = isDarkMode()
  })
  return { isDark }
}
