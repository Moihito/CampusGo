import request from '@/api/request'
import type { ApiResponse } from '@/types/api'
import type { ActivityStatistics, AdminDashboard } from '@/types/statistics'

export function getActivityStatisticsApi(activityId: number | string) {
  return request.get<unknown, ApiResponse<ActivityStatistics>>(`/activities/${activityId}/statistics`)
}

export function getAdminDashboardApi() {
  return request.get<unknown, ApiResponse<AdminDashboard>>('/admin/dashboard/overview')
}
