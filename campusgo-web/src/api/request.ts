import axios, { AxiosError } from 'axios'
import type { InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

import type { ApiResponse } from '@/types/api'
import { clearStoredLoginState, getStoredToken } from '@/utils/auth'

let lastMessage = ''
let lastMessageAt = 0

function showErrorOnce(message: string): void {
  const now = Date.now()
  if (message === lastMessage && now - lastMessageAt < 1200) {
    return
  }
  lastMessage = message
  lastMessageAt = now
  ElMessage.error(message)
}

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 12000,
})

request.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getStoredToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const payload = response.data as ApiResponse<unknown>
    if (payload && typeof payload.code === 'number' && payload.code !== 200) {
      showErrorOnce(payload.message || '请求处理失败')
      return Promise.reject(payload)
    }
    return payload as unknown as typeof response
  },
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络请求失败'

    if (status === 401) {
      clearStoredLoginState()
      showErrorOnce('登录已失效，请重新登录')
      if (window.location.pathname !== '/login') {
        const redirect = `${window.location.pathname}${window.location.search}`
        window.location.assign(`/login?redirect=${encodeURIComponent(redirect)}`)
      }
      return Promise.reject(error)
    }

    if (status === 403) {
      showErrorOnce('暂无权限访问该功能')
      return Promise.reject(error)
    }

    showErrorOnce(message)
    return Promise.reject(error)
  },
)

export default request
