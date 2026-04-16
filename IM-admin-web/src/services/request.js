const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'
const ADMIN_TOKEN_KEY = 'zchat_admin_token'
const ADMIN_PROFILE_KEY = 'zchat_admin_profile'

export function getAdminToken() {
  return localStorage.getItem(ADMIN_TOKEN_KEY) || ''
}

export function setAdminToken(token) {
  if (!token) return
  localStorage.setItem(ADMIN_TOKEN_KEY, token)
}

export function clearAdminToken() {
  localStorage.removeItem(ADMIN_TOKEN_KEY)
}

function clearAdminSession() {
  clearAdminToken()
  localStorage.removeItem(ADMIN_PROFILE_KEY)
}

export function buildApiUrl(path) {
  return path.startsWith('http') ? path : `${API_BASE}${path}`
}

function applyAuthHeader(headers) {
  const token = getAdminToken()
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }
}

function syncAuthTokenFromResp(resp) {
  const authHeader = resp.headers.get('Authorization') || resp.headers.get('authorization')
  if (authHeader && authHeader.startsWith('Bearer ')) {
    setAdminToken(authHeader.slice(7).trim())
  }
}

function handleUnauthorized() {
  clearAdminSession()
  if (window.location.pathname !== '/login') {
    window.location.replace('/login')
  }
}

export async function request(path, options = {}) {
  const url = buildApiUrl(path)
  const headers = new Headers(options.headers || {})
  headers.set('Content-Type', 'application/json')
  applyAuthHeader(headers)

  const resp = await fetch(url, {
    method: options.method || 'GET',
    headers,
    body: options.body ? JSON.stringify(options.body) : undefined,
  })

  syncAuthTokenFromResp(resp)

  const text = await resp.text()
  const data = text ? JSON.parse(text) : {}

  if (!resp.ok) {
    const err = new Error(data.message || '请求失败')
    err.status = resp.status
    if (resp.status === 401) {
      handleUnauthorized()
    }
    throw err
  }

  return data
}

export async function upload(path, formData) {
  const url = buildApiUrl(path)
  const headers = new Headers()
  applyAuthHeader(headers)

  const resp = await fetch(url, {
    method: 'POST',
    headers,
    body: formData,
  })

  syncAuthTokenFromResp(resp)

  const text = await resp.text()
  const data = text ? JSON.parse(text) : {}

  if (!resp.ok) {
    const err = new Error(data.message || '上传失败')
    err.status = resp.status
    if (resp.status === 401) {
      handleUnauthorized()
    }
    throw err
  }

  return data
}
