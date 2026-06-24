export const CHECK_IN_TYPE = {
  SCAN: 1,
  MANUAL: 2,
} as const

export type CheckInType = (typeof CHECK_IN_TYPE)[keyof typeof CHECK_IN_TYPE]

export interface ScanCheckInPayload {
  qrContent: string
}

export interface ManualCheckInPayload {
  registrationId: number
  remark?: string
}

export interface CheckInPageQuery {
  keyword?: string
  checkInType?: number
  pageNum?: number
  pageSize?: number
}

export interface CheckInResult {
  registrationId: number
  registrationNo: string
  attendeeName: string
  studentNo: string
  checkInTime: string
  checkInType: CheckInType
  checkInTypeText: string
  message: string
}

export interface CheckInRecord {
  id: number
  registrationId: number
  registrationNo: string
  attendeeName: string
  studentNo: string
  checkInType: CheckInType
  checkInTypeText: string
  checkInTime: string
  operatorName?: string | null
  remark?: string | null
}

export const CHECK_IN_TYPE_OPTIONS = [
  { label: '扫码签到', value: CHECK_IN_TYPE.SCAN },
  { label: '手动签到', value: CHECK_IN_TYPE.MANUAL },
]
