import { reactive } from 'vue'

export interface IErrorLog {
  err: Error
  vm: any
  info: string
  url: string
  time: string
}

const state = reactive<{ logs: IErrorLog[] }>({ logs: [] })

export const ErrorLogModule = {
  get logs() {
    return state.logs
  },
  addErrorLog(log: IErrorLog) {
    state.logs.push(log)
  },
  clearErrorLog() {
    state.logs = []
  }
}

export default state
