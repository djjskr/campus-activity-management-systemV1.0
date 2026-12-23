import request from './request'

export function getStatisticsOverview(params) {
  return request.get('/statistics/overview', { params })
}

export function getStatisticsCharts(params) {
  return request.get('/statistics/charts', { params })
}

export function exportRegistrations(activityId, params) {
  return request.get(`/activities/${activityId}/registrations/export`, {
    params,
    responseType: 'blob'
  })
}

export function exportCheckins(activityId, params) {
  return request.get(`/activities/${activityId}/checkins/export`, {
    params,
    responseType: 'blob'
  })
}
