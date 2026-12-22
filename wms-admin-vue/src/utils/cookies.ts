import Cookies from 'js-cookie'

const sidebarStatusKey = 'wms_sidebar_status'
export const getSidebarStatus = () => Cookies.get(sidebarStatusKey)
export const setSidebarStatus = (sidebarStatus: string) => Cookies.set(sidebarStatusKey, sidebarStatus, { expires: 30 })

const sizeKey = 'wms_size'
export const getSize = () => Cookies.get(sizeKey)
export const setSize = (size: string) => Cookies.set(sizeKey, size, { expires: 30 })

const tokenKey = 'itxinfei-wms_access_token'
export const getToken = () => Cookies.get(tokenKey)
export const setToken = (token: string) => Cookies.set(tokenKey, token, { expires: 7 })
export const removeToken = () => Cookies.remove(tokenKey)
