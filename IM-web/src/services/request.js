const DEFAULT_TIMEOUT = 10000
const AUTH_FREE_PATHS = new Set([
  '/auth/login',
  '/auth/register',
  '/auth/forgot-password',
  '/auth/send-code',
])

function isAuthFreePath(url = '') {
  return AUTH_FREE_PATHS.has(url) || url.startsWith('/public/')
}

function redirectToLogin() {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  // 显示被顶号的提示
  if (window.location.pathname !== '/login') {
    window.$notify.warning('您的账号已在其他设备登录，请重新登录')
    window.location.href = '/login'
  }
}

function isInvalidTokenResponse(response, result) {
  if (response.status === 401) return true
  const message = String(result?.message || '').toLowerCase()
  return message.includes('unauthorized') || message.includes('token invalid')
}

function buildQuery(params = {}) {
  const query = new URLSearchParams()

  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return
    query.append(key, String(value))
  })

  const queryString = query.toString()
  return queryString ? `?${queryString}` : ''
}

function withTimeout(timeout = DEFAULT_TIMEOUT) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), timeout)
  return { signal: controller.signal, clear: () => clearTimeout(timer) }
}

export async function request(url, options = {}) {
  const baseURL = import.meta.env.VITE_API_BASE_URL || ''
  const token = localStorage.getItem('token')
  const isAuthFreeRequest = isAuthFreePath(url)
  const { method = 'GET', params, data, headers = {}, timeout = DEFAULT_TIMEOUT } = options

  if (!isAuthFreeRequest && !token) {
    redirectToLogin()
    throw new Error('Token not found, redirect to login.')
  }

  const finalURL = `${baseURL}${url}${buildQuery(params)}`
  const { signal, clear } = withTimeout(timeout)

  try {
    const response = await fetch(finalURL, {
      method,
      signal,
      headers: {
        'Content-Type': 'application/json',
        'X-Client-Source': 'Web',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...headers,
      },
      body: data ? JSON.stringify(data) : undefined,
    })

    const result = await response.json().catch(() => ({}))

    if (!response.ok) {
      if (!isAuthFreeRequest && isInvalidTokenResponse(response, result)) {
        redirectToLogin()
        throw new Error('Token invalid, redirect to login.')
      }
      throw new Error(result.message || `Request failed with status ${response.status}`)
    }

    // 提取响应中的数据
    if (result.friends) return result.friends
    if (result.users) return result.users
    if (result.requests) return result.requests
    if (result.members) return result.members
    if (result.conversations) return result.conversations
    return result
  } catch (error) {
    if (error.name === 'AbortError') {
      throw new Error('Request timeout, please try again.')
    }
    throw error
  } finally {
    clear()
  }
}

export const http = {
  get(url, options = {}) {
    return request(url, { ...options, method: 'GET' })
  },
  post(url, data, options = {}) {
    return request(url, { ...options, method: 'POST', data })
  },
  put(url, data, options = {}) {
    return request(url, { ...options, method: 'PUT', data })
  },
  delete(url, options = {}) {
    return request(url, { ...options, method: 'DELETE' })
  },
}
