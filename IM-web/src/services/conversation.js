import { request } from './request'

// 获取会话列表
export function getConversationList() {
  return request('/conversations', { method: 'GET' })
}

// 创建或获取会话
export function createOrGetConversation(data) {
  return request('/conversations', { method: 'POST', data })
}

// 清空未读消息
export function clearUnreadCount(targetId, type) {
  return request(`/conversations/${targetId}/read`, { method: 'PUT', params: { type } })
}

// 设置置顶
export function setPinned(targetId, type, isPinned) {
  return request(`/conversations/${targetId}/pin`, { method: 'PUT', params: { type, isPinned } })
}

// 设置免打扰
export function setMuted(targetId, type, isMuted) {
  return request(`/conversations/${targetId}/mute`, { method: 'PUT', params: { type, isMuted } })
}

// 删除会话
export function deleteConversation(targetId, type) {
  return request(`/conversations/${targetId}`, { method: 'DELETE', params: { type } })
}
