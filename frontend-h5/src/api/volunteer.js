import request from './request'

export function applyVolunteerApi(data) {
  return request.post('/api/volunteers/apply', data)
}

export function getMyVolunteerApi(params) {
  return request.get('/api/volunteers/my', { params })
}

export function getAdminVolunteersApi(params) {
  return request.get('/api/admin/volunteers', { params })
}

export function reviewVolunteerApi(id, data) {
  return request.put(`/api/admin/volunteers/${id}/review`, data)
}

export function getMyVolunteerStatusApi() {
  return request.get('/api/volunteers/status')
}
