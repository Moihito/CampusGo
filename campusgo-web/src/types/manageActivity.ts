export const ACTIVITY_STATUS = {
  DRAFT: 0,
  PENDING_REVIEW: 1,
  PUBLISHED: 2,
  REGISTRATION_CLOSED: 3,
  IN_PROGRESS: 4,
  FINISHED: 5,
  CANCELLED: 6,
  REJECTED: 7,
} as const

export type ActivityStatus = (typeof ACTIVITY_STATUS)[keyof typeof ACTIVITY_STATUS]

export interface ActivityFormPayload {
  title: string
  summary?: string
  content?: string
  coverImage?: string
  categoryId: number | null
  organizerName?: string
  location: string
  registrationStartTime: string
  registrationEndTime: string
  activityStartTime: string
  activityEndTime: string
  maxParticipants: number
}

export interface MyActivity {
  id: number
  title: string
  summary?: string | null
  categoryId: number
  categoryName?: string | null
  organizerId: number
  organizerName?: string | null
  status: ActivityStatus
  statusText: string
  registrationCount: number
  checkInCount: number
  auditRemark?: string | null
  activityStartTime: string
  activityEndTime: string
  publishTime?: string | null
  createTime: string
  updateTime: string
}

export interface MyActivityDetail {
  id: number
  title: string
  summary?: string | null
  content?: string | null
  coverImage?: string | null
  categoryId: number
  categoryName?: string | null
  organizerId: number
  organizerName?: string | null
  location: string
  registrationStartTime: string
  registrationEndTime: string
  activityStartTime: string
  activityEndTime: string
  maxParticipants: number
  registrationCount: number
  checkInCount: number
  status: ActivityStatus
  statusText: string
  auditRemark?: string | null
  publishTime?: string | null
  createTime: string
  updateTime: string
  canEdit: boolean
  canSubmit: boolean
  canAudit: boolean
}

export interface MyActivityPageQuery {
  status?: number
  pageNum?: number
  pageSize?: number
}

export interface ActivityAuditPayload {
  approved: boolean
  remark?: string
  auditRemark?: string
}

export const ACTIVITY_STATUS_OPTIONS = [
  { label: '草稿', value: ACTIVITY_STATUS.DRAFT },
  { label: '待审核', value: ACTIVITY_STATUS.PENDING_REVIEW },
  { label: '已发布', value: ACTIVITY_STATUS.PUBLISHED },
  { label: '报名截止', value: ACTIVITY_STATUS.REGISTRATION_CLOSED },
  { label: '进行中', value: ACTIVITY_STATUS.IN_PROGRESS },
  { label: '已结束', value: ACTIVITY_STATUS.FINISHED },
  { label: '已取消', value: ACTIVITY_STATUS.CANCELLED },
  { label: '审核驳回', value: ACTIVITY_STATUS.REJECTED },
]
