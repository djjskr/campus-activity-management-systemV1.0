import { defineStore } from 'pinia'
import { getMe, login as loginApi, logout as logoutApi } from '@/api/auth'
import { getUnreadCount } from '@/api/notification'
import { TOKEN_KEY, USER_KEY } from '@/api/request'

function loadUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: loadUser(),
    unreadCount: 0
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    isAdmin: (state) => state.user?.role === 'ADMIN',
    isOrganizer: (state) => state.user?.role === 'ORGANIZER',
    isStudent: (state) => state.user?.role === 'STUDENT'
  },
  actions: {
    setSession(token, user) {
      this.token = token
      this.user = user
      localStorage.setItem(TOKEN_KEY, token)
      localStorage.setItem(USER_KEY, JSON.stringify(user))
    },
    setUser(user) {
      this.user = user
      localStorage.setItem(USER_KEY, JSON.stringify(user))
    },
    clearSession() {
      this.token = ''
      this.user = null
      this.unreadCount = 0
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    },
    async login(payload) {
      const data = await loginApi(payload)
      this.setSession(data.token, data.user)
      await this.refreshUnread()
      return data
    },
    async fetchMe() {
      this.user = await getMe()
      this.setUser(this.user)
      await this.refreshUnread()
      return this.user
    },
    async refreshUnread() {
      if (!this.token) {
        this.unreadCount = 0
        return
      }
      try {
        this.unreadCount = await getUnreadCount()
      } catch {
        // 未读数失败不阻断页面其他请求。
      }
    },
    async logout() {
      // 后端会递增 Token 版本，使当前登录态立即失效并记录审计日志。
      if (this.token) {
        try {
          await logoutApi()
        } catch {
          // 网络异常或 Token 已失效时仍清理本地登录态。
        }
      }
      this.clearSession()
    }
  }
})
