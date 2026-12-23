import axios from 'axios'
import { ElMessage } from 'element-plus'

const TOKEN_KEY = 'campus_token'
const USER_KEY = 'campus_user'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 30000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      return response
    }
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 0) {
        ElMessage.error(body.message || '操作失败')
        return Promise.reject(new Error(body.message || '操作失败'))
      }
      return body.data
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const url = String(error.config?.url || '')
    let message = error.response?.data?.message
    if (!message) {
      if (status === 401) {
        message = '登录状态已失效，请重新登录'
      } else if (status === 403) {
        message = '无权限执行该操作'
      } else if (status === 404) {
        message = '请求的资源不存在'
      } else if (status >= 500) {
        message = '服务器开小差了，请稍后再试'
      } else if (error.code === 'ECONNABORTED') {
        message = '请求超时，请检查网络或稍后重试'
      } else {
        message = '请求失败，请稍后重试'
      }
    }

    if (status === 401 && !url.includes('/auth/login')) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      window.dispatchEvent(new CustomEvent('campus:auth-expired'))
    }
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export { TOKEN_KEY, USER_KEY }
export default request
