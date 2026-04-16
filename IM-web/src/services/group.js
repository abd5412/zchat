import { request } from './request'

// 创建群组
export function createGroup(data) {
  return request('/groups', { method: 'POST', data })
}

// 获取群组列表
export function getGroupList() {
  return request('/groups', { method: 'GET' })
}

// 获取群组详情
export function getGroupDetail(groupId) {
  return request(`/groups/${groupId}`, { method: 'GET' })
}

// 获取群成员列表
export function getGroupMembers(groupId) {
  return request(`/groups/${groupId}/members`, { method: 'GET' })
}

// 邀请成员入群
export function inviteMember(groupId, userId, groupNickname) {
  return request(`/groups/${groupId}/members`, { method: 'POST', data: { userId, groupNickname } })
}

// 移除群成员
export function removeMember(groupId, userId) {
  return request(`/groups/${groupId}/members/${userId}`, { method: 'DELETE' })
}

// 退出群组
export function quitGroup(groupId) {
  return request(`/groups/${groupId}/quit`, { method: 'DELETE' })
}

// 解散群组
export function dissolveGroup(groupId) {
  return request(`/groups/${groupId}`, { method: 'DELETE' })
}

// 更新群组信息
export function updateGroup(groupId, data) {
  return request(`/groups/${groupId}`, { method: 'PUT', data })
}

// 设置管理员
export function setAdmin(groupId, userId, isAdmin) {
  return request(`/groups/${groupId}/members/${userId}/admin`, { method: 'PUT', params: { isAdmin } })
}

// 转让群主
export function transferOwner(groupId, newOwnerId) {
  return request(`/groups/${groupId}/transfer`, { method: 'PUT', params: { newOwnerId } })
}
