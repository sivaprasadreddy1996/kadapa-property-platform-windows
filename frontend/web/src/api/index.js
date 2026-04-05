import axios from 'axios';

const BASE_URL = import.meta.env.VITE_API_URL || '';

function readStoredUser() {
  const directUserId = localStorage.getItem('userId');
  const directRole = localStorage.getItem('userRole');

  if (directUserId || directRole) {
    return { userId: directUserId, role: directRole };
  }

  try {
    const persisted = JSON.parse(localStorage.getItem('kadapa-auth') || '{}');
    return {
      userId: persisted?.state?.user?.userId || null,
      role: persisted?.state?.user?.role || null,
    };
  } catch {
    return { userId: null, role: null };
  }
}

const api = axios.create({
  baseURL: BASE_URL,
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
});

// Attach JWT to every request
api.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken');
  const { userId, role } = readStoredUser();

  if (token) config.headers.Authorization = `Bearer ${token}`;
  if (userId) config.headers['X-User-Id'] = userId;
  if (role) config.headers['X-User-Role'] = role;

  return config;
});

// Auto-refresh on 401
api.interceptors.response.use(
  res => res,
  async err => {
    const original = err.config;
    if (err.response?.status === 401 && !original._retry) {
      original._retry = true;
      try {
        const refreshToken = localStorage.getItem('refreshToken');
        const { data } = await axios.post(`${BASE_URL}/api/v1/auth/refresh`, { refreshToken });
        localStorage.setItem('accessToken', data.accessToken);
        original.headers.Authorization = `Bearer ${data.accessToken}`;
        return api(original);
      } catch {
        localStorage.clear();
        window.location.href = '/login';
      }
    }
    return Promise.reject(err);
  }
);

// ── Auth ──────────────────────────────────────────────────────────────────────
export const authApi = {
  sendOtp: (mobile) => api.post('/api/v1/auth/otp/send', { mobile }),
  verifyOtp: (mobile, otp, role, name) =>
    api.post('/api/v1/auth/otp/verify', { mobile, otp, role, name }),
  getMe: () => api.get('/api/v1/auth/me'),
  updateFcmToken: (fcmToken) => api.put('/api/v1/auth/fcm-token', { fcmToken }),
};

// ── Properties ────────────────────────────────────────────────────────────────
export const propertyApi = {
  search: (params) => api.get('/api/v1/properties/search', { params }),
  nearby: (lat, lng, radiusKm = 5) =>
    api.get('/api/v1/properties/nearby', { params: { lat, lng, radiusKm } }),
  getById: (id) => api.get(`/api/v1/properties/${id}`),
  getFeatured: () => api.get('/api/v1/properties/featured'),
  getFeatureFlags: () => api.get('/api/v1/properties/features'),
  create: (data) => api.post('/api/v1/properties', data),
  update: (id, data) => api.put(`/api/v1/properties/${id}`, data),
  markSold: (id) => api.patch(`/api/v1/properties/${id}/sold`),
  getMyListings: () => api.get('/api/v1/properties/agent/my-listings'),
};

export const enquiryApi = {
  create: (data) => api.post('/api/v1/enquiries', data),
  getBuyerMine: () => api.get('/api/v1/enquiries/buyer/mine'),
};

export const purchaseJourneyApi = {
  getMine: () => api.get('/api/v1/properties/purchase-journeys/mine'),
  getById: (journeyId) => api.get(`/api/v1/properties/purchase-journeys/${journeyId}`),
  getByProperty: (propertyId) => api.get(`/api/v1/properties/${propertyId}/purchase-journey`),
  start: (propertyId, data) => api.post(`/api/v1/properties/${propertyId}/purchase-journey`, data),
  update: (journeyId, data) => api.patch(`/api/v1/properties/purchase-journeys/${journeyId}`, data),
  updateDocument: (journeyId, documentKey, data) =>
    api.patch(`/api/v1/properties/purchase-journeys/${journeyId}/documents/${documentKey}`, data),
  updateLegalTask: (journeyId, taskKey, data) =>
    api.patch(`/api/v1/properties/purchase-journeys/${journeyId}/legal/${taskKey}`, data),
  updateMilestone: (journeyId, milestoneKey, data) =>
    api.patch(`/api/v1/properties/purchase-journeys/${journeyId}/milestones/${milestoneKey}`, data),
  sendMilestoneReminder: (journeyId, milestoneKey) =>
    api.post(`/api/v1/properties/purchase-journeys/${journeyId}/milestones/${milestoneKey}/reminder`),
  complete: (journeyId) => api.post(`/api/v1/properties/purchase-journeys/${journeyId}/complete`),
};

// ── Media ─────────────────────────────────────────────────────────────────────
export const mediaApi = {
  uploadPhotos: (propertyId, files, onProgress) => {
    const form = new FormData();
    files.forEach(f => form.append('files', f));
    return api.post(`/api/v1/media/photos/${propertyId}`, form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: p => onProgress && onProgress(Math.round((p.loaded * 100) / p.total)),
    });
  },
  uploadVideo: (propertyId, file) => {
    const form = new FormData();
    form.append('file', file);
    return api.post(`/api/v1/media/video/${propertyId}`, form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  uploadDocument: (propertyId, file) => {
    const form = new FormData();
    form.append('file', file);
    return api.post(`/api/v1/media/document/${propertyId}`, form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
};

export default api;
