import request from './request'

export function getNotifications(params) {
  return request.get('/notifications', { params })
}

export function getUnreadCount() {
  return request.get('/notifications/unread-count')
}

export function markNotificationRead(id) {
  return request.put(`/notifications/${id}/read`)
}

export function markAllNotificationsRead() {
  return request.put('/notifications/read-all')
}

export function sendReminder(activityId) {
  return request.post(`/activities/${activityId}/reminders`)
}

export function getAnnouncements() {
  return request.get('/announcements')
}

export function getAdminAnnouncements() {
  return request.get('/admin/announcements')
}

export function createAnnouncement(data) {
  return request.post('/admin/announcements', data)
}

export function updateAnnouncement(id, data) {
  return request.put(`/admin/announcements/${id}`, data)
}
