import type { CurrentUser, StoredLoginState } from '@/types/auth'

const TOKEN_KEY = 'campusgo_token'
const USER_KEY = 'campusgo_user'

export function getStoredToken(): string {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function getStoredUser(): CurrentUser | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) {
    return null
  }

  try {
    return JSON.parse(raw) as CurrentUser
  } catch {
    clearStoredLoginState()
    return null
  }
}

export function saveLoginState(state: StoredLoginState): void {
  localStorage.setItem(TOKEN_KEY, state.token)
  localStorage.setItem(USER_KEY, JSON.stringify(state.user))
}

export function clearStoredLoginState(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}
