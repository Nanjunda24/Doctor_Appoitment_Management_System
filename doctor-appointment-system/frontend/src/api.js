const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080';
const STORAGE_KEY = 'careslot_auth';

export class ApiError extends Error {
  constructor(message, status, fieldErrors) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors || null;
  }
}

export function loadAuth() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY));
  } catch {
    return null;
  }
}

export function saveAuth(auth) {
  if (auth) localStorage.setItem(STORAGE_KEY, JSON.stringify(auth));
  else localStorage.removeItem(STORAGE_KEY);
}

// Called when the server says our token is no longer valid, so the UI can log out.
let onUnauthorized = () => {};
export function setUnauthorizedHandler(fn) {
  onUnauthorized = fn;
}

async function request(path, { method = 'GET', body, params } = {}) {
  const url = new URL(BASE + path);
  if (params) {
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') url.searchParams.set(k, v);
    });
  }

  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  const auth = loadAuth();
  if (auth?.token) headers.Authorization = `Bearer ${auth.token}`;

  let res;
  try {
    res = await fetch(url, { method, headers, body: body ? JSON.stringify(body) : undefined });
  } catch {
    throw new ApiError('Cannot reach the server. Is the backend running on ' + BASE + '?', 0);
  }

  if (res.status === 204) return null;
  const data = await res.json().catch(() => null);

  if (!res.ok) {
    // 401 on a call that carried a token means it expired; on login it just means bad credentials.
    if (res.status === 401 && auth?.token) onUnauthorized();
    throw new ApiError(data?.message || `Request failed (${res.status})`, res.status, data?.fieldErrors);
  }
  return data;
}

export const api = {
  // auth
  login: (email, password) => request('/api/auth/login', { method: 'POST', body: { email, password } }),
  register: (name, email, password) =>
    request('/api/auth/register', { method: 'POST', body: { name, email, password } }),
  verifyRegistration: (email, otp) =>
    request('/api/auth/register/verify-otp', { method: 'POST', body: { email, otp } }),
  resendRegistrationOtp: (email) =>
    request('/api/auth/register/resend-otp', { method: 'POST', body: { email } }),
  requestPasswordReset: (email) =>
    request('/api/auth/forgot-password', { method: 'POST', body: { email } }),
  resetPassword: (email, otp, newPassword) =>
    request('/api/auth/reset-password', { method: 'POST', body: { email, otp, newPassword } }),

  // public browsing
  searchDoctors: (params) => request('/api/doctors', { params }),
  specialties: () => request('/api/doctors/specialties'),
  doctor: (id) => request(`/api/doctors/${id}`),
  doctorSlots: (id, params) => request(`/api/doctors/${id}/slots`, { params }),

  // patient
  book: (slotId, reason) =>
    request('/api/patient/appointments', { method: 'POST', body: { slotId, reason } }),
  myAppointments: (params) => request('/api/patient/appointments', { params }),
  cancelMine: (id) => request(`/api/patient/appointments/${id}/cancel`, { method: 'PATCH' }),

  // doctor
  mySlots: (params) => request('/api/doctor/slots', { params }),
  createBulkSlots: (body) => request('/api/doctor/slots/bulk', { method: 'POST', body }),
  deleteSlot: (id) => request(`/api/doctor/slots/${id}`, { method: 'DELETE' }),
  doctorAppointments: (params) => request('/api/doctor/appointments', { params }),

  // admin
  stats: () => request('/api/admin/stats'),
  createDoctor: (body) => request('/api/admin/doctors', { method: 'POST', body }),
  adminAppointments: (params) => request('/api/admin/appointments', { params }),
  adminCancel: (id) => request(`/api/admin/appointments/${id}/cancel`, { method: 'PATCH' }),
  users: (params) => request('/api/admin/users', { params }),
};

export function formatDateTime(iso) {
  return new Date(iso).toLocaleString([], {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatTime(iso) {
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}
