export const ROLE_LABELS = {
  ADMIN: '管理员',
  ORGANIZER: '活动组织者',
  STUDENT: '学生'
}

export const ACTIVITY_STATUS_LABELS = {
  REGISTRATION: '报名中',
  ONGOING: '进行中',
  ENDED: '已结束',
  CANCELED: '已取消'
}

export const REGISTRATION_STATUS_LABELS = {
  PENDING: '待审核',
  APPROVED: '已通过',
  REJECTED: '已拒绝',
  CANCELED: '已取消'
}

export const CHECKIN_STATUS_LABELS = {
  CHECKED_IN: '已签到',
  ABSENT: '缺席',
  NOT_CHECKED_IN: '未签到'
}

export const APPLICATION_STATUS_LABELS = {
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已驳回'
}

export const ACCOUNT_STATUS_LABELS = {
  NORMAL: '正常',
  DISABLED: '禁用'
}

export const NOTIFICATION_TYPE_LABELS = {
  REGISTRATION_NEW: '新报名',
  REGISTRATION_APPROVED: '报名通过',
  REGISTRATION_REJECTED: '报名未通过',
  REGISTRATION_CANCELED: '取消报名',
  ACTIVITY_CHANGED: '活动变更',
  ACTIVITY_CANCELED: '活动取消',
  ORGANIZER_APPROVED: '组织者申请通过',
  ORGANIZER_REJECTED: '组织者申请驳回',
  REMINDER_MANUAL: '活动提醒',
  REMINDER_AUTO: '自动提醒'
}

export function roleLabel(role) {
  return ROLE_LABELS[role] || role || '-'
}

export function activityStatusLabel(status) {
  return ACTIVITY_STATUS_LABELS[status] || status || '-'
}

export function registrationStatusLabel(status) {
  return REGISTRATION_STATUS_LABELS[status] || status || '-'
}

export function checkinStatusLabel(status) {
  return CHECKIN_STATUS_LABELS[status] || status || '-'
}

export function checkinMethodLabel(method) {
  return {
    CODE: '签到码',
    MANUAL: '手动签到',
    ABSENT: '缺席确认'
  }[method] || method || '-'
}

export function applicationStatusLabel(status) {
  return APPLICATION_STATUS_LABELS[status] || status || '-'
}

export function activityStatusType(status) {
  return {
    REGISTRATION: 'primary',
    ONGOING: 'warning',
    ENDED: 'info',
    CANCELED: 'danger'
  }[status] || 'info'
}

export function registrationStatusType(status) {
  return {
    PENDING: 'warning',
    APPROVED: 'success',
    REJECTED: 'danger',
    CANCELED: 'info'
  }[status] || 'info'
}

export function checkinStatusType(status) {
  return {
    CHECKED_IN: 'success',
    ABSENT: 'danger',
    NOT_CHECKED_IN: 'info'
  }[status] || 'info'
}

export function applicationStatusType(status) {
  return {
    PENDING: 'warning',
    APPROVED: 'success',
    REJECTED: 'danger'
  }[status] || 'info'
}

export function roleType(role) {
  return {
    ADMIN: 'danger',
    ORGANIZER: 'warning',
    STUDENT: 'success'
  }[role] || 'info'
}

export function notificationTypeLabel(type) {
  return NOTIFICATION_TYPE_LABELS[type] || type || '通知'
}

export function formatDateTime(value, withSeconds = false) {
  if (!value) {
    return '-'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return String(value)
  }
  const pad = (n) => String(n).padStart(2, '0')
  const base = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
  return withSeconds ? `${base}:${pad(date.getSeconds())}` : base
}

export function formatDateOnly(value) {
  if (!value) {
    return '-'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return String(value)
  }
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function formatPeriod(start, end) {
  if (!start && !end) {
    return '-'
  }
  return `${formatDateTime(start)} - ${formatDateTime(end)}`
}

export function toDateParam(date) {
  if (!date) {
    return undefined
  }
  return formatDateOnly(date)
}

export function percent(value) {
  if (value === null || value === undefined || Number.isNaN(Number(value))) {
    return '0%'
  }
  return `${Number(value).toFixed(2).replace(/\.00$/, '')}%`
}

export function avatarText(name) {
  if (!name) {
    return '校'
  }
  return String(name).trim().slice(0, 1)
}

export function formatFileSize(bytes) {
  if (!bytes) {
    return '0 KB'
  }
  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(1)} KB`
  }
  return `${(bytes / 1024 / 1024).toFixed(2)} MB`
}
