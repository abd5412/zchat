import { request } from './request'

// 获取消息列表
export function getMessageList(targetId, type, limit = 20, offset = 0) {
  return request('/messages', { 
    method: 'GET',
    params: { targetId, type, limit, offset }
  })
}

// 发送消息
export function sendMessage(data) {
  return request('/messages', { method: 'POST', data })
}

// 清空未读消息
export function clearUnreadCount(targetId, type) {
  return request(`/messages/${targetId}/read`, { 
    method: 'PUT',
    params: { type }
  })
}

// 发送已读回执
export function sendReadReceipt(data) {
  return request('/messages/read-receipt', { method: 'POST', data })
}
