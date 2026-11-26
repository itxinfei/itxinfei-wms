import request from '@/utils/request_1'

export interface WmsUser {
  id?: string
  username: string
  password?: string
  name: string
  avatar?: string
  introduction?: string
  email?: string
  roleCode?: string
  status?: number
  createTime?: string
}

export function getUserPage(params: Record<string, any>) {
  return request({ url: '/users', method: 'get', params })
}

export function getRoleOptions() {
  return request({ url: '/users/roles', method: 'get' })
}

export function createUser(data: WmsUser) {
  return request({ url: '/users/register', method: 'post', data })
}

export function updateUser(username: string, data: WmsUser) {
  return request({ url: `/users/${username}`, method: 'put', data })
}

export function deleteUser(username: string) {
  return request({ url: `/users/${username}`, method: 'delete' })
}
