const API_BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080';

async function request(path, options = {}) {
  const session = getSession();
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {})
  };

  if (session?.token && !headers.Authorization) {
    headers.Authorization = `Bearer ${session.token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers
  });

  const text = await res.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = text;
  }

  if (!res.ok) {
    const message =
      (data && typeof data === 'object' && (data.message || data.error)) ||
      (typeof data === 'string' && data) ||
      `Request failed (${res.status})`;
    throw new Error(message);
  }

  return data;
}

export function getSession() {
  try {
    const raw = localStorage.getItem('webhook_session');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveSession(session) {
  localStorage.setItem('webhook_session', JSON.stringify(session));
}

export function clearSession() {
  localStorage.removeItem('webhook_session');
}

export const api = {
  signup: (body) => request('/signup', { method: 'POST', body: JSON.stringify(body) }),
  login: (body) => request('/login', { method: 'POST', body: JSON.stringify(body) }),

  getApiKeys: (userId) => request(`/api/api-keys?userId=${userId}`),
  createApiKey: (userId) => request(`/api/api-keys?userId=${userId}`, { method: 'POST' }),
  rotateApiKey: (id, userId) => request(`/api/api-keys/${id}?userId=${userId}`, { method: 'PUT' }),
  revokeApiKey: (id, userId) => request(`/api/api-keys/${id}/revoke?userId=${userId}`, { method: 'PATCH' }),
  deleteApiKey: (id, userId) => request(`/api/api-keys/${id}?userId=${userId}`, { method: 'DELETE' }),
  validateApiKey: (rawKey) =>
    request('/api/api-keys/validate', {
      method: 'POST',
      headers: { 'X-API-Key': rawKey }
    }),

  getEndpoints: (userId) => request(`/api/endpoints?userId=${userId}`),
  createEndpoint: (userId, body) =>
    request(`/api/endpoints?userId=${userId}`, { method: 'POST', body: JSON.stringify(body) }),
  updateEndpoint: (id, userId, body) =>
    request(`/api/endpoints/${id}?userId=${userId}`, { method: 'PUT', body: JSON.stringify(body) }),
  deleteEndpoint: (id, userId) => request(`/api/endpoints/${id}?userId=${userId}`, { method: 'DELETE' }),
  matchEndpoints: (userId, eventType) =>
    request(`/api/endpoints/match?userId=${userId}&eventType=${eventType}`),

  getEvents: (userId) => request(`/api/events?userId=${userId}`),
  createEvent: (body, enqueue = false) =>
    request(`/api/events?enqueue=${enqueue}`, { method: 'POST', body: JSON.stringify(body) }),

  enqueueEvent: (eventId) => request(`/api/deliveries/enqueue/${eventId}`, { method: 'POST' }),
  getDeliveryAttempts: (eventId) => request(`/api/deliveries/event/${eventId}`),
  replayDelivery: (attemptId) => request(`/api/deliveries/${attemptId}/replay`, { method: 'POST' }),
  retryFailed: () => request('/api/deliveries/retry', { method: 'POST' })
};
