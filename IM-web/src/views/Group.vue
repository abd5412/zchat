<script setup>
import { ref, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { getGroupList, createGroup, getGroupDetail, inviteMember, removeMember, quitGroup, dissolveGroup, updateGroup } from '@/services/group'
import { logoutByToken } from '@/services/auth'

const router = useRouter()

const groups = ref([])
const isLoading = ref(false)
const showCreateModal = ref(false)
const showDetailModal = ref(false)
const selectedGroup = ref(null)
const groupMembers = ref([])

const createForm = ref({
  name: '',
  description: '',
  avatarUrl: ''
})

const updateForm = ref({
  name: '',
  description: '',
  avatarUrl: ''
})

const inviteForm = ref({
  userId: '',
  groupNickname: ''
})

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

// 跳转到好友页面
function goToFriends() {
  router.push('/friends')
}

// 跳转到与群组的聊天页面
function goToGroupChat(group) {
  router.push({ 
    path: '/dashboard',
    query: { 
      type: 'group',
      id: group.id,
      name: group.name
    }
  })
}

// 加载群组列表
async function loadGroups() {
  isLoading.value = true
  try {
    groups.value = await getGroupList()
  } catch (error) {
    console.error('加载群组列表失败:', error)
    window.$notify.error('加载群组列表失败')
  } finally {
    isLoading.value = false
  }
}

// 打开创建群组模态框
function openCreateModal() {
  createForm.value = {
    name: '',
    description: '',
    avatarUrl: ''
  }
  showCreateModal.value = true
}

// 创建群组
async function handleCreateGroup() {
  if (!createForm.value.name.trim()) {
    window.$notify.warning('请输入群组名称')
    return
  }
  
  try {
    const result = await createGroup(createForm.value)
    // 刷新群组列表
    await loadGroups()
    showCreateModal.value = false
    window.$notify.success('群组创建成功')
  } catch (error) {
    console.error('创建群组失败:', error)
    window.$notify.error('创建群组失败: ' + error.message)
  }
}

// 打开群组详情模态框
async function openDetailModal(group) {
  selectedGroup.value = group
  updateForm.value = {
    name: group.name,
    description: group.description || '',
    avatarUrl: group.avatarUrl || ''
  }
  
  try {
    const detail = await getGroupDetail(group.id)
    groupMembers.value = detail.members || []
  } catch (error) {
    console.error('获取群组详情失败:', error)
    window.$notify.error('获取群组详情失败')
  }
  
  showDetailModal.value = true
}

// 更新群组信息
async function handleUpdateGroup() {
  if (!updateForm.value.name.trim()) {
    window.$notify.warning('请输入群组名称')
    return
  }
  
  if (!selectedGroup.value) return
  
  try {
    await updateGroup(selectedGroup.value.id, updateForm.value)
    // 刷新群组列表
    await loadGroups()
    // 刷新群组详情
    await openDetailModal(selectedGroup.value)
    window.$notify.success('群组信息已更新')
  } catch (error) {
    console.error('更新群组失败:', error)
    window.$notify.error('更新群组失败: ' + error.message)
  }
}

// 邀请成员
async function handleInviteMember() {
  if (!inviteForm.value.userId) {
    window.$notify.warning('请输入用户ID')
    return
  }
  
  if (!selectedGroup.value) return
  
  try {
    await inviteMember(selectedGroup.value.id, {
      userId: inviteForm.value.userId,
      groupNickname: inviteForm.value.groupNickname
    })
    // 刷新群组详情
    await openDetailModal(selectedGroup.value)
    inviteForm.value = {
      userId: '',
      groupNickname: ''
    }
    window.$notify.success('成员邀请成功')
  } catch (error) {
    console.error('邀请成员失败:', error)
    window.$notify.error('邀请成员失败: ' + error.message)
  }
}

// 移除成员
async function handleRemoveMember(memberId) {
  if (!selectedGroup.value) return

  try {
    await ElMessageBox.confirm('确定要移除这个成员吗？', '移除成员', {
      confirmButtonText: '移除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await removeMember(selectedGroup.value.id, memberId)
    // 刷新群组详情
    await openDetailModal(selectedGroup.value)
    window.$notify.success('成员已移除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      return
    }
    console.error('移除成员失败:', error)
    window.$notify.error('移除成员失败: ' + error.message)
  }
}

// 退出群组
async function handleQuitGroup() {
  if (!selectedGroup.value) return

  try {
    await ElMessageBox.confirm('确定要退出这个群组吗？', '退出群组', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await quitGroup(selectedGroup.value.id)
    // 刷新群组列表
    await loadGroups()
    showDetailModal.value = false
    selectedGroup.value = null
    window.$notify.success('已退出群组')
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      return
    }
    console.error('退出群组失败:', error)
    window.$notify.error('退出群组失败: ' + error.message)
  }
}

// 解散群组
async function handleDissolveGroup() {
  if (!selectedGroup.value) return

  try {
    await ElMessageBox.confirm('确定要解散这个群组吗？', '解散群组', {
      confirmButtonText: '解散',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await dissolveGroup(selectedGroup.value.id)
    // 刷新群组列表
    await loadGroups()
    showDetailModal.value = false
    selectedGroup.value = null
    window.$notify.success('群组已解散')
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      return
    }
    console.error('解散群组失败:', error)
    window.$notify.error('解散群组失败: ' + error.message)
  }
}

onMounted(() => {
  checkLoginStatus()
  loadGroups()
})
</script>

<template>
  <div class="group-page">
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
        <button @click="goToFriends" class="nav-btn">
          <span class="icon">👤</span>
          <span>好友</span>
        </button>
      </div>
    </aside>
    
    <!-- 主内容 -->
    <main class="content">
      <div class="header">
        <h2>群组管理</h2>
        <button class="create-btn" @click="openCreateModal">
          创建群组
        </button>
      </div>
      
      <!-- 群组列表 -->
      <div class="group-list-section">
        <h3>我的群组</h3>
        <div v-if="isLoading" class="loading">加载中...</div>
        <div v-else-if="groups.length === 0" class="empty">
          <p>暂无群组</p>
          <p class="hint">点击上方按钮创建群组</p>
        </div>
        <div v-else class="group-list">
          <div class="group-item" v-for="group in groups" :key="group.id">
            <div class="group-info">
              <div class="avatar">
                <img v-if="group.avatarUrl" :src="group.avatarUrl" :alt="group.name">
                <span v-else class="avatar-placeholder">{{ group.name.charAt(0) }}</span>
              </div>
              <div class="info">
                <div class="name">{{ group.name }}</div>
                <div class="member-count">{{ group.memberCount }}人</div>
              </div>
            </div>
            <div class="group-actions">
              <button class="chat-btn" @click="goToGroupChat(group)">
                聊天
              </button>
              <button class="detail-btn" @click="openDetailModal(group)">
                详情
              </button>
            </div>
          </div>
        </div>
      </div>
    </main>
    
    <!-- 创建群组模态框 -->
    <div v-if="showCreateModal" class="modal-overlay" @click="showCreateModal = false">
      <div class="modal" @click.stop>
        <div class="modal-header">
          <h3>创建群组</h3>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label>群组名称</label>
            <input v-model="createForm.name" placeholder="输入群组名称..." />
          </div>
          <div class="form-group">
            <label>群组描述</label>
            <textarea v-model="createForm.description" placeholder="输入群组描述..."></textarea>
          </div>
          <div class="form-group">
            <label>群组头像</label>
            <input v-model="createForm.avatarUrl" placeholder="输入头像URL..." />
          </div>
        </div>
        <div class="modal-footer">
          <button class="cancel-btn" @click="showCreateModal = false">取消</button>
          <button class="confirm-btn" @click="handleCreateGroup">创建</button>
        </div>
      </div>
    </div>
    
    <!-- 群组详情模态框 -->
    <div v-if="showDetailModal" class="modal-overlay" @click="showDetailModal = false">
      <div class="modal modal-large" @click.stop>
        <div class="modal-header">
          <h3>{{ selectedGroup?.name }}</h3>
        </div>
        <div class="modal-body">
          <!-- 群组信息 -->
          <div class="section">
            <h4>群组信息</h4>
            <div class="form-group">
              <label>群组名称</label>
              <input v-model="updateForm.name" placeholder="输入群组名称..." />
            </div>
            <div class="form-group">
              <label>群组描述</label>
              <textarea v-model="updateForm.description" placeholder="输入群组描述..."></textarea>
            </div>
            <div class="form-group">
              <label>群组头像</label>
              <input v-model="updateForm.avatarUrl" placeholder="输入头像URL..." />
            </div>
            <button class="update-btn" @click="handleUpdateGroup">更新信息</button>
          </div>
          
          <!-- 群成员 -->
          <div class="section">
            <h4>群成员 ({{ groupMembers.length }})</h4>
            <div v-if="groupMembers.length === 0" class="empty-members">
              <p>暂无成员</p>
            </div>
            <div v-else class="member-list">
              <div class="member-item" v-for="member in groupMembers" :key="member.userId">
                <div class="member-info">
                  <div class="avatar">
                    <img v-if="member.avatarUrl" :src="member.avatarUrl" :alt="member.displayName">
                    <span v-else class="avatar-placeholder">{{ member.displayName.charAt(0) }}</span>
                  </div>
                  <div class="info">
                    <div class="name">{{ member.displayName }}</div>
                    <div class="role">{{ member.role === 1 ? '群主' : member.role === 2 ? '管理员' : '成员' }}</div>
                  </div>
                </div>
                <button v-if="member.role !== 1" class="remove-btn" @click="handleRemoveMember(member.userId)">
                  移除
                </button>
              </div>
            </div>
          </div>
          
          <!-- 邀请成员 -->
          <div class="section">
            <h4>邀请成员</h4>
            <div class="invite-form">
              <input v-model="inviteForm.userId" placeholder="输入用户ID..." />
              <input v-model="inviteForm.groupNickname" placeholder="群昵称（可选）..." />
              <button class="invite-btn" @click="handleInviteMember">邀请</button>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button class="quit-btn" @click="handleQuitGroup">退出群组</button>
          <button class="dissolve-btn" @click="handleDissolveGroup">解散群组</button>
          <button class="cancel-btn" @click="showDetailModal = false">关闭</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.group-page {
  display: flex;
  height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  font-family: 'Inter', 'Noto Sans SC', 'Microsoft YaHei', sans-serif;
}

.sidebar {
  width: 200px;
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

.content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
}

.content .header {
  border-bottom: none;
  margin-bottom: 20px;
  flex-direction: column;
  align-items: flex-start;
  gap: 12px;
}

.content .header h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  color: #333;
}

.create-btn {
  padding: 10px 16px;
  border: none;
  border-radius: 8px;
  background: #4caf50;
  color: white;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  align-self: flex-start;
}

.create-btn:hover {
  background: #388e3c;
}

.group-list-section {
  margin-bottom: 30px;
}

.group-list-section h3 {
  margin: 0 0 16px 0;
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.group-list {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.group-item {
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: background-color 0.2s ease;
}

.group-item:hover {
  background: #f8f9fa;
}

.group-item:last-child {
  border-bottom: none;
}

.group-info {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
}

.avatar {
  position: relative;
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

.info {
  flex: 1;
  min-width: 0;
}

.name {
  font-weight: 500;
  color: #333;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.member-count {
  font-size: 14px;
  color: #666;
}

.chat-btn,
.detail-btn {
  padding: 6px 12px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.chat-btn {
  background: #2196f3;
  color: white;
  margin-right: 8px;
}

.chat-btn:hover {
  background: #1976d2;
}

.detail-btn {
  background: #ff9800;
  color: white;
}

.detail-btn:hover {
  background: #f57c00;
}

.loading {
  text-align: center;
  padding: 40px;
  color: #666;
  font-size: 14px;
}

.empty {
  text-align: center;
  padding: 40px;
  color: #999;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.empty p {
  margin: 8px 0;
  font-size: 14px;
}

.empty .hint {
  font-size: 12px;
  color: #ccc;
}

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
  max-width: 500px;
  overflow: hidden;
}

.modal-large {
  max-width: 600px;
  max-height: 80vh;
  overflow-y: auto;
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
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.form-group input,
.form-group textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #e0e0e0;
  border-radius: 6px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s ease;
}

.form-group input:focus,
.form-group textarea:focus {
  border-color: #2196f3;
  box-shadow: 0 0 0 2px rgba(33, 150, 243, 0.1);
}

.form-group textarea {
  resize: vertical;
  min-height: 80px;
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
.confirm-btn,
.update-btn,
.invite-btn,
.quit-btn,
.dissolve-btn {
  padding: 6px 12px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.cancel-btn {
  background: #e0e0e0;
  color: #333;
}

.cancel-btn:hover {
  background: #bdbdbd;
}

.confirm-btn,
.update-btn {
  background: #4caf50;
  color: white;
}

.confirm-btn:hover,
.update-btn:hover {
  background: #388e3c;
}

.invite-btn {
  background: #2196f3;
  color: white;
  padding: 10px 16px;
}

.invite-btn:hover {
  background: #1976d2;
}

.quit-btn {
  background: #ff9800;
  color: white;
}

.quit-btn:hover {
  background: #f57c00;
}

.dissolve-btn {
  background: #f44336;
  color: white;
  margin-right: 8px;
}

.dissolve-btn:hover {
  background: #d32f2f;
}

.section {
  margin-bottom: 24px;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.section:last-child {
  border-bottom: none;
  margin-bottom: 0;
  padding-bottom: 0;
}

.section h4 {
  margin: 0 0 16px 0;
  font-size: 14px;
  font-weight: 600;
  color: #333;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.invite-form {
  display: flex;
  gap: 8px;
  align-items: flex-end;
}

.invite-form input {
  flex: 1;
  padding: 10px 12px;
  border: 1px solid #e0e0e0;
  border-radius: 6px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s ease;
}

.invite-form input:focus {
  border-color: #2196f3;
  box-shadow: 0 0 0 2px rgba(33, 150, 243, 0.1);
}

.empty-members {
  text-align: center;
  padding: 20px;
  color: #999;
  font-size: 14px;
}

.member-list {
  max-height: 200px;
  overflow-y: auto;
}

.member-item {
  padding: 12px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: background-color 0.2s ease;
}

.member-item:hover {
  background: #f8f9fa;
}

.member-item:last-child {
  border-bottom: none;
}

.member-info {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
}

.member-info .avatar img {
  width: 36px;
  height: 36px;
}

.member-info .avatar-placeholder {
  width: 36px;
  height: 36px;
  font-size: 14px;
}

.role {
  font-size: 12px;
  color: #666;
}

.remove-btn {
  padding: 4px 8px;
  border: none;
  border-radius: 4px;
  background: #f44336;
  color: white;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.remove-btn:hover {
  background: #d32f2f;
}

@media (max-width: 768px) {
  .sidebar {
    width: 180px;
  }
  
  .content {
    padding: 10px;
  }
  
  .group-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }
  
  .group-actions {
    align-self: flex-end;
  }
  
  .invite-form {
    flex-direction: column;
    align-items: stretch;
  }
  
  .modal-large {
    width: 95%;
    max-height: 90vh;
  }
  
  .group-actions {
    flex-wrap: wrap;
  }
  
  .chat-btn,
  .detail-btn {
    margin-right: 4px;
    margin-bottom: 4px;
  }
}
</style>
