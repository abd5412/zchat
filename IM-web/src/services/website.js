import { request } from './request'

export function getLatestPackage(platform = 'macos') {
  return request(`/public/website/latest`, {
    method: 'GET',
    params: { platform },
  })
}

export function buildDownloadUrl(path = '') {
  if (!path) return ''
  const base = import.meta.env.VITE_API_BASE_URL || ''
  if (path.startsWith('http')) return path
  return `${base}${path}`
}
