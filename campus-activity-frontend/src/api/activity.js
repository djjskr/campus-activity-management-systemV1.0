import request from './request'

export function getActivities(params) {
  return request.get('/activities', { params })
}

export function getActivity(id) {
  return request.get(`/activities/${id}`)
}

export function createActivity(data) {
  return request.post('/activities', data)
}

export function updateActivity(id, data) {
  return request.put(`/activities/${id}`, data)
}

export function cancelActivity(id, reason) {
  return request.post(`/activities/${id}/cancel`, { reason })
}

export function uploadCover(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/activities/upload-cover', formData)
}

export function getCategories() {
  return request.get('/categories')
}
