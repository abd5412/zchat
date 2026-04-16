<script setup>
import { ref, onMounted, watch } from 'vue'
import { ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { getFriendList, searchUsers, sendFriendRequest, getReceivedRequests, getSentRequests, handleFriendRequest, removeFriend, updateRemark } from '@/services/friend'
import { logoutByToken } from '@/services/auth'

const router = useRouter()

const friends = ref([])
const searchKeyword = ref('')
const searchResults = ref([])
const isSearching = ref(false)
const receivedRequests = ref([])
const sentRequests = ref([])
const isLoading = ref(false)
const showRequestModal = ref(false)
const selectedRequest = ref(null)
const selectedFriend = ref(null)
const remarkModalVisible = ref(false)
const newRemark = ref('')
const activeTab = ref('received') // 'received' or 'sent'

// 从localStorage获取token
const getToken = () => {
  return localStorage.getItem('token')
}

// 检查登录状态
const checkLoginStatus = () => {
  if (!getToken()) {
    router.push('/login')
  }
}

// 退出登录
async function logout() {
  try {
    await logoutByToken()
  } catch (error) {
    console.warn('logout api failed', error)
  } finally {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    router.push('/login')
  }
}

// 跳转到聊天页面
function goToDashboard() {
  router.push('/dashboard')
}

// 跳转到群组页面
function goToGroups() {
  router.push('/groups')
}

// 跳转到与好友的聊天页面
function goToChat(friend) {
  router.push({ 
    path: '/dashboard',
    query: { 
      type: 'friend',
      id: friend.friendId,
      name: friend.remark || friend.friendDisplayName
    }
  })
}

// 加载好友列表
async function loadFriends() {
  isLoading.value = true
  try {
    friends.value = await getFriendList()
  } catch (error) {
    console.error('加载好友列表失败:', error)
    window.$notify.error('加载好友列表失败')
  } finally {
    isLoading.value = false
  }
}

// 加载收到的好友申请
async function loadReceivedRequests() {
  try {
    receivedRequests.value = await getReceivedRequests()
  } catch (error) {
    console.error('加载好友申请失败:', error)
    window.$notify.error('加载好友申请失败')
  }
}

// 加载发送的好友申请
async function loadSentRequests() {
  try {
    sentRequests.value = await getSentRequests()
  } catch (error) {
    console.error('加载发送的好友申请失败:', error)
    window.$notify.error('加载发送的好友申请失败')
  }
}

// 搜索用户
async function handleSearch() {
  if (!searchKeyword.value.trim()) {
    searchResults.value = []
    return
  }
  
  isSearching.value = true
  try {
    searchResults.value = await searchUsers(searchKeyword.value)
  } catch (error) {
    console.error('搜索用户失败:', error)
    window.$notify.error('搜索用户失败: ' + error.message)
  } finally {
    isSearching.value = false
  }
}

// 发送好友申请
async function sendRequest(userId) {
  try {
    await sendFriendRequest({ toUserId: userId, message: '请求添加你为好友' })
    // 刷新搜索结果
    await handleSearch()
    // 刷新发送的申请列表
    await loadSentRequests()
    window.$notify.success('好友申请已发送')
  } catch (error) {
    console.error('发送好友申请失败:', error)
    window.$notify.error('发送好友申请失败: ' + error.message)
  }
}

// 打开好友申请处理模态框
function openRequestModal(request) {
  selectedRequest.value = request
  showRequestModal.value = true
}

// 处理好友申请
async function handleRequest(status) {
  if (!selectedRequest.value) return
  
  try {
    await handleFriendRequest({ requestId: selectedRequest.value.id, status })
    // 刷新好友列表和申请列表
    await loadFriends()
    await loadReceivedRequests()
    showRequestModal.value = false
    selectedRequest.value = null
    window.$notify.success(status === 1 ? '已同意好友申请' : '已拒绝好友申请')
  } catch (error) {
    console.error('处理好友申请失败:', error)
    window.$notify.error('处理好友申请失败: ' + error.message)
  }
}

// 打开备注编辑模态框
function openRemarkModal(friend) {
  selectedFriend.value = friend
  newRemark.value = friend.remark || ''
  remarkModalVisible.value = true
}

// 更新好友备注
async function updateFriendRemark() {
  if (!selectedFriend.value) return
  
  try {
    await updateRemark({ friendId: selectedFriend.value.id, remark: newRemark.value })
    // 刷新好友列表
    await loadFriends()
    remarkModalVisible.value = false
    selectedFriend.value = null
    window.$notify.success('备注已更新')
  } catch (error) {
    console.error('更新备注失败:', error)
    window.$notify.error('更新备注失败: ' + error.message)
  }
}

// 删除好友
async function removeFriendConfirm(friendId) {
  try {
    await ElMessageBox.confirm('确定要删除这个好友吗？', '删除好友', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await removeFriend(friendId)
    // 刷新好友列表
    await loadFriends()
    window.$notify.success('好友已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      return
    }
    console.error('删除好友失败:', error)
    window.$notify.error('删除好友失败: ' + error.message)
  }
}

onMounted(() => {
  checkLoginStatus()
  loadFriends()
  loadReceivedRequests()
  loadSentRequests()
})
</script>

<template>
  <div class="friend-page">
    <!-- 侧边栏 -->
    <aside class="sidebar">
      <div class="header">
        <h1>即时通讯</h1>
        <button class="logout-btn" @click="logout">退出登录</button>
      </div>
      
      <div class="nav">
        <button @click="goToDashboard" class="nav-btn">
          <span class="icon">💬</span>
          <span>聊天</span>
        </button>
        <button @click="goToGroups" class="nav-btn">
          <span class="icon">👥</span>
          <span>群组</span>
        </button>
      </div>
    </aside>
    
    <!-- 主内容 -->
    <main class="content">
      <div class="page-header">
        <h2>好友管理</h2>
        
        <!-- 搜索用户 -->
        <div class="search-bar">
          <input 
            v-model="searchKeyword" 
            placeholder="搜索用户..." 
            class="search-input"
            @input="handleSearch"
          />
          <button @click="handleSearch" class="search-btn" :disabled="isSearching">
            {{ isSearching ? '搜索中...' : '搜索' }}
          </button>
        </div>
      </div>
      
      <!-- 搜索结果 -->
      <div v-if="searchResults.length > 0" class="section">
        <h3>搜索结果</h3>
        <div class="user-list">
          <div class="user-item" v-for="user in searchResults" :key="user.id">
            <div class="user-info">
              <div class="avatar">
                <img v-if="user.avatarUrl" :src="user.avatarUrl" :alt="user.displayName">
                <span v-else class="avatar-placeholder">{{ user.displayName.charAt(0) }}</span>
              </div>
              <div class="info">
                <div class="name">{{ user.displayName }}</div>
                <div class="email">{{ user.email }}</div>
              </div>
            </div>
            <button class="add-btn" @click="sendRequest(user.id)">
              添加好友
            </button>
          </div>
        </div>
      </div>
      
      <!-- 好友申请 -->
      <div v-if="receivedRequests.length > 0 || sentRequests.length > 0" class="section">
        <h3>好友申请</h3>
        
        <!-- 申请标签页 -->
        <div class="tabs">
          <button 
            class="tab" 
            :class="{ active: activeTab === 'received' }" 
            @click="activeTab = 'received'"
          >
            收到的申请 <span v-if="receivedRequests.length > 0" class="badge">{{ receivedRequests.length }}</span>
          </button>
          <button 
            class="tab" 
            :class="{ active: activeTab === 'sent' }" 
            @click="activeTab = 'sent'"
          >
            发送的申请 <span v-if="sentRequests.length > 0" class="badge">{{ sentRequests.length }}</span>
          </button>
        </div>
        
        <!-- 收到的申请 -->
        <div v-if="activeTab === 'received'" class="request-list">
          <div v-if="receivedRequests.length === 0" class="empty-state">
            <p>暂无收到的好友申请</p>
          </div>
          <div v-else class="request-item" v-for="request in receivedRequests" :key="request.id">
            <div class="request-info">
              <div class="user-info">
                <div class="avatar">
                  <img v-if="request.fromUserAvatarUrl" :src="request.fromUserAvatarUrl" :alt="request.fromUserDisplayName">
                  <span v-else class="avatar-placeholder">{{ request.fromUserDisplayName.charAt(0) }}</span>
                </div>
                <div class="info">
                  <div class="name">{{ request.fromUserDisplayName }}</div>
                  <div class="email">{{ request.fromUserEmail }}</div>
                  <div class="message">{{ request.message }}</div>
                </div>
              </div>
              <div class="request-time">{{ new Date(request.createdAt).toLocaleString() }}</div>
            </div>
            <div class="request-actions">
              <button class="accept-btn" @click="openRequestModal(request)">
                处理
              </button>
            </div>
          </div>
        </div>
        
        <!-- 发送的申请 -->
        <div v-if="activeTab === 'sent'" class="request-list">
          <div v-if="sentRequests.length === 0" class="empty-state">
            <p>暂无发送的好友申请</p>
          </div>
          <div v-else class="request-item" v-for="request in sentRequests" :key="request.id">
            <div class="request-info">
              <div class="user-info">
                <div class="avatar">
                  <img v-if="request.toUserAvatarUrl" :src="request.toUserAvatarUrl" :alt="request.toUserDisplayName">
                  <span v-else class="avatar-placeholder">{{ request.toUserDisplayName.charAt(0) }}</span>
                </div>
                <div class="info">
                  <div class="name">{{ request.toUserDisplayName }}</div>
                  <div class="email">{{ request.toUserEmail }}</div>
                  <div class="message">{{ request.message }}</div>
                </div>
              </div>
              <div class="request-time">{{ new Date(request.createdAt).toLocaleString() }}</div>
            </div>
            <div class="request-status">
              <span v-if="request.status === 0" class="status-pending">待处理</span>
              <span v-else-if="request.status === 1" class="status-accepted">已同意</span>
              <span v-else-if="request.status === 2" class="status-rejected">已拒绝</span>
            </div>
          </div>
        </div>
      </div>
      
      <!-- 好友列表 -->
      <div class="section">
        <h3>我的好友</h3>
        <div v-if="isLoading" class="loading">加载中...</div>
        <div v-else-if="friends.length === 0" class="empty-state">
          <p>暂无好友</p>
          <p class="hint">搜索用户并发送好友申请</p>
        </div>
        <div v-else class="friend-list">
          <div class="friend-item" v-for="friend in friends" :key="friend.id">
            <div class="friend-info">
              <div class="avatar">
                <img v-if="friend.friendAvatarUrl" :src="friend.friendAvatarUrl" :alt="friend.friendDisplayName">
                <span v-else class="avatar-placeholder">{{ (friend.remark || friend.friendDisplayName).charAt(0) }}</span>
                <span v-if="friend.friendStatus === 1" class="online-indicator"></span>
              </div>
              <div class="info">
                <div class="name">{{ friend.remark || friend.friendDisplayName }}</div>
                <div class="email">{{ friend.friendEmail }}</div>
              </div>
            </div>
            <div class="friend-actions">
              <button class="chat-btn" @click="goToChat(friend)">
                聊天
              </button>
              <button class="remark-btn" @click="openRemarkModal(friend)">
                备注
              </button>
              <button class="delete-btn" @click="removeFriendConfirm(friend.friendId)">
                删除
              </button>
            </div>
          </div>
        </div>
      </div>
    </main>
    
    <!-- 好友申请处理模态框 -->
    <div v-if="showRequestModal" class="modal-overlay" @click="showRequestModal = false">
      <div class="modal" @click.stop>
        <div class="modal-header">
          <h3>处理好友申请</h3>
        </div>
        <div class="modal-body">
          <p>来自 {{ selectedRequest?.fromUserDisplayName }} 的好友申请</p>
          <p class="message">{{ selectedRequest?.message }}</p>
        </div>
        <div class="modal-footer">
          <button class="cancel-btn" @click="showRequestModal = false">取消</button>
          <button class="reject-btn" @click="handleRequest(2)">拒绝</button>
          <button class="accept-btn" @click="handleRequest(1)">同意</button>
        </div>
      </div>
    </div>
    
    <!-- 备注编辑模态框 -->
    <div v-if="remarkModalVisible" class="modal-overlay" @click="remarkModalVisible = false">
      <div class="modal" @click.stop>
        <div class="modal-header">
          <h3>编辑备注</h3>
        </div>
        <div class="modal-body">
          <input v-model="newRemark" placeholder="输入备注..." class="input" />
        </div>
        <div class="modal-footer">
          <button class="cancel-btn" @click="remarkModalVisible = false">取消</button>
          <button class="confirm-btn" @click="updateFriendRemark">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.friend-page {
  display: flex;
  min-height: 100vh;
  background-color: var(--color-light-gray);
  font-family: var(--font-body);
}

.sidebar {
  width: 240px;
  background-color: var(--color-white);
  border-right: 1px solid rgba(0, 0, 0, 0.1);
  display: flex;
  flex-direction: column;
}

.header {
  padding: 20px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header h1 {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.logout-btn {
  background-color: transparent;
  border: none;
  color: var(--color-link-blue);
  font-size: 14px;
  cursor: pointer;
  padding: 6px 12px;
  border-radius: 8px;
  transition: background-color 0.2s ease;
}

.logout-btn:hover {
  background-color: var(--color-button-active);
}

.nav {
  padding: 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-btn {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border: none;
  border-radius: 8px;
  background-color: transparent;
  color: var(--color-text-secondary);
  font-size: 15px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  text-align: left;
}

.nav-btn:hover {
  background-color: var(--color-button-active);
  color: var(--color-text-primary);
}

.nav-btn .icon {
  font-size: 18px;
}

.content {
  flex: 1;
  padding: 32px;
  max-width: 900px;
}

.page-header {
  margin-bottom: 32px;
}

.page-header h2 {
  font-size: 28px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 20px 0;
}

.search-bar {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  flex: 1;
  max-width: 320px;
  height: 40px;
  padding: 0 14px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  font-size: 15px;
  background-color: var(--color-white);
  transition: all 0.2s ease;
}

.search-input:focus {
  outline: none;
  border-color: var(--color-apple-blue);
  box-shadow: 0 0 0 3px rgba(0, 113, 227, 0.1);
}

.search-btn {
  height: 40px;
  padding: 0 20px;
  border: none;
  border-radius: 8px;
  background-color: var(--color-apple-blue);
  color: var(--color-white);
  font-size: 15px;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.search-btn:hover:not(:disabled) {
  background-color: #0077ed;
}

.search-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.section {
  margin-bottom: 32px;
}

.section h3 {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 16px 0;
}

.badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 10px;
  background-color: #ff3b30;
  color: white;
  font-size: 12px;
  font-weight: 600;
  margin-left: 6px;
}

.tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  background-color: var(--color-light-gray);
  border-radius: 11px;
  padding: 4px;
}

.tab {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px 16px;
  border: none;
  border-radius: 7px;
  background-color: transparent;
  color: var(--color-text-secondary);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}

.tab:hover {
  color: var(--color-text-primary);
}

.tab.active {
  background-color: var(--color-white);
  color: var(--color-text-primary);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.user-list,
.request-list,
.friend-list {
  background-color: var(--color-white);
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.user-item,
.request-item,
.friend-item {
  padding: 16px 20px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: background-color 0.2s ease;
}

.user-item:hover,
.request-item:hover,
.friend-item:hover {
  background-color: rgba(0, 0, 0, 0.02);
}

.user-item:last-child,
.request-item:last-child,
.friend-item:last-child {
  border-bottom: none;
}

.user-info,
.friend-info {
  display: flex;
  align-items: center;
  gap: 14px;
  flex: 1;
  min-width: 0;
}

.avatar {
  position: relative;
  flex-shrink: 0;
}

.avatar img {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  object-fit: cover;
}

.avatar-placeholder {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: 600;
}

.online-indicator {
  position: absolute;
  bottom: 2px;
  right: 2px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #34c759;
  border: 2px solid white;
}

.info {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 15px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.email {
  font-size: 13px;
  color: var(--color-text-tertiary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.message {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-top: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.request-time {
  font-size: 12px;
  color: var(--color-text-tertiary);
  margin-left: 14px;
  white-space: nowrap;
}

.request-status {
  font-size: 14px;
  font-weight: 500;
  margin-left: 14px;
}

.status-pending {
  color: #ff9500;
}

.status-accepted {
  color: #34c759;
}

.status-rejected {
  color: #ff3b30;
}

.request-actions,
.friend-actions {
  display: flex;
  gap: 8px;
  margin-left: 14px;
}

.add-btn,
.accept-btn,
.reject-btn,
.chat-btn,
.remark-btn,
.delete-btn {
  padding: 8px 14px;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.add-btn,
.accept-btn,
.chat-btn {
  background-color: var(--color-apple-blue);
  color: white;
}

.add-btn:hover,
.accept-btn:hover,
.chat-btn:hover {
  background-color: #0077ed;
}

.reject-btn {
  background-color: #ff3b30;
  color: white;
}

.reject-btn:hover {
  background-color: #d32f2f;
}

.remark-btn {
  background-color: #ff9500;
  color: white;
}

.remark-btn:hover {
  background-color: #e68600;
}

.delete-btn {
  background-color: #ff3b30;
  color: white;
}

.delete-btn:hover {
  background-color: #d32f2f;
}

.loading,
.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: var(--color-text-tertiary);
  background-color: var(--color-white);
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.empty-state p {
  margin: 8px 0;
  font-size: 15px;
}

.empty-state .hint {
  font-size: 13px;
  color: var(--color-text-tertiary);
}

/* Modal Styles */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal {
  background: var(--color-white);
  border-radius: 12px;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.2);
  width: 90%;
  max-width: 400px;
  overflow: hidden;
}

.modal-header {
  padding: 20px 24px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
}

.modal-header h3 {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.modal-body {
  padding: 24px;
}

.modal-body p {
  margin: 0 0 8px 0;
  font-size: 15px;
  color: var(--color-text-secondary);
}

.modal-body .message {
  color: var(--color-text-tertiary);
  font-size: 14px;
}

.modal-body .input {
  width: 100%;
  height: 44px;
  padding: 0 14px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  font-size: 15px;
  outline: none;
  transition: border-color 0.2s ease;
}

.modal-body .input:focus {
  border-color: var(--color-apple-blue);
  box-shadow: 0 0 0 3px rgba(0, 113, 227, 0.1);
}

.modal-footer {
  padding: 16px 24px;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.cancel-btn,
.confirm-btn {
  padding: 10px 20px;
  border: none;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}

.cancel-btn {
  background-color: var(--color-button-active);
  color: var(--color-text-primary);
}

.cancel-btn:hover {
  background-color: #e0e0e0;
}

.confirm-btn {
  background-color: var(--color-apple-blue);
  color: white;
}

.confirm-btn:hover {
  background-color: #0077ed;
}

@media (max-width: 768px) {
  .friend-page {
    flex-direction: column;
  }
  
  .sidebar {
    width: 100%;
    border-right: none;
    border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  }
  
  .content {
    padding: 20px;
  }
  
  .search-bar {
    flex-direction: column;
    align-items: stretch;
  }
  
  .search-input {
    max-width: none;
  }
  
  .search-btn {
    width: 100%;
  }
  
  .tabs {
    flex-direction: column;
  }
  
  .user-item,
  .request-item,
  .friend-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }
  
  .request-actions,
  .friend-actions {
    align-self: flex-end;
    margin-left: 0;
    margin-top: 8px;
  }
  
  .request-time,
  .request-status {
    margin-left: 0;
    margin-top: 4px;
  }
}
</style>
