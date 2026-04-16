import { http } from './request'

// 获取当前用户信息
export function getMyProfile() {
  return http.get('/users/me')
}

// 更新用户资料
export function updateProfile(data) {
  return http.put('/users/me', data)
}
