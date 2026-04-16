import { request } from './request'

// 获取好友列表
export function getFriendList() {
  return request('/friends', { method: 'GET' })
}

// 搜索用户
export function searchUsers(keyword) {
  return request('/friends/search', { method: 'GET', params: { keyword } })
}

// 发送好友申请
export function sendFriendRequest(data) {
  return request('/friends/requests', { method: 'POST', data })
}

// 获取收到的好友申请
export function getReceivedRequests() {
  return request('/friends/requests/received', { method: 'GET' })
}

// 获取发送的好友申请
export function getSentRequests() {
  return request('/friends/requests/sent', { method: 'GET' })
}

// 处理好友申请
export function handleFriendRequest(data) {
  return request(`/friends/requests/${data.requestId}`, { method: 'PUT', data: { status: data.status } })
}

// 删除好友
export function removeFriend(friendId) {
  return request(`/friends/${friendId}`, { method: 'DELETE' })
}

// 更新好友备注
export function updateRemark(data) {
  return request(`/friends/${data.friendId}/remark`, { method: 'PUT', data: { remark: data.remark } })
}
