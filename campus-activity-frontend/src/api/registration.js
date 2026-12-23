import request from './request'

export function registerActivity(activityId, data) {
  return request.post(`/activities/${activityId}/registrations`, data)
}

export function cancelRegistration(registrationId) {
  return request.delete(`/registrations/${registrationId}`)
}

export function reviewRegistration(registrationId, data) {
  return request.put(`/registrations/${registrationId}/review`, data)
}

export function getActivityRegistrations(activityId, params) {
  return request.get(`/activities/${activityId}/registrations`, { params })
}

export function getRegistrationStats(activityId) {
  return request.get(`/activities/${activityId}/registration-stats`)
}
