import request from './request'

export function getCheckinCode(activityId) {
  return request.get(`/activities/${activityId}/checkin-code`)
}

export function generateCheckinCode(activityId) {
  return request.post(`/activities/${activityId}/checkin-code`)
}

export function studentCheckin(activityId, code) {
  return request.post(`/activities/${activityId}/checkin`, { code })
}

export function manualCheckin(activityId, data) {
  return request.post(`/activities/${activityId}/checkin/manual`, data)
}

export function getCheckins(activityId, params) {
  return request.get(`/activities/${activityId}/checkins`, { params })
}

export function getCheckinStats(activityId) {
  return request.get(`/activities/${activityId}/checkin-stats`)
}
