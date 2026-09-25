import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

export const deviceApi = {
  getList: (params) => request.get('/device/list', { params }),
  getById: (id) => request.get(`/device/${id}`),
  getByTag: (tagId) => request.get(`/device/byTag/${tagId}`),
  create: (data) => request.post('/device', data),
  update: (data) => request.put('/device', data),
  delete: (id) => request.delete(`/device/${id}`)
}

export const windowGroupApi = {
  getList: () => request.get('/window-group/list'),
  getAll: () => request.get('/window-group/all'),
  getById: (id) => request.get(`/window-group/${id}`),
  create: (data) => request.post('/window-group', data),
  update: (data) => request.put('/window-group', data),
  delete: (id) => request.delete(`/window-group/${id}`)
}

export const businessTagApi = {
  getList: () => request.get('/business-tag/list'),
  getAll: () => request.get('/business-tag/all'),
  getById: (id) => request.get(`/business-tag/${id}`),
  getByDevice: (deviceId) => request.get(`/business-tag/byDevice/${deviceId}`),
  create: (data) => request.post('/business-tag', data),
  update: (data) => request.put('/business-tag', data),
  delete: (id) => request.delete(`/business-tag/${id}`),
  bind: (deviceId, tagIds) => request.post(`/business-tag/bind/${deviceId}`, tagIds),
  unbind: (deviceId, tagId) => request.delete(`/business-tag/unbind/${deviceId}/${tagId}`)
}

export const windowChangeLogApi = {
  change: (data) => request.post('/window-change-log/change', data),
  getList: (params) => request.get('/window-change-log/list', { params }),
  getByDevice: (deviceId) => request.get(`/window-change-log/byDevice/${deviceId}`)
}

export const emergencyEventApi = {
  getList: (params) => request.get('/emergency-event/list', { params }),
  getById: (id) => request.get(`/emergency-event/${id}`),
  getDevices: (id) => request.get(`/emergency-event/${id}/devices`),
  preview: (stopWindowGroupId) => request.get('/emergency-event/preview', { params: { stopWindowGroupId } }),
  create: (data) => request.post('/emergency-event', data),
  activate: (id, data) => request.post(`/emergency-event/${id}/activate`, data || {}),
  rollback: (id, data) => request.post(`/emergency-event/${id}/rollback`, data || {}),
  confirm: (id, data) => request.post(`/emergency-event/${id}/confirm`, data || {}),
  delete: (id) => request.delete(`/emergency-event/${id}`)
}