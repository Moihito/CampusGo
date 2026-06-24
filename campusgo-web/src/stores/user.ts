import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import { fetchCurrentUserApi, loginApi, registerApi } from '@/api/auth'
import type { CurrentUser, LoginRequest, RegisterRequest, UserRole } from '@/types/auth'
import { clearStoredLoginState, getStoredToken, getStoredUser, saveLoginState } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref('')
  const currentUser = ref<CurrentUser | null>(null)
  const initialized = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value && currentUser.value))

  async function login(payload: LoginRequest): Promise<void> {
    const response = await loginApi(payload)
    token.value = response.data.token
    currentUser.value = response.data.user
    saveLoginState({
      token: response.data.token,
      user: response.data.user,
    })
  }

  async function register(payload: RegisterRequest): Promise<void> {
    await registerApi(payload)
  }

  async function fetchCurrentUser(): Promise<void> {
    if (!token.value) {
      logout()
      return
    }

    try {
      const response = await fetchCurrentUserApi()
      currentUser.value = response.data
      saveLoginState({
        token: token.value,
        user: response.data,
      })
    } catch {
      logout()
      throw new Error('登录状态已失效')
    }
  }

  function logout(): void {
    token.value = ''
    currentUser.value = null
    clearStoredLoginState()
  }

  function hasRole(role: UserRole): boolean {
    return Boolean(currentUser.value?.roles.includes(role))
  }

  function hasAnyRole(roles: UserRole[]): boolean {
    return roles.some((role) => hasRole(role))
  }

  async function restoreLoginState(): Promise<void> {
    if (initialized.value) {
      return
    }

    token.value = getStoredToken()
    currentUser.value = getStoredUser()
    initialized.value = true

    if (token.value) {
      try {
        await fetchCurrentUser()
      } catch {
        logout()
      }
    }
  }

  return {
    token,
    currentUser,
    initialized,
    isLoggedIn,
    login,
    register,
    fetchCurrentUser,
    logout,
    hasRole,
    hasAnyRole,
    restoreLoginState,
  }
})
