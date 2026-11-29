import api from './axiosInstance';

export const authApi = {
  register: (payload) => api.post('/api/auth/register', payload)
};

export const patientApi = {
  list: () => api.get('/api/patients'),
  byEmail: (email) => api.get(`/api/patients/email/${encodeURIComponent(email)}`),
  create: (payload) => api.post('/api/patients', payload),
  update: (id, payload) => api.put(`/api/patients/${id}`, payload)
};

export const practitionerApi = {
  list: () => api.get('/api/practitioners'),
  get: (id) => api.get(`/api/practitioners/${id}`),
  create: (payload) => api.post('/api/practitioners', payload),
  update: (id, payload) => api.put(`/api/practitioners/${id}`, payload),
  availability: (id) => api.get(`/api/practitioners/${id}/availability/slots`)
};

export const appointmentApi = {
  patient: (id) => api.get(`/api/appointments/patient/${id}`),
  practitioner: (id) => api.get(`/api/appointments/practitioner/${id}`),
  create: (payload) => api.post('/api/appointments', payload),
  action: (id, action, payload) => api.put(`/api/appointments/${id}/${action}`, payload)
};

export const prescriptionApi = {
  patient: (id) => api.get(`/api/prescriptions/patient/${id}`),
  create: (payload) => api.post('/api/prescriptions', payload)
};

export const medicalRecordApi = {
  patient: (id) => api.get(`/api/medical-records/patient/${id}`),
  practitioner: (id) => api.get(`/api/medical-records/practitioner/${id}`),
  history: (id) => api.get(`/api/medical-records/${id}/history`),
  create: (payload) => api.post('/api/medical-records', payload),
  update: (id, payload) => api.put(`/api/medical-records/${id}`, payload),
  remove: (id) => api.delete(`/api/medical-records/${id}`)
};

export const notificationApi = {
  list: (id) => api.get(`/api/notifications/user/${id}`),
  markRead: (id) => api.put(`/api/notifications/${id}/read`),
  markAllRead: (id) => api.put(`/api/notifications/user/${id}/read-all`),
  remove: (id) => api.delete(`/api/notifications/${id}`)
};
