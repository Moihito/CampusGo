export type UserRole = 'STUDENT' | 'ORGANIZER' | 'ADMIN' | string

export interface CurrentUser {
  id: number
  username: string
  realName: string
  studentNo: string
  email?: string | null
  avatar?: string | null
  roles: UserRole[]
}

export interface LoginRequest {
  username: string
  password: string
}

export interface RegisterRequest {
  username: string
  password: string
  realName: string
  studentNo: string
  email?: string
  phone?: string
}

export interface LoginResult {
  token: string
  tokenType: string
  expiresIn: number
  user: CurrentUser
}

export interface StoredLoginState {
  token: string
  user: CurrentUser
}
