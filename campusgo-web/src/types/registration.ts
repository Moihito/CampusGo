export const REGISTRATION_STATUS = {
  CANCELLED: 0,
  REGISTERED: 1,
  WAITLISTED: 2,
  INVALID: 3,
} as const

export type RegistrationStatus = (typeof REGISTRATION_STATUS)[keyof typeof REGISTRATION_STATUS]

export interface Registration {
  id: number
  registrationNo: string
  qrCodeUrl: string
  registrationStatus: RegistrationStatus
  registrationStatusText: string
  registrationTime: string
  cancelReason?: string | null
  cancelTime?: string | null
  activityId: number
  activityTitle: string
  coverImage?: string | null
  categoryName?: string | null
  organizerName: string
  location: string
  registrationStartTime: string
  registrationEndTime: string
  activityStartTime: string
  activityEndTime: string
  maxParticipants: number
  registrationCount: number
  activityStatus: number
  activityStatusText: string
  canCancel: boolean
  canShowQrCode: boolean
}

export interface RegistrationDetail extends Registration {
  activityContent?: string | null
}

export interface MyRegistrationQuery {
  status?: number
  keyword?: string
  pageNum?: number
  pageSize?: number
}

export interface CancelRegistrationRequest {
  reason?: string
}

export interface MyCheckInStatus {
  registrationId: number
  checkedIn: boolean
  checkInTime?: string | null
  checkInType?: number | null
  checkInTypeText?: string | null
}
