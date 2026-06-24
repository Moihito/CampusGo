import request from '@/api/request'
import type { ApiResponse, PageResult } from '@/types/api'
import type { ActivityCategory, ActivityDetail, ActivityListItem, ActivityPageQuery } from '@/types/activity'

export function getCategoriesApi() {
  return request.get<unknown, ApiResponse<ActivityCategory[]>>('/categories')
}

export function getActivitiesApi(params: ActivityPageQuery) {
  return request.get<unknown, ApiResponse<PageResult<ActivityListItem>>>('/activities', { params })
}

export function getActivityDetailApi(id: number | string) {
  return request.get<unknown, ApiResponse<ActivityDetail>>(`/activities/${id}`)
}
