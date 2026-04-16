import { buildApiUrl, clearAdminToken, request, setAdminToken, upload } from './request'

const ADMIN_PROFILE_KEY = 'zchat_admin_profile'

export async function login(email, password) {
  const data = await request('/admin/auth/login', {
    method: 'POST',
    body: { email, password },
  })

  if (data?.token) {
    setAdminToken(data.token)
  }
  if (data?.admin) {
    localStorage.setItem(ADMIN_PROFILE_KEY, JSON.stringify(data.admin))
  }
  return data
}

export function logout() {
  clearAdminToken()
  localStorage.removeItem(ADMIN_PROFILE_KEY)
}

export function getAdminProfile() {
  const value = localStorage.getItem(ADMIN_PROFILE_KEY)
  if (!value) return null
  try {
    return JSON.parse(value)
  } catch {
    return null
  }
}

export async function getDashboard() {
  return request('/admin/dashboard')
}

export async function getUsers(keyword = '') {
  const query = keyword ? `?keyword=${encodeURIComponent(keyword)}` : ''
  return request(`/admin/users${query}`)
}

export async function updateUserStatus(userId, status) {
  return request(`/admin/users/${userId}/status`, {
    method: 'PUT',
    body: { status },
  })
}

export async function updateAdminRole(userId, isAdmin, role = 1) {
  return request(`/admin/users/${userId}/admin`, {
    method: 'PUT',
    body: { isAdmin, role },
  })
}

export async function getWebsiteLatest(platform = 'macos') {
  const q = `?platform=${encodeURIComponent(platform)}`
  return request(`/admin/website/latest${q}`)
}

export async function getWebsitePackages(platform = 'macos') {
  const q = `?platform=${encodeURIComponent(platform)}&limit=20`
  return request(`/admin/website/packages${q}`)
}

export async function uploadWebsitePackage({ platform, version, buildNumber, changelog, file }) {
  const formData = new FormData()
  formData.append('platform', platform)
  formData.append('version', version)
  if (buildNumber) formData.append('buildNumber', buildNumber)
  if (changelog) formData.append('changelog', changelog)
  formData.append('file', file)
  return upload('/admin/website/packages/upload', formData)
}

export async function getPublicLatestPackage(platform = 'macos') {
  const q = `?platform=${encodeURIComponent(platform)}`
  return request(`/public/website/latest${q}`)
}

export function fullDownloadUrl(downloadPath = '') {
  if (!downloadPath) return ''
  return buildApiUrl(downloadPath)
}
