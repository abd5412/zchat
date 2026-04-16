<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import websocketService from '@/services/websocket'
import { getConversationList, createOrGetConversation, clearUnreadCount } from '@/services/conversation'
import { getMessageList, sendMessage as sendMessageApi, sendReadReceipt } from '@/services/message'
import { logoutByToken } from '@/services/auth'

const router = useRouter()
const route = useRoute()

const activeId = ref(null)
const activeType = ref(null) // 'friend' or 'group'
const draft = ref('')
const conversations = ref([])
const messages = ref({})
const messagesContainer = ref(null)
const isLoading = ref(false)
const isLoadingMessages = ref(false)
const conversationsLoaded = ref(false)
const showLogoutModal = ref(false)
const showMobileMenu = ref(false) // 移动端菜单显示状态

// 从localStorage获取用户信息
const getUserInfo = () => {
  const userStr = localStorage.getItem('user')
  return userStr ? JSON.parse(userStr) : null
}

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

// 显示退出登录提示框
function showLogoutConfirm() {
  showLogoutModal.value = true
}

// 取消退出
function cancelLogout() {
  showLogoutModal.value = false
}

// 退出登录
async function logout() {
  try {
    await logoutByToken()
  } catch (error) {
    console.warn('logout api failed', error)
  } finally {
    websocketService.disconnect()
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    showLogoutModal.value = false
    router.push('/login')
  }
}

// 初始化WebSocket连接
onMounted(() => {
  checkLoginStatus()
  
  const user = getUserInfo()
  if (user?.id) {
    // 使用实际的用户ID
    websocketService.connect(user.id)
  }
  
  // 监听聊天消息
  websocketService.on(3, async (message) => {
      const { senderId, receiverId, targetType, content, messageId } = message
      const chatTargetId = targetType === 2 ? receiverId : senderId
      const conversationType = targetType === 2 ? 2 : 1

      let conversation = conversations.value.find(item => item.targetId === chatTargetId && item.type === conversationType)

      // 会话不存在时实时补齐，避免刷新页面后才看到新消息
      if (!conversation) {
        try {
          const newConv = await createOrGetConversation({ targetId: chatTargetId, type: conversationType })
          if (newConv) {
            const exists = conversations.value.find(
              item => item.targetId === newConv.targetId && item.type === newConv.type
            )
            if (!exists) {
              conversations.value.unshift(newConv)
            }
            conversation = newConv
          }
        } catch (error) {
          console.error('收到新消息时创建会话失败:', error)
        }
      }

      const messageKey = chatTargetId
      if (!messages.value[messageKey]) {
        messages.value[messageKey] = []
      }
      const newMessage = {
        id: messageId || `m_${Date.now()}`,
        senderId,
        receiverId: chatTargetId,
        content,
        createdAt: new Date(),
        me: false,
        status: 0
      }
      messages.value[messageKey].push(newMessage)

      if (conversation) {
        conversation.lastMessage = content
        conversation.lastMessageTime = new Date().toISOString()
        conversation.unreadCount = activeId.value === chatTargetId && activeType.value === conversationType
          ? 0
          : (conversation.unreadCount || 0) + 1
      }

      if (activeId.value === chatTargetId && activeType.value === conversationType) {
      scrollMessagesToBottom()
    }
  })
  
  // 监听已读回执
  websocketService.on(7, (message) => {
    const { messageId } = message
    console.log('收到已读回执:', message)
    markMessageAsRead(messageId)
  })
  
  // 加载会话列表
  loadConversations()
  
  // 心跳检测
  const heartbeatInterval = setInterval(() => {
    websocketService.sendHeartbeat()
  }, 30000)
  
  onBeforeUnmount(() => {
    clearInterval(heartbeatInterval)
    websocketService.disconnect()
  })
})

// 监听路由参数变化
watch(() => route.query, (newQuery) => {
  if (newQuery.type && newQuery.id) {
    const type = newQuery.type === 'friend' ? 1 : 2
    const targetId = parseInt(newQuery.id)
    const name = newQuery.name
    
    // 查找或创建会话
    handleConversationFromRoute(type, targetId, name)
  }
}, { immediate: true })

watch([activeId, activeType], () => {
  scrollMessagesToBottom()
})

// 处理从路由过来的会话
async function handleConversationFromRoute(type, targetId, name) {
  // 等待会话列表加载完成
  if (!conversationsLoaded.value) {
    // 如果还没加载完成，等待一下再试
    setTimeout(() => handleConversationFromRoute(type, targetId, name), 100)
    return
  }
  
  // 先检查会话列表中是否已存在
  let conversation = conversations.value.find(
    item => item.targetId === targetId && item.type === type
  )
  
  if (!conversation) {
    // 如果不存在，创建新会话
    try {
      const newConv = await createOrGetConversation({ targetId, type })
      if (newConv) {
        // 再次检查，防止在请求过程中重复添加
        const exists = conversations.value.find(
          item => item.targetId === newConv.targetId && item.type === newConv.type
        )
        if (!exists) {
          conversations.value.unshift(newConv)
        }
        conversation = newConv
      }
    } catch (error) {
      console.error('创建会话失败:', error)
      window.$notify.error('创建会话失败')
      return
    }
  }
  
  // 选中该会话
  if (conversation) {
    selectConversation(conversation.targetId, conversation.type)
  }
}

// 加载会话列表
async function loadConversations() {
  isLoading.value = true
  try {
    const list = await getConversationList()
    // 去重：确保每个会话只出现一次
    const uniqueConversations = []
    const seen = new Set()
    for (const conv of (list || [])) {
      const key = `${conv.type}-${conv.targetId}`
      if (!seen.has(key)) {
        seen.add(key)
        uniqueConversations.push(conv)
      }
    }
    conversations.value = uniqueConversations
    conversationsLoaded.value = true
  } catch (error) {
    console.error('加载会话列表失败:', error)
    window.$notify.error('加载会话列表失败')
    conversationsLoaded.value = true
  } finally {
    isLoading.value = false
  }
}

// 切换会话
async function selectConversation(targetId, type) {
  activeId.value = targetId
  activeType.value = type
  
  // 加载历史消息
  await loadMessages(targetId, type)
  
  // 清除未读消息
  try {
    await clearUnreadCount(targetId, type)
    const conversation = conversations.value.find(
      item => item.targetId === targetId && item.type === type
    )
    if (conversation) {
      conversation.unreadCount = 0
    }
  } catch (error) {
    console.error('清除未读消息失败:', error)
  }
  
  // 发送已读回执给所有未读消息
  if (messages.value[targetId]) {
    messages.value[targetId].forEach(msg => {
      if (!msg.me && msg.status === 0) {
        sendReadReceiptToServer(msg.id, msg.senderId, getUserInfo()?.id)
      }
    })
  }

  scrollMessagesToBottom()
}

// 加载消息
async function loadMessages(targetId, type) {
  isLoadingMessages.value = true
  try {
    const msgList = await getMessageList(targetId, type, 50, 0)
    if (msgList && msgList.length > 0) {
      // 按时间正序排序
      msgList.sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt))
      messages.value[targetId] = msgList
      
      // 发送已读回执给所有未读消息
      msgList.forEach(msg => {
        if (!msg.me && msg.status === 0) {
          sendReadReceiptToServer(msg.id, msg.senderId, getUserInfo()?.id)
        }
      })
    } else {
      messages.value[targetId] = []
    }
  } catch (error) {
    console.error('加载消息失败:', error)
    messages.value[targetId] = []
  } finally {
    isLoadingMessages.value = false
    scrollMessagesToBottom()
  }
}

// 发送消息
async function sendMessage() {
  const text = draft.value.trim()
  if (!text || !activeId.value || !activeType.value) return
  
  try {
    // 发送消息到服务器
    const result = await sendMessageApi({
      receiverId: activeId.value,
      type: activeType.value,
      content: text
    })
    
    const messageId = result.messageId
    console.log('发送消息成功，messageId:', messageId)
    
    // 发送WebSocket消息
    websocketService.sendChat(activeId.value, activeType.value, text, messageId)
    
    // 添加到本地消息列表
    if (!messages.value[activeId.value]) {
      messages.value[activeId.value] = []
    }
    const newMessage = {
      id: messageId,
      senderId: getUserInfo()?.id,
      receiverId: activeId.value,
      content: text,
      createdAt: new Date(),
      me: true,
      status: 0 // 初始状态为未读
    }
    messages.value[activeId.value].push(newMessage)
    console.log('消息已添加到本地列表:', newMessage)
    
    // 更新会话预览
    const conversation = conversations.value.find(
      item => item.targetId === activeId.value && item.type === activeType.value
    )
    if (conversation) {
      conversation.lastMessage = text
      conversation.lastMessageTime = new Date().toISOString()
    }
    
    // 清空输入框
    draft.value = ''
    scrollMessagesToBottom()
  } catch (error) {
    console.error('发送消息失败:', error)
    window.$notify.error('发送消息失败')
  }
}

async function scrollMessagesToBottom() {
  await nextTick()
  const el = messagesContainer.value
  if (el) {
    el.scrollTop = el.scrollHeight
  }
}

function markMessageAsRead(messageId) {
  if (!messageId) return
  const targetId = String(messageId)
  let updated = false

  Object.values(messages.value).forEach(messageList => {
    if (!Array.isArray(messageList)) return
    messageList.forEach(msg => {
      if (String(msg.id) === targetId) {
        msg.status = 1
        updated = true
      }
    })
  })

  if (updated) {
    console.log('更新消息状态为已读:', messageId)
  } else {
    console.warn('未找到需要更新已读状态的消息:', messageId)
  }
}

// 发送已读回执到服务器
async function sendReadReceiptToServer(messageId, senderId, receiverId) {
  if (!messageId || !senderId || !receiverId) return
  
  try {
    console.log('发送已读回执:', { messageId, senderId, receiverId })
    // 只通过API发送已读回执，后端会处理WebSocket推送
    await sendReadReceipt({
      messageId,
      senderId,
      receiverId
    })
  } catch (error) {
    console.error('发送已读回执失败:', error)
  }
}

// 按Enter发送消息
function handleKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    sendMessage()
  }
}

// 跳转到好友页面
function goToFriends() {
  router.push('/friends')
}

// 切换移动端菜单
function toggleMobileMenu() {
  showMobileMenu.value = !showMobileMenu.value
}

// 关闭移动端菜单
function closeMobileMenu() {
  showMobileMenu.value = false
}

// 选择会话时关闭菜单（移动端）
function selectConversationAndClose(targetId, type) {
  selectConversation(targetId, type)
  closeMobileMenu()
}

// 格式化时间
function formatTime(timeStr) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now - date
  
  // 小于1分钟
  if (diff < 60000) {
    return '刚刚'
  }
  // 小于1小时
  if (diff < 3600000) {
    return `${Math.floor(diff / 60000)}分钟前`
  }
  // 小于24小时
  if (diff < 86400000) {
    return `${Math.floor(diff / 3600000)}小时前`
  }
  // 小于7天
  if (diff < 604800000) {
    return `${Math.floor(diff / 86400000)}天前`
  }
  // 更早
  return date.toLocaleDateString()
}
</script>

<template>
  <div class="dashboard">
    <!-- 移动端顶部导航栏 -->
    <header class="mobile-header">
      <button class="mobile-menu-btn" @click="toggleMobileMenu" aria-label="打开菜单">
        <span class="hamburger-line"></span>
        <span class="hamburger-line"></span>
        <span class="hamburger-line"></span>
      </button>
      
      <!-- 移动端用户信息显示 -->
      <div class="mobile-user-info" @click="router.push('/profile')">
        <div class="avatar">
          <img v-if="getUserInfo()?.avatarUrl" :src="getUserInfo()?.avatarUrl" :alt="getUserInfo()?.displayName">
          <span v-else class="avatar-placeholder">{{ getUserInfo()?.displayName?.charAt(0) || '?' }}</span>
          <span class="online-indicator"></span>
        </div>
        <div class="user-info">
          <div class="name">{{ getUserInfo()?.displayName || '用户' }}</div>
        </div>
      </div>
    </header>

    <!-- 侧边栏 -->
    <aside class="sidebar" :class="{ 'sidebar-open': showMobileMenu }">
      <div class="header">
        <h1>即时通讯</h1>
        <button class="logout-btn" @click="showLogoutConfirm">退出登录</button>
      </div>
      
      <div class="nav">
        <button @click="goToFriends" class="nav-btn">
          <span class="icon">👤</span>
          <span>好友</span>
        </button>
        <button @click="goToGroups" class="nav-btn">
          <span class="icon">👥</span>
          <span>群组</span>
        </button>
      </div>
      
      <div class="conversations">
        <h3>会话列表</h3>
        <div v-if="isLoading" class="loading">加载中...</div>
        <div v-else-if="conversations.length === 0" class="empty">
          <p>暂无会话</p>
          <p class="hint">添加好友或加入群组开始聊天</p>
        </div>
        <div 
          v-else 
          class="conversation" 
          v-for="conv in conversations" 
          :key="`${conv.type}-${conv.targetId}`"
          :class="{ active: activeId === conv.targetId && activeType === conv.type, pinned: conv.isPinned }"
          @click="selectConversationAndClose(conv.targetId, conv.type)"
        >
          <div class="avatar">
            <img v-if="conv.targetAvatar" :src="conv.targetAvatar" :alt="conv.targetName">
            <span v-else class="avatar-placeholder">{{ conv.targetName?.charAt(0) }}</span>
            <span v-if="conv.type === 1 && conv.targetStatus === 1" class="online-indicator"></span>
          </div>
          <div class="info">
            <div class="name-row">
              <span class="name">{{ conv.targetName }}</span>
              <span v-if="conv.type === 2" class="type-badge">群</span>
              <span class="time">{{ formatTime(conv.lastMessageTime) }}</span>
            </div>
            <div class="preview-row">
              <span class="preview">{{ conv.lastMessage || '暂无消息' }}</span>
              <span v-if="conv.unreadCount > 0" class="unread">{{ conv.unreadCount }}</span>
            </div>
          </div>
        </div>
      </div>
      
      <!-- 个人信息区域 -->
      <div class="user-profile" @click="router.push('/profile')" style="cursor: pointer;">
        <div class="avatar">
          <img v-if="getUserInfo()?.avatarUrl" :src="getUserInfo()?.avatarUrl" :alt="getUserInfo()?.displayName">
          <span v-else class="avatar-placeholder">{{ getUserInfo()?.displayName?.charAt(0) || '?' }}</span>
          <span class="online-indicator"></span>
        </div>
        <div class="user-info">
          <div class="name">{{ getUserInfo()?.displayName || '用户' }}</div>
          <div class="email">{{ getUserInfo()?.email || '' }}</div>
        </div>
      </div>
      <p style="text-align: center; font-size: 12px; color: #999; margin: 8px 0 0 0;">点击编辑资料</p>
    </aside>

    <!-- 移动端遮罩层 -->
    <div v-if="showMobileMenu" class="mobile-overlay" @click="closeMobileMenu"></div>
    
    <!-- 聊天区域 -->
    <main class="chat-area">
      <div v-if="!activeId" class="empty-state">
        <div class="empty-icon">💬</div>
        <h2>请选择一个会话</h2>
        <p>或点击左侧 👤 图标添加好友</p>
      </div>
      
      <div v-else class="chat">
        <div class="chat-header">
          <div class="conv-info">
            <div class="avatar">
              <img v-if="conversations.find(c => c.targetId === activeId && c.type === activeType)?.targetAvatar" 
                   :src="conversations.find(c => c.targetId === activeId && c.type === activeType)?.targetAvatar" 
                   :alt="conversations.find(c => c.targetId === activeId && c.type === activeType)?.targetName">
              <span v-else class="avatar-placeholder">
                {{ conversations.find(c => c.targetId === activeId && c.type === activeType)?.targetName?.charAt(0) }}
              </span>
            </div>
            <h3>{{ conversations.find(c => c.targetId === activeId && c.type === activeType)?.targetName }}</h3>
          </div>
        </div>
        
        <div ref="messagesContainer" class="messages">
          <div v-if="isLoadingMessages" class="loading-messages">加载中...</div>
          <div v-else-if="!messages[activeId] || messages[activeId].length === 0" class="empty-messages">
            <p>开始聊天吧</p>
          </div>
          <div 
            v-else 
            class="message" 
            v-for="msg in messages[activeId]" 
            :key="msg.id || `msg_${msg.createdAt}_${msg.senderId}`"
            :class="{ 'me': msg.me }"
          >
            <div class="message-content">
              <span>{{ msg.content }}</span>
            </div>
            <div class="message-meta">
              <span class="message-time">{{ formatTime(msg.createdAt) }}</span>
              <span v-if="msg.me && msg.status === 1" class="message-status">已读</span>
              <span v-if="msg.me && msg.status === 0" class="message-status pending">未读</span>
            </div>
          </div>
        </div>
        
        <div class="input-area">
          <textarea 
            v-model="draft" 
            placeholder="输入消息..." 
            @keydown="handleKeydown"
          ></textarea>
          <button @click="sendMessage" :disabled="!draft.trim() || !activeId">发送</button>
        </div>
      </div>
    </main>
    
    <!-- 退出登录确认弹窗 -->
    <div v-if="showLogoutModal" class="modal-overlay" @click="cancelLogout">
      <div class="modal" @click.stop>
        <div class="modal-header">
          <h3>确认退出</h3>
        </div>
        <div class="modal-body">
          <p>确定要退出登录吗？</p>
        </div>
        <div class="modal-footer">
          <button class="cancel-btn" @click="cancelLogout">取消</button>
          <button class="confirm-btn" @click="logout">确定</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dashboard {
  display: flex;
  height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  font-family: 'Inter', 'Noto Sans SC', 'Microsoft YaHei', sans-serif;
}

.sidebar {
  width: 300px;
  background: white;
  border-right: 1px solid #e0e0e0;
  display: flex;
  flex-direction: column;
  box-shadow: 2px 0 10px rgba(0, 0, 0, 0.05);
}

.header {
  padding: 20px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header h1 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.logout-btn {
  background: none;
  border: 1px solid #e0e0e0;
  border-radius: 6px;
  padding: 6px 12px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.logout-btn:hover {
  background: #f5f5f5;
}

.nav {
  padding: 10px;
  border-bottom: 1px solid #f0f0f0;
}

.nav-btn {
  width: 100%;
  padding: 12px 16px;
  margin-bottom: 8px;
  border: none;
  border-radius: 8px;
  background: #f8f9fa;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.2s ease;
}

.nav-btn:hover {
  background: #e9ecef;
}

.nav-btn .icon {
  font-size: 16px;
}

.conversations {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}

.conversations h3 {
  margin: 0 0 16px 0;
  font-size: 14px;
  font-weight: 600;
  color: #666;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.conversation {
  display: flex;
  align-items: center;
  padding: 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s ease;
  margin-bottom: 8px;
  background: white;
}

.conversation:hover {
  background: #f8f9fa;
}

.conversation.active {
  background: #e3f2fd;
}

.conversation.pinned {
  border-left: 3px solid #ff5722;
}

.avatar {
  position: relative;
  margin-right: 12px;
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
  background: #4caf50;
  border: 2px solid white;
}

.info {
  flex: 1;
  min-width: 0;
}

.name-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.name {
  font-weight: 500;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
  margin-right: 8px;
}

.type-badge {
  font-size: 10px;
  color: #2196f3;
  background: #e3f2fd;
  padding: 2px 6px;
  border-radius: 4px;
  margin-right: 8px;
}

.time {
  font-size: 12px;
  color: #999;
}

.preview-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.preview {
  font-size: 14px;
  color: #666;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
  margin-right: 8px;
}

.unread {
  background: #ff5722;
  color: white;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 10px;
  min-width: 20px;
  text-align: center;
}

/* 个人信息区域 */
.user-profile {
  padding: 16px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  align-items: center;
  background: #f8f9fa;
}

.user-profile .avatar {
  margin-right: 12px;
}

.user-profile .avatar img {
  width: 40px;
  height: 40px;
}

.user-profile .avatar-placeholder {
  width: 40px;
  height: 40px;
  font-size: 16px;
}

.user-profile .online-indicator {
  width: 10px;
  height: 10px;
  bottom: 0;
  right: 0;
}

.user-info {
  flex: 1;
  min-width: 0;
}

.user-info .name {
  font-weight: 600;
  color: #333;
  font-size: 14px;
  margin-bottom: 2px;
}

.user-info .email {
  font-size: 12px;
  color: #999;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #f5f5f5;
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #999;
  text-align: center;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.empty-state h2 {
  margin: 0 0 8px 0;
  font-size: 18px;
  font-weight: 500;
  color: #666;
}

.empty-state p {
  margin: 0;
  font-size: 14px;
}

.chat {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: white;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.05);
  margin: 20px;
  border-radius: 8px;
  overflow: hidden;
}

.chat-header {
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f8f9fa;
}

.conv-info {
  display: flex;
  align-items: center;
}

.conv-info .avatar img {
  width: 40px;
  height: 40px;
}

.conv-info .avatar-placeholder {
  width: 40px;
  height: 40px;
  font-size: 16px;
}

.conv-info h3 {
  margin: 0 0 0 12px;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.messages {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
  background: #fafafa;
}

.loading-messages {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #666;
  font-size: 14px;
}

.empty-messages {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 14px;
}

.message {
  margin-bottom: 16px;
  display: flex;
  flex-direction: column;
  max-width: 70%;
}

.message.me {
  align-self: flex-end;
  align-items: flex-end;
}

.message-content {
  padding: 10px 14px;
  border-radius: 18px;
  word-wrap: break-word;
  line-height: 1.4;
  display: inline-block;
  max-width: 100%;
}

.message:not(.me) .message-content {
  background: white;
  border-bottom-left-radius: 4px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
  align-self: flex-start;
}

.message.me .message-content {
  background: #e3f2fd;
  border-bottom-right-radius: 4px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
  align-self: flex-end;
}

.message-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
  padding: 0 4px;
}

.message-time {
  font-size: 12px;
  color: #999;
}

.message-status {
  font-size: 12px;
  color: #2196f3;
  font-weight: 500;
}

.message-status.pending {
  color: #999;
}

.input-area {
  padding: 16px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  gap: 12px;
  background: #f8f9fa;
}

.input-area textarea {
  flex: 1;
  padding: 12px;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  resize: none;
  min-height: 40px;
  max-height: 120px;
  font-size: 14px;
  font-family: inherit;
  outline: none;
  transition: border-color 0.2s ease;
}

.input-area textarea:focus {
  border-color: #2196f3;
  box-shadow: 0 0 0 2px rgba(33, 150, 243, 0.1);
}

.input-area button {
  padding: 0 20px;
  border: none;
  border-radius: 8px;
  background: #2196f3;
  color: white;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  align-self: flex-end;
  white-space: nowrap;
}

.input-area button:hover:not(:disabled) {
  background: #1976d2;
}

.input-area button:disabled {
  background: #e0e0e0;
  cursor: not-allowed;
}

.loading {
  text-align: center;
  padding: 20px;
  color: #666;
  font-size: 14px;
}

.empty {
  text-align: center;
  padding: 40px 20px;
  color: #999;
}

.empty p {
  margin: 8px 0;
  font-size: 14px;
}

.empty .hint {
  font-size: 12px;
  color: #ccc;
}

/* 弹窗样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal {
  background: white;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  width: 90%;
  max-width: 360px;
  overflow: hidden;
}

.modal-header {
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  background: #f8f9fa;
}

.modal-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.modal-body {
  padding: 20px;
  text-align: center;
}

.modal-body p {
  margin: 0;
  font-size: 14px;
  color: #666;
}

.modal-footer {
  padding: 16px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  background: #f8f9fa;
}

.cancel-btn,
.confirm-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}

.cancel-btn {
  background: #e0e0e0;
  color: #333;
}

.cancel-btn:hover {
  background: #bdbdbd;
}

.confirm-btn {
  background: #f44336;
  color: white;
}

.confirm-btn:hover {
  background: #d32f2f;
}

@media (max-width: 768px) {
  .sidebar {
    width: 240px;
  }

  .chat {
    margin: 10px;
  }

  .message {
    max-width: 80%;
  }

  .user-profile {
    padding: 12px;
  }
}

/* ========================================
   MOBILE RESPONSIVE DESIGN
   ======================================== */

/* 移动端顶部导航栏 */
.mobile-header {
  display: none;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 60px;
  background: white;
  border-bottom: 1px solid #e0e0e0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  z-index: 999;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.mobile-user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 8px;
  border-radius: 8px;
  transition: background-color 0.2s ease;
}

.mobile-user-info:hover {
  background-color: #f8f9fa;
}

.mobile-user-info .avatar {
  margin-right: 8px;
}

.mobile-user-info .avatar img,
.mobile-user-info .avatar-placeholder {
  width: 32px;
  height: 32px;
  font-size: 14px;
}

.mobile-user-info .online-indicator {
  width: 8px;
  height: 8px;
  bottom: -2px;
  right: -2px;
}

.mobile-user-info .user-info {
  flex: 1;
}

.mobile-user-info .name {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 120px;
}

/* 移动端菜单按钮 */
.mobile-menu-btn {
  display: none;
  background: none;
  border: none;
  border-radius: 8px;
  width: 44px;
  height: 44px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  transition: all 0.2s ease;
}

.mobile-menu-btn:hover {
  background: #f8f9fa;
}

.hamburger-line {
  display: block;
  width: 20px;
  height: 2px;
  background: #333;
  margin: 3px 0;
  transition: all 0.3s ease;
  border-radius: 1px;
}

/* 移动端遮罩层 */
.mobile-overlay {
  display: none;
}

/* 平板样式 */
@media (max-width: 1024px) {
  .sidebar {
    width: 280px;
  }

  .conversations {
    padding: 12px;
  }

  .conversation {
    padding: 10px;
  }

  .avatar img,
  .avatar-placeholder {
    width: 44px;
    height: 44px;
  }

  .name {
    font-size: 14px;
  }

  .preview {
    font-size: 13px;
  }
}

/* 移动端样式 */
@media (max-width: 768px) {
  .dashboard {
    padding-top: 60px; /* 为顶部导航栏留出空间 */
  }

  /* 显示移动端顶部导航栏 */
  .mobile-header {
    display: flex;
  }

  /* 隐藏原来的用户信息区域，因为现在在顶部导航栏中显示 */
  .sidebar .user-profile {
    display: none;
  }

  /* 侧边栏改为抽屉式 */
  .sidebar {
    position: fixed;
    top: 60px; /* 在顶部导航栏下方 */
    left: 0;
    height: calc(100vh - 60px); /* 减去顶部导航栏高度 */
    width: 280px;
    z-index: 1000;
    transform: translateX(-100%);
    transition: transform 0.3s ease;
    border-radius: 0 12px 12px 0;
    box-shadow: 2px 0 20px rgba(0, 0, 0, 0.15);
  }

  .sidebar-open {
    transform: translateX(0);
  }

  /* 显示移动端遮罩层 */
  .mobile-overlay {
    display: block;
    position: fixed;
    top: 60px; /* 在顶部导航栏下方 */
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0, 0, 0, 0.5);
    z-index: 999;
    backdrop-filter: blur(2px);
  }

  /* 聊天区域在移动端全宽 */
  .chat-area {
    margin-left: 0;
    width: 100%;
  }

  .chat {
    margin: 8px;
    border-radius: 12px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  }

  /* 消息样式优化 */
  .message {
    max-width: 85%;
    margin: 8px;
  }

  .message.me {
    margin-left: auto;
    margin-right: 8px;
  }

  /* 输入区域优化 */
  .input-area {
    padding: 12px;
    gap: 8px;
  }

  .input-area textarea {
    min-height: 44px;
    font-size: 16px; /* 防止iOS缩放 */
  }

  .input-area button {
    padding: 0 16px;
    min-width: 60px;
    font-size: 16px;
  }

  /* 会话列表优化 */
  .conversations {
    padding: 8px;
  }

  .conversation {
    padding: 12px;
    margin-bottom: 4px;
  }

  .avatar img,
  .avatar-placeholder {
    width: 48px;
    height: 48px;
  }

  .name {
    font-size: 15px;
  }

  .preview {
    font-size: 14px;
  }

  /* 弹窗优化 */
  .modal {
    width: 95%;
    max-width: none;
    margin: 20px;
  }

  .modal-header {
    padding: 20px;
  }

  .modal-body {
    padding: 24px 20px;
  }

  .modal-footer {
    padding: 20px;
  }
}

/* 小屏移动设备 */
@media (max-width: 480px) {
  .dashboard {
    padding-top: 56px; /* 小屏幕上稍微减少高度 */
  }

  .mobile-header {
    height: 56px;
    padding: 0 12px;
  }

  .mobile-menu-btn {
    width: 40px;
    height: 40px;
  }

  .hamburger-line {
    width: 18px;
    margin: 2px 0;
  }

  .mobile-user-info {
    padding: 6px;
  }

  .mobile-user-info .avatar img,
  .mobile-user-info .avatar-placeholder {
    width: 28px;
    height: 28px;
    font-size: 12px;
  }

  .mobile-user-info .name {
    font-size: 13px;
    max-width: 100px;
  }

  .sidebar {
    top: 56px;
    height: calc(100vh - 56px);
    width: 260px;
  }

  .mobile-overlay {
    top: 56px;
  }

  .header h1 {
    font-size: 16px;
  }

  .chat {
    margin: 4px;
  }

  .message {
    max-width: 90%;
  }

  .input-area {
    padding: 8px;
  }

  .input-area textarea {
    min-height: 40px;
  }
}

/* 触摸设备优化 */
@media (hover: none) and (pointer: coarse) {
  .conversation,
  .nav-btn,
  .logout-btn,
  .mobile-menu-btn {
    min-height: 44px; /* iOS推荐的最小触摸目标 */
  }

  .conversation:active,
  .nav-btn:active,
  .logout-btn:active,
  .mobile-menu-btn:active {
    transform: scale(0.98);
    transition: transform 0.1s ease;
  }
}

/* 安全区域适配 (刘海屏等) */
@supports (padding: max(0px)) {
  .dashboard {
    padding-top: max(60px, env(safe-area-inset-top) + 60px);
    padding-bottom: max(0px, env(safe-area-inset-bottom));
    padding-left: max(0px, env(safe-area-inset-left));
    padding-right: max(0px, env(safe-area-inset-right));
  }

  .mobile-header {
    padding-top: max(0px, env(safe-area-inset-top));
    height: calc(60px + env(safe-area-inset-top));
  }

  .sidebar {
    top: calc(60px + env(safe-area-inset-top));
    height: calc(100vh - 60px - env(safe-area-inset-top));
  }

  .mobile-overlay {
    top: calc(60px + env(safe-area-inset-top));
  }

  @media (max-width: 480px) {
    .dashboard {
      padding-top: max(56px, env(safe-area-inset-top) + 56px);
    }

    .mobile-header {
      height: calc(56px + env(safe-area-inset-top));
    }

    .sidebar {
      top: calc(56px + env(safe-area-inset-top));
      height: calc(100vh - 56px - env(safe-area-inset-top));
    }

    .mobile-overlay {
      top: calc(56px + env(safe-area-inset-top));
    }
  }
}
</style>
