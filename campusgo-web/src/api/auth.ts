import request from '@/api/request'
import type { ApiResponse } from '@/types/api'
import type { CurrentUser, LoginRequest, LoginResult, RegisterRequest } from '@/types/auth'

export function loginApi(data: LoginRequest) {
  return request.post<unknown, ApiResponse<LoginResult>>('/auth/login', data)
}

export function registerApi(data: RegisterRequest) {
  return request.post<unknown, ApiResponse<CurrentUser>>('/auth/register', data)
}

export function fetchCurrentUserApi() {
  return request.get<unknown, ApiResponse<CurrentUser>>('/auth/me')
}
