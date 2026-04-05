import axios from 'axios';

const BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080';

const api = axios.create({ baseURL: BASE_URL });

api.interceptors.request.use(cfg => {
  const token = localStorage.getItem('adminToken');
  if (token) cfg.headers.Authorization = `Bearer ${token}`;
  return cfg;
});

api.interceptors.response.use(r => r, err => {
  if (err.response?.status === 401) { localStorage.clear(); window.location.href = '/login'; }
  return Promise.reject(err);
});

export const adminApi = {
  login:           (mobile, otp) => api.post('/api/v1/auth/otp/verify', { mobile, otp }),
  getKpis:         ()            => api.get('/api/v1/analytics/platform/kpis'),
  getHeatmap:      ()            => api.get('/api/v1/analytics/heatmap'),
  getPriceTrend:   (mandal, type) => api.get(`/api/v1/analytics/price-trend?mandal=${mandal}${type ? '&type='+type : ''}`),
  getAreaIndex:    ()            => api.get('/api/v1/analytics/area-price-index'),

  searchProperties: (params)    => api.get('/api/v1/properties/search', { params }),
  approveProperty:  (id)        => api.put(`/api/v1/properties/${id}`, { status: 'ACTIVE' }),
  rejectProperty:   (id, reason) => api.put(`/api/v1/properties/${id}`, { status: 'REJECTED', agentNotes: reason }),

  getAuditLogs:    (page)       => api.get(`/api/v1/audit/recent?page=${page}&size=50`),
  getEntityAudit:  (type, id)   => api.get(`/api/v1/audit/${type}/${id}/timeline`),

  flagReview:      (id, reason) => api.patch(`/api/v1/reviews/${id}/flag`, { reason }),
};

export default api;
