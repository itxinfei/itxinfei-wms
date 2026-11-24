import { reactive } from 'vue'
import type { RouteRecordRaw } from 'vue-router'

export interface ITagView {
  path: string
  fullPath?: string
  name?: string
  title?: string
  meta?: any
}

export interface ITagsViewState {
  visitedViews: ITagView[]
  cachedViews: string[]
}

const state = reactive<ITagsViewState>({
  visitedViews: [],
  cachedViews: []
})

export const TagsViewModule = {
  get visitedViews() {
    return state.visitedViews
  },
  get cachedViews() {
    return state.cachedViews
  },
  addView(view: ITagView) {
    if (!state.visitedViews.some(v => v.path === view.path)) {
      state.visitedViews.push(view)
    }
  },
  addCachedView(route: RouteRecordRaw) {
    const name = route.name as string
    if (name && !state.cachedViews.includes(name)) {
      state.cachedViews.push(name)
    }
  },
  delView(view: ITagView) {
    state.visitedViews = state.visitedViews.filter(v => v.path !== view.path)
  },
  delCachedView(route: RouteRecordRaw) {
    state.cachedViews = state.cachedViews.filter(name => name !== route.name)
  },
  delAllViews() {
    state.visitedViews = []
    state.cachedViews = []
  }
}

export default state
