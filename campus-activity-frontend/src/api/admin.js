import request from './request'

export function getOrganizerApplications(params) {
  return request.get('/admin/organizer-applications', { params })
}

export function reviewOrganizerApplication(id, data) {
  return request.put(`/admin/organizer-applications/${id}/review`, data)
}

export function getAdminCategories() {
  return request.get('/admin/categories')
}

export function createCategory(data) {
  return request.post('/admin/categories', data)
}

export function updateCategory(id, data) {
  return request.put(`/admin/categories/${id}`, data)
}

export function deleteCategory(id) {
  return request.delete(`/admin/categories/${id}`)
}

export function getUsers(params) {
  return request.get('/admin/users', { params })
}

export function updateUserStatus(id, accountStatus) {
  return request.put(`/admin/users/${id}/status`, { accountStatus })
}

export function getLogs(params) {
  return request.get('/admin/logs', { params })
}
