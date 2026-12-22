/**
 * 作者：心飞为你飞
 * 主页：https://gitee.com/itxinfei
 * 描述：演示模式入口，接管 axios adapter 并标注演示水印
 */
import type { AxiosAdapter, AxiosResponse } from 'axios'
import Cookies from 'js-cookie'
import request from '@/utils/request'
import { removeToken } from '@/utils/cookies'
import { resolveDemo } from './mock'
import { resetDemoData } from './store'
import './demo.scss'

const TOKEN_KEY = 'itxinfei-wms_access_token'

const wait = (ms: number) => new Promise<void>(resolve => setTimeout(resolve, ms))

const demoAdapter: AxiosAdapter = async config => {
  await wait(90)
  const body = resolveDemo(config.url || '', String(config.method || 'get'), config)
  const response: AxiosResponse = {
    data: body,
    status: 200,
    statusText: 'OK',
    headers: {},
    config: config as any
  }
  return response
}

function paintBadge() {
  document.title = document.title.replace(/\s·\s演示$/, '') + ' · 演示'

  const watermark = document.createElement('div')
  watermark.className = 'demo-watermark'
  watermark.setAttribute('aria-hidden', 'true')
  for (let i = 0; i < 36; i += 1) {
    const item = document.createElement('span')
    item.textContent = '演示环境 · 心飞软件'
    watermark.appendChild(item)
  }

  const reset = document.createElement('button')
  reset.type = 'button'
  reset.className = 'demo-reset'
  reset.textContent = '重置演示数据'
  reset.addEventListener('click', () => {
    if (!window.confirm('会清空你在演示站里做过的改动，恢复出厂样例，确定重置？')) return
    resetDemoData()
    window.location.reload()
  })

  document.body.append(watermark, reset)
}

/** 开启演示：接管请求、清掉旧会话，访客先进登录页（账号密码租户已预填） */
export async function installDemo() {
  request.defaults.adapter = demoAdapter
  // 旧版本会直接写 token 跳过登录，这里统一清掉，保证每次进来都落在登录页
  removeToken()
  Cookies.remove(TOKEN_KEY)

  if (document.body) {
    paintBadge()
  } else {
    document.addEventListener('DOMContentLoaded', paintBadge, { once: true })
  }
}
