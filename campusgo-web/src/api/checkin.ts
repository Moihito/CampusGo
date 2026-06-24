import request from '@/api/request'
import type { ApiResponse, PageResult } from '@/types/api'
import type {
  CheckInPageQuery,
  CheckInRecord,
  CheckInResult,
  ManualCheckInPayload,
  ScanCheckInPayload,
} from '@/types/checkin'

export function scanCheckInApi(activityId: number | string, data: ScanCheckInPayload) {
  return request.post<unknown, ApiResponse<CheckInResult>>(`/activities/${activityId}/check-ins/scan`, data)
}

export function manualCheckInApi(activityId: number | string, data: ManualCheckInPayload) {
  return request.post<unknown, ApiResponse<CheckInResult>>(`/activities/${activityId}/check-ins/manual`, data)
}

export function getCheckInRecordsApi(activityId: number | string, params: CheckInPageQuery) {
  return request.get<unknown, ApiResponse<PageResult<CheckInRecord>>>(`/activities/${activityId}/check-ins`, {
    params,
  })
}
