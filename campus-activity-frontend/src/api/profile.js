import request from './request'

export function getProfile() {
  return request.get('/profile')
}

export function updateProfile(data) {
  return request.put('/profile', data)
}

export function uploadAvatar(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/profile/avatar', formData)
}

export function getProfileOverview() {
  return request.get('/profile/overview')
}

export function getMyRegistrations(params) {
  return request.get('/profile/registrations', { params })
}

export function getMyActivities(params) {
  return request.get('/profile/activities', { params })
}

export function getMyFavorites(params) {
  return request.get('/profile/favorites', { params })
}

export function addFavorite(activityId) {
  return request.post(`/profile/favorites/${activityId}`)
}

export function removeFavorite(activityId) {
  return request.delete(`/profile/favorites/${activityId}`)
}
