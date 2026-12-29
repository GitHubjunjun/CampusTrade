import { defineStore } from 'pinia'

// 登录状态：直接存 localStorage，不依赖持久化插件
const saved = localStorage.getItem('trade_user')
const initial = saved ? JSON.parse(saved) : null

export const useUserStore = defineStore('user', {
  state: () => ({
    user: initial
  }),
  getters: {
    isLogin: (s) => s.user !== null && s.user !== undefined,
    isAdmin: (s) => s.user?.role?.toUpperCase() === 'ADMIN',
    userId: (s) => s.user?.userId || 0
  },
  actions: {
    setUser(u) {
      this.user = u
      localStorage.setItem('trade_user', JSON.stringify(u))
    },
    logout() {
      this.user = null
      localStorage.removeItem('trade_user')
    }
  }
})

// 快捷切换用的密码表（仅本地测试用）：登录/注册过的账号密码存这里
const KEY = 'trade_credentials'
export function rememberPassword(username, password) {
  const map = JSON.parse(localStorage.getItem(KEY) || '{}')
  map[username] = password
  localStorage.setItem(KEY, JSON.stringify(map))
}
export function getPassword(username) {
  const map = JSON.parse(localStorage.getItem(KEY) || '{}')
  // 预设账号默认密码
  return map[username] || (username === 'admin' || username === 'seller' ? '123456' : '')
}
