import { REGISTRATION_STATUS } from '@/types/registration'
import { ACTIVITY_STATUS } from '@/types/manageActivity'

export function formatDateTime(value?: string | null): string {
  if (!value) {
    return '-'
  }

  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(value))
}

export function formatShortDateTime(value?: string | null): string {
  if (!value) {
    return '-'
  }

  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(value))
}

export function formatDateTimeRange(start?: string | null, end?: string | null): string {
  return `${formatDateTime(start)} - ${formatDateTime(end)}`
}

export function registrationStatusType(status: number): 'success' | 'info' | 'warning' | 'danger' {
  if (status === REGISTRATION_STATUS.REGISTERED) {
    return 'success'
  }
  if (status === REGISTRATION_STATUS.CANCELLED) {
    return 'info'
  }
  if (status === REGISTRATION_STATUS.WAITLISTED) {
    return 'warning'
  }
  return 'danger'
}

export function activityStatusText(status: number, fallback?: string | null): string {
  const map: Record<number, string> = {
    [ACTIVITY_STATUS.DRAFT]: '草稿',
    [ACTIVITY_STATUS.PENDING_REVIEW]: '待审核',
    [ACTIVITY_STATUS.PUBLISHED]: '已发布',
    [ACTIVITY_STATUS.REGISTRATION_CLOSED]: '报名截止',
    [ACTIVITY_STATUS.IN_PROGRESS]: '进行中',
    [ACTIVITY_STATUS.FINISHED]: '已结束',
    [ACTIVITY_STATUS.CANCELLED]: '已取消',
    [ACTIVITY_STATUS.REJECTED]: '审核驳回',
  }
  return map[status] || fallback || '未知'
}

export function activityStatusType(status: number): 'success' | 'info' | 'warning' | 'danger' {
  if (status === ACTIVITY_STATUS.PUBLISHED || status === ACTIVITY_STATUS.IN_PROGRESS) {
    return 'success'
  }
  if (status === ACTIVITY_STATUS.PENDING_REVIEW) {
    return 'warning'
  }
  if (status === ACTIVITY_STATUS.REJECTED || status === ACTIVITY_STATUS.CANCELLED) {
    return 'danger'
  }
  return 'info'
}

export function percent(value: number): string {
  return `${Math.round(value * 100)}%`
}
