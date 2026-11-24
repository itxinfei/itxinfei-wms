import {
  VuexModule,
  Module,
  Action,
  Mutation,
  getModule
} from 'vuex-module-decorators'
import { getUserInfo, login, logout } from '@/api/users'
import { getToken, setToken, removeToken } from '@/utils/cookies'
import router, { resetRouter } from '@/router'
import { PermissionModule } from './permission'
import { TagsViewModule } from './tags-view'
import store from '@/store'

export interface IUserState {
  token: string
  name: string
  avatar: string
  introduction: string
  roles: string[]
  email: string
  tenantName: string
}

@Module({ dynamic: true, store, name: 'user' })
class User extends VuexModule implements IUserState {
  public token = getToken() || ''
  public name = ''
  public avatar = ''
  public introduction = ''
  public roles: string[] = []
  public email = ''
  public tenantName = ''

  @Mutation
  private SET_TOKEN(token: string) {
    this.token = token
  }

  @Mutation
  private SET_NAME(name: string) {
    this.name = name
  }

  @Mutation
  private SET_AVATAR(avatar: string) {
    this.avatar = avatar
  }

  @Mutation
  private SET_INTRODUCTION(introduction: string) {
    this.introduction = introduction
  }

  @Mutation
  private SET_ROLES(roles: string[]) {
    this.roles = roles
  }

  @Mutation
  private SET_EMAIL(email: string) {
    this.email = email
  }

  @Mutation
  private SET_TENANT_NAME(tenantName: string) {
    this.tenantName = tenantName
  }

  @Action
  public async Login(userInfo: { user: string, pwd: string, tenantCode: string }) {
    const { data } = await login({
      user: userInfo.user.trim(),
      pwd: userInfo.pwd,
      tenantCode: userInfo.tenantCode.trim(),
      loginType: 'pc'
    })
    if (!data || !data.token) {
      throw Error('登录失败：未返回 token')
    }
    setToken(data.token)
    this.SET_TOKEN(data.token)
  }

  @Action
  public SetRoles(roles: string[]) {
    this.SET_ROLES(roles)
  }

  @Action
  public ResetToken() {
    removeToken()
    this.SET_TOKEN('')
    this.SET_ROLES([])
  }

  @Action
  public async GetUserInfo() {
    if (this.token === '') {
      throw Error('GetUserInfo: token is undefined!')
    }
    const { data } = await getUserInfo({
      /* Your params here */
    })
    if (!data) {
      throw Error('Verification failed, please Login again.')
    }
    const { roles, name, avatar, introduction, email } = data.user
    // roles must be a non-empty array
    if (!roles || roles.length <= 0) {
      throw Error('GetUserInfo: roles must be a non-null array!')
    }
    this.SET_ROLES(roles)
    this.SET_NAME(name)
    this.SET_AVATAR(avatar)
    this.SET_INTRODUCTION(introduction)
    this.SET_EMAIL(email)
    this.SET_TENANT_NAME(data.user.tenantName || '')
  }

  @Action
  public async ChangeRoles(role: string) {
    // 后端按用户角色下发权限，切换角色只能由服务端决定，这里仅重新拉取
    await this.GetUserInfo()
    resetRouter()
    PermissionModule.GenerateRoutes(this.roles)
    router.addRoutes(PermissionModule.dynamicRoutes)
    TagsViewModule.delAllViews()
  }

  @Action
  public async LogOut() {
    try {
      if (this.token !== '') {
        await logout()
      }
    } catch (e) {
      // 服务端已失效时忽略
    }
    removeToken()
    resetRouter()
    TagsViewModule.delAllViews()
    this.SET_TOKEN('')
    this.SET_ROLES([])
  }
}

export const UserModule = getModule(User)
