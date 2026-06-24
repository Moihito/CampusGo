import type { ActivityStatus } from '@/types/manageActivity'

export interface RecentCheckIn {
  attendeeName: string
  studentNo: string
  registrationNo: string
  checkInType: number
  checkInTypeText: string
  checkInTime: string
}

export interface ActivityStatistics {
  activityId: number
  activityTitle: string
  activityStatus: ActivityStatus
  maxParticipants: number
  registrationCount: number
  checkInCount: number
  remainingSlots?: number | null
  registrationRate?: number | null
  checkInRate: number
  registeredCount: number
  cancelledCount: number
  waitlistedCount: number
  invalidCount: number
  scanCheckInCount: number
  manualCheckInCount: number
  recentCheckIns: RecentCheckIn[]
}

export interface DashboardRecentActivity {
  id: number
  title: string
  organizerName?: string | null
  status: ActivityStatus
  statusText: string
  registrationCount: number
  checkInCount: number
  publishTime?: string | null
  createTime: string
}

export interface AdminDashboard {
  totalUsers: number
  totalActivities: number
  pendingReviewActivities: number
  publishedActivities: number
  totalRegistrations: number
  totalCheckIns: number
  draftActivities: number
  rejectedActivities: number
  finishedActivities: number
  cancelledActivities: number
  recentActivities: DashboardRecentActivity[]
}
