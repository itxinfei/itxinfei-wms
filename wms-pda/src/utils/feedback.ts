function muted() {
  return uni.getStorageSync('pda.mute') === '1'
}

export function isMuted() {
  return muted()
}

export function setMuted(value: boolean) {
  uni.setStorageSync('pda.mute', value ? '1' : '0')
}

/** H5 用 WebAudio 合成短音；App 用系统提示音，避免额外打包音频资源 */
function beep(times: number, freq: number) {
  // #ifdef APP-PLUS
  try {
    const plusApi = (globalThis as any).plus
    if (plusApi?.device?.beep) {
      plusApi.device.beep(times)
      return
    }
  } catch (e) {
    // 忽略设备不支持提示音
  }
  // #endif

  // #ifdef H5
  try {
    const Ctx = (globalThis as any).AudioContext || (globalThis as any).webkitAudioContext
    if (!Ctx) return
    const ctx = new Ctx()
    for (let i = 0; i < times; i++) {
      const start = ctx.currentTime + i * 0.16
      const osc = ctx.createOscillator()
      const gain = ctx.createGain()
      osc.type = 'square'
      osc.frequency.value = freq
      gain.gain.setValueAtTime(0.12, start)
      gain.gain.exponentialRampToValueAtTime(0.001, start + 0.1)
      osc.connect(gain)
      gain.connect(ctx.destination)
      osc.start(start)
      osc.stop(start + 0.11)
    }
    setTimeout(() => ctx.close && ctx.close(), times * 200 + 200)
  } catch (e) {
    // 忽略浏览器限制自动播放
  }
  // #endif
}

/** 成功：短震 + 一声音 */
export function successFeedback() {
  if (muted()) return
  uni.vibrateShort({})
  beep(1, 880)
}

/** 失败：长震 + 两声低音 */
export function errorFeedback() {
  if (muted()) return
  uni.vibrateLong({})
  beep(2, 220)
}
