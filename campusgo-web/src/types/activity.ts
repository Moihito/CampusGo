export interface ActivityCategory {
  id: number
  categoryName: string
  description?: string | null
  sortOrder: number
  status: number
  createTime?: string
  updateTime?: string
}

export interface ActivityListItem {
  id: number
  title: string
  summary: string
  coverImage?: string | null
  categoryId: number
  categoryName?: string | null
  organizerName: string
  location: string
  registrationStartTime: string
  registrationEndTime: string
  activityStartTime: string
  activityEndTime: string
  maxParticipants: number
  registrationCount: number
  status: number
  statusText: string
}

export interface ActivityDetail extends ActivityListItem {
  content: string
  organizerId: number
  checkInCount: number
  auditRemark?: string | null
  publishTime?: string | null
  createTime?: string
  updateTime?: string
}

export interface ActivityPageQuery {
  keyword?: string
  categoryId?: number
  pageNum?: number
  pageSize?: number
}
