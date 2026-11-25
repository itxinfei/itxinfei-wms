import { reactive } from 'vue'
import { getUserInfo, login, logout } from '@/api/users'
import { getToken, removeToken, setToken } from '@/utils/cookies'
import { PermissionModule } from './permission'
import { TagsViewModule } from './tags-view'

export interface IUserState {
  token: string
  name: string
  avatar: string
  introduction: string
  roles: string[]
  permissions: string[]
  email: string
  tenantName: string
  tenantCode: string
}

const state = reactive<IUserState>({
  token: getToken() || '',
  name: '',
  avatar: '',
  introduction: '',
  roles: [],
  permissions: [],
  email: '',
  tenantName: '',
  tenantCode: ''
})

export const UserModule = {
  get token() {
    return state.token
  },
  get name() {
    return state.name
  },
  get avatar() {
    return state.avatar
  },
  get introduction() {
    return state.introduction
  },
  get roles() {
    return state.roles
  },
  get permissions() {
    return state.permissions
  },
  get email() {
    return state.email
  },
  get tenantName() {
    return state.tenantName
  },
  get tenantCode() {
    return state.tenantCode
  },
  Logout() {
    state.token = ''
    state.name = ''
    state.roles = []
    state.permissions = []
  },

  async Login(userInfo: { user: string; pwd: string; tenantCode: string }) {
    const { data } = await login({
      user: userInfo.user.trim(),
      pwd: userInfo.pwd,
      tenantCode: userInfo.tenantCode.trim(),
      loginType: 'pc'
    })
    if (!data || !data.token) {
      throw new Error('登录失败：未返回 token')
    }
    setToken(data.token)
    state.token = data.token
    if (data.user) {
      this.applyUser(data.user)
    }
  },

  SetRoles(roles: string[]) {
    state.roles = roles
  },

  ResetToken() {
    removeToken()
    state.token = ''
    state.roles = []
  },

  async GetUserInfo() {
    if (state.token === '') {
      throw new Error('GetUserInfo: token is undefined!')
    }
    const { data } = await getUserInfo({})
    if (!data || !data.user) {
      throw new Error('Verification failed, please Login again.')
    }
    const { roles } = data.user
    if (!roles || roles.length <= 0) {
      throw new Error('GetUserInfo: roles must be a non-null array!')
    }
    this.applyUser(data.user)
  },

  applyUser(user: any) {
    state.roles = user.roles || []
    state.permissions = user.permissions || []
    state.name = user.name || ''
    state.avatar = user.avatar || ''
    state.introduction = user.introduction || ''
    state.email = user.email || ''
    state.tenantName = user.tenantName || ''
    state.tenantCode = user.tenantCode || ''
  },

  async ChangeRoles() {
    await this.GetUserInfo()
    PermissionModule.GenerateRoutes(state.roles, state.permissions)
    TagsViewModule.delAllViews()
  },

  async LogOut() {
    try {
      if (state.token !== '') {
        await logout()
      }
    } catch (e) {
      // 服务端会话已失效时忽略
    }
    removeToken()
    TagsViewModule.delAllViews()
    state.token = ''
    state.roles = []
    state.permissions = []
  }
}

export default state
