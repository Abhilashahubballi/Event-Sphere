const TOKEN_KEY = 'es_token'
export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (t) => (t ? localStorage.setItem(TOKEN_KEY, t) : localStorage.removeItem(TOKEN_KEY))

async function request(path, { method = 'GET', body, raw } = {}) {
  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body) headers['Content-Type'] = 'application/json'
  const res = await fetch(`/api${path}`, { method, headers, body: body ? JSON.stringify(body) : undefined })
  if (res.status === 401 && token) { setToken(null); window.dispatchEvent(new Event('es-logout')) }
  if (!res.ok) {
    let msg = 'Something went wrong. Try again.'
    try { msg = (await res.json()).error || msg } catch { /* non-JSON error */ }
    throw new Error(msg)
  }
  return raw ? res : res.json()
}

export const api = {
  register: (b) => request('/auth/register', { method: 'POST', body: b }),
  login: (b) => request('/auth/login', { method: 'POST', body: b }),
  events: (p) => request(`/events?${new URLSearchParams(p)}`),
  event: (id) => request(`/events/${id}`),
  book: (b) => request('/bookings', { method: 'POST', body: b }),
  myBookings: () => request('/bookings/mine'),
  cancel: (id) => request(`/bookings/${id}/cancel`, { method: 'POST' }),
  qr: async (code) => URL.createObjectURL(await (await request(`/tickets/${code}/qr`, { raw: true })).blob()),
  orgEvents: () => request('/organizer/events'),
  createEvent: (b) => request('/events', { method: 'POST', body: b }),
  publish: (id) => request(`/events/${id}/publish`, { method: 'POST' }),
  stats: (id) => request(`/events/${id}/stats`),
  checkIn: (code) => request('/checkin', { method: 'POST', body: { code } }),
}
