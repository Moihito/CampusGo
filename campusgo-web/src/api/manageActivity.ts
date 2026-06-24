import request from '@/api/request'
import type { ApiResponse, PageResult } from '@/types/api'
import type {
  ActivityAuditPayload,
  ActivityFormPayload,
  MyActivity,
  MyActivityDetail,
  MyActivityPageQuery,
} from '@/types/manageActivity'

export function getMyActivitiesApi(params: MyActivityPageQuery) {
  return request.get<unknown, ApiResponse<PageResult<MyActivity>>>('/activities/my', { params })
}

export function getMyActivityDetailApi(id: number | string) {
  return request.get<unknown, ApiResponse<MyActivityDetail>>(`/activities/my/${id}`)
}

export function createActivityDraftApi(data: ActivityFormPayload) {
  return request.post<unknown, ApiResponse<MyActivityDetail>>('/activities/drafts', data)
}

export function updateActivityApi(id: number | string, data: ActivityFormPayload) {
  return request.put<unknown, ApiResponse<MyActivityDetail>>(`/activities/${id}`, data)
}

export function submitActivityApi(id: number | string) {
  return request.post<unknown, ApiResponse<MyActivityDetail>>(`/activities/${id}/submit`)
}

export function auditActivityApi(id: number | string, data: ActivityAuditPayload) {
  return request.post<unknown, ApiResponse<MyActivityDetail>>(`/admin/activities/${id}/audit`, data)
}

export function approveActivityApi(id: number | string, data?: Pick<ActivityAuditPayload, 'auditRemark'>) {
  return request.post<unknown, ApiResponse<MyActivityDetail>>(`/admin/activities/${id}/approve`, data || {})
}
