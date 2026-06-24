import request from '@/api/request'
import type { ApiResponse, PageResult } from '@/types/api'
import type {
  CancelRegistrationRequest,
  MyCheckInStatus,
  MyRegistrationQuery,
  Registration,
  RegistrationDetail,
} from '@/types/registration'

export function registerActivityApi(activityId: number | string) {
  return request.post<unknown, ApiResponse<Registration>>(`/activities/${activityId}/registrations`)
}

export function cancelRegistrationApi(registrationId: number | string, data?: CancelRegistrationRequest) {
  return request.post<unknown, ApiResponse<Registration>>(`/registrations/${registrationId}/cancel`, data || {})
}

export function getMyRegistrationsApi(params: MyRegistrationQuery) {
  return request.get<unknown, ApiResponse<PageResult<Registration>>>('/registrations/my', { params })
}

export function getRegistrationDetailApi(registrationId: number | string) {
  return request.get<unknown, ApiResponse<RegistrationDetail>>(`/registrations/${registrationId}`)
}

export function getActivityRegistrationApi(activityId: number | string) {
  return request.get<unknown, ApiResponse<Registration | null>>(`/activities/${activityId}/registration`)
}

export function getRegistrationQrCodeApi(registrationId: number | string) {
  return request.get<unknown, Blob>(`/registrations/${registrationId}/qrcode`, {
    responseType: 'blob',
  })
}

export function getCheckInStatusApi(registrationId: number | string) {
  return request.get<unknown, ApiResponse<MyCheckInStatus>>(`/registrations/${registrationId}/check-in-status`)
}
