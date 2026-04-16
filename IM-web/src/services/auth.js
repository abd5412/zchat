import { http } from './request'

export function sendAuthCode(payload) {
  return http.post('/auth/send-code', payload)
}

export function loginByEmail(payload) {
  return http.post('/auth/login', payload)
}

export function registerByEmail(payload) {
  return http.post('/auth/register', payload)
}

export function forgotPassword(payload) {
  return http.post('/auth/forgot-password', payload)
}

export function logoutByToken() {
  return http.post('/auth/logout')
}
