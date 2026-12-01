/**
 * 作者：心飞为你飞
 * 主页：https://gitee.com/itxinfei
 * 描述：演示模式入口，接管 axios adapter 并完成免登录
 */
import type { AxiosAdapter, AxiosResponse } from 'axios'
import Cookies from 'js-cookie'
import request from '@/utils/request'
import { UserModule } from '@/store/modules/user'
import { DEMO_ACCOUNT, DEMO_TOKEN, resolveDemo } from './mock'
import { isPersistent, resetDemoData } from './store'
import './demo.scss'

const TOKEN_KEY = 'xfwms_access_token'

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
    item.textContent = '演示环境 · 数据虚构'
    watermark.appendChild(item)
  }

  const ribbon = document.createElement('div')
  ribbon.className = 'demo-ribbon'
  const dot = document.createElement('i')
  const text = document.createElement('span')
  const persistTip = isPersistent() ? '改动保存在本机浏览器，刷新不丢' : '当前浏览器无法保存，改动不保留'
  text.textContent = `演示环境 · 数据虚构 · 账号 ${DEMO_ACCOUNT.user} / ${DEMO_ACCOUNT.pwd} · ${persistTip}`
  ribbon.append(dot, text)

  const reset = document.createElement('button')
  reset.type = 'button'
  reset.className = 'demo-reset'
  reset.textContent = '重置演示数据'
  reset.addEventListener('click', () => {
    if (!window.confirm('会清空你在演示站里做过的改动，恢复出厂样例，确定重置？')) return
    resetDemoData()
    window.location.reload()
  })

  document.body.append(watermark, ribbon, reset)
}

/** 开启演示：接管请求、写入固定会话、免登录进入后台 */
export async function installDemo() {
  request.defaults.adapter = demoAdapter
  Cookies.set(TOKEN_KEY, DEMO_TOKEN, { expires: 7 })
  try {
    await UserModule.Login({ user: DEMO_ACCOUNT.user, pwd: DEMO_ACCOUNT.pwd, tenantCode: DEMO_ACCOUNT.tenantCode })
  } catch {
    // 登录失败时仍进入登录页，由用户手动用演示账号登录
  }

  if (document.body) {
    paintBadge()
  } else {
    document.addEventListener('DOMContentLoaded', paintBadge, { once: true })
  }
}
