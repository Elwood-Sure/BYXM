import request from './request'

export function getAdminVolunteersApi(params) {
  return request.get('/api/admin/volunteers', { params })
}

export function reviewVolunteerApi(id, data) {
  return request.put(`/api/admin/volunteers/${id}/review`, data)
}
