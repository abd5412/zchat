<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/useUserStore'

const router = useRouter()
const userStore = useUserStore()

const form = ref({
  displayName: '',
  phone: '',
  avatarUrl: ''
})

const errors = ref({})
const loading = ref(false)
const success = ref(false)
const fileInput = ref(null)

onMounted(async () => {
  if (userStore.user) {
    form.value = {
      displayName: userStore.user.displayName || '',
      phone: userStore.user.phone || '',
      avatarUrl: userStore.user.avatarUrl || ''
    }
  }
})

function validateForm() {
  errors.value = {}
  
  if (!form.value.displayName || !form.value.displayName.trim()) {
    errors.value.displayName = '昵称不能为空'
  } else if (form.value.displayName.trim().length > 60) {
    errors.value.displayName = '昵称不能超过 60 个字符'
  }
  
  const phoneRegex = /^$|^[0-9+\-\s()]{7,20}$/
  if (form.value.phone && !phoneRegex.test(form.value.phone)) {
    errors.value.phone = '手机号格式不正确'
  }
  
  return Object.keys(errors.value).length === 0
}

async function handleSubmit() {
  if (!validateForm()) return
  
  loading.value = true
  try {
    const updateData = {
      displayName: form.value.displayName.trim(),
      phone: form.value.phone.trim(),
      avatarUrl: form.value.avatarUrl
    }
    
    await userStore.updateUserProfile(updateData)
    success.value = true
    
    setTimeout(() => {
      success.value = false
    }, 3000)
  } catch (error) {
    console.error('Failed to update profile:', error)
    errors.value.general = error.message || '更新失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

function triggerFileInput() {
  fileInput.value?.click()
}

function handleFileChange(event) {
  const file = event.target.files?.[0]
  if (!file) return
  
  const reader = new FileReader()
  reader.onload = (e) => {
    form.value.avatarUrl = e.target?.result || ''
  }
  reader.readAsDataURL(file)
}

function goBack() {
  router.push('/dashboard')
}
</script>

<template>
  <div class="profile-page">
    <div class="profile-container">
      <div class="profile-header">
        <button class="back-btn" @click="goBack">← 返回</button>
        <h1>个人资料</h1>
        <div></div>
      </div>

      <div class="profile-form">
        <div class="form-section">
          <h2>基本信息</h2>

          <div class="form-group">
            <label for="email" class="form-label">邮箱</label>
            <input
              id="email"
              :value="userStore.user?.email"
              type="email"
              class="form-input"
              disabled
              readonly
            />
            <span class="form-hint">邮箱不可修改，如需修改请联系管理员</span>
          </div>

          <div class="form-group">
            <label for="displayName" class="form-label">昵称</label>
            <input
              id="displayName"
              v-model="form.displayName"
              type="text"
              class="form-input"
              placeholder="输入昵称"
              @blur="validateForm"
            />
            <span v-if="errors.displayName" class="error-text">{{ errors.displayName }}</span>
          </div>

          <div class="form-group">
            <label for="phone" class="form-label">手机号</label>
            <input
              id="phone"
              v-model="form.phone"
              type="text"
              class="form-input"
              placeholder="输入手机号（可选）"
              @blur="validateForm"
            />
            <span v-if="errors.phone" class="error-text">{{ errors.phone }}</span>
          </div>
        </div>

        <div class="form-section">
          <h2>头像</h2>

          <div class="avatar-section">
            <div class="avatar-preview">
              <img
                v-if="form.avatarUrl"
                :src="form.avatarUrl"
                :alt="form.displayName"
                class="avatar-image"
              />
              <span v-else class="avatar-placeholder">
                {{ form.displayName?.charAt(0)?.toUpperCase() || '?' }}
              </span>
            </div>

            <div class="avatar-actions">
              <button type="button" class="btn btn-secondary" @click="triggerFileInput">
                选择图片
              </button>
              <input
                ref="fileInput"
                type="file"
                accept="image/*"
                style="display: none"
                @change="handleFileChange"
              />
              <button
                v-if="form.avatarUrl"
                type="button"
                class="btn btn-danger"
                @click="form.avatarUrl = ''"
              >
                移除图片
              </button>
            </div>
          </div>
        </div>

        <div class="form-section">
          <p v-if="errors.general" class="error-text large">{{ errors.general }}</p>
          <p v-if="success" class="success-text">更新成功！</p>

          <button
            type="button"
            class="btn btn-primary"
            :disabled="loading"
            @click="handleSubmit"
          >
            {{ loading ? '保存中...' : '保存更改' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.profile-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  padding: 20px;
  display: flex;
  align-items: flex-start;
  justify-content: center;
}

.profile-container {
  background: white;
  border-radius: 10px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
  width: 100%;
  max-width: 500px;
  padding: 30px;
}

.profile-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
}

.back-btn {
  background: none;
  border: none;
  font-size: 16px;
  cursor: pointer;
  color: #666;
  transition: color 0.2s;
}

.back-btn:hover {
  color: #000;
}

.profile-header h1 {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  text-align: center;
  flex: 1;
}

.profile-form {
  display: flex;
  flex-direction: column;
  gap: 30px;
}

.form-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-section h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  border-bottom: 1px solid #f0f0f0;
  padding-bottom: 12px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-label {
  font-weight: 500;
  color: #333;
  font-size: 14px;
}

.form-input {
  padding: 10px 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 14px;
  transition: all 0.2s;
}

.form-input:focus {
  outline: none;
  border-color: #1890ff;
  box-shadow: 0 0 0 3px rgba(24, 144, 255, 0.1);
}

.form-input:disabled {
  background: #f5f5f5;
  cursor: not-allowed;
}

.form-hint {
  font-size: 12px;
  color: #999;
}

.error-text {
  font-size: 12px;
  color: #ff4d4f;
}

.error-text.large {
  font-size: 14px;
}

.success-text {
  font-size: 14px;
  color: #52c41a;
  margin: 0;
}

.avatar-section {
  display: flex;
  align-items: flex-end;
  gap: 20px;
}

.avatar-preview {
  position: relative;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  overflow: hidden;
  background: #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.avatar-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-placeholder {
  font-size: 36px;
  font-weight: 600;
  color: #999;
}

.avatar-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.btn {
  padding: 10px 16px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-primary {
  background: #1890ff;
  color: white;
  width: 100%;
}

.btn-primary:hover:not(:disabled) {
  background: #0050b3;
}

.btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-secondary {
  background: #f0f0f0;
  color: #333;
  flex: 1;
}

.btn-secondary:hover {
  background: #e0e0e0;
}

.btn-danger {
  background: #ff4d4f;
  color: white;
  flex: 1;
}

.btn-danger:hover {
  background: #d9363e;
}

/* ========================================
   MOBILE RESPONSIVE DESIGN
   ======================================== */

/* 平板样式 */
@media (max-width: 1024px) {
  .profile-container {
    max-width: 600px;
    margin: 20px auto;
    padding: 20px;
  }

  .profile-header {
    margin-bottom: 24px;
  }

  .avatar-section {
    gap: 16px;
  }

  .avatar-preview {
    width: 80px;
    height: 80px;
  }

  .avatar-placeholder {
    font-size: 28px;
  }
}

/* 移动端样式 */
@media (max-width: 768px) {
  .profile-page {
    padding: 0;
    background: #f5f5f7;
    min-height: 100vh;
  }

  .profile-container {
    max-width: none;
    margin: 0;
    padding: 16px;
    border-radius: 0;
    box-shadow: none;
    background: white;
    min-height: 100vh;
  }

  .profile-header {
    margin-bottom: 20px;
    padding: 16px 0;
    border-bottom: 1px solid #f0f0f0;
  }

  .profile-header h1 {
    font-size: 20px;
    margin: 0;
  }

  .back-btn {
    padding: 8px 12px;
    font-size: 16px;
    border-radius: 8px;
    background: #f8f9fa;
    border: 1px solid #e0e0e0;
    min-width: 60px;
    min-height: 44px; /* iOS触摸目标 */
  }

  .form-section {
    margin-bottom: 24px;
  }

  .form-group {
    margin-bottom: 20px;
  }

  .form-label {
    font-size: 15px;
    margin-bottom: 8px;
  }

  .form-input {
    font-size: 16px; /* 防止iOS缩放 */
    padding: 14px 16px;
    min-height: 48px; /* 触摸友好 */
  }

  .avatar-section {
    flex-direction: column;
    align-items: center;
    gap: 16px;
    text-align: center;
  }

  .avatar-preview {
    width: 100px;
    height: 100px;
  }

  .avatar-placeholder {
    font-size: 36px;
  }

  .avatar-actions {
    width: 100%;
    max-width: 280px;
  }

  .btn {
    font-size: 16px; /* 防止iOS缩放 */
    padding: 14px 20px;
    min-height: 48px; /* 触摸友好 */
    width: 100%;
    margin-bottom: 8px;
  }

  .btn-primary {
    margin-top: 8px;
  }

  .form-hint,
  .error-text {
    font-size: 14px;
  }

  .success-text {
    font-size: 16px;
  }
}

/* 小屏移动设备 */
@media (max-width: 480px) {
  .profile-container {
    padding: 12px;
  }

  .profile-header {
    padding: 12px 0;
  }

  .profile-header h1 {
    font-size: 18px;
  }

  .back-btn {
    padding: 6px 10px;
    font-size: 15px;
    min-width: 56px;
    min-height: 40px;
  }

  .form-section {
    margin-bottom: 20px;
  }

  .form-group {
    margin-bottom: 16px;
  }

  .avatar-preview {
    width: 90px;
    height: 90px;
  }

  .avatar-placeholder {
    font-size: 32px;
  }

  .avatar-actions {
    max-width: 240px;
  }

  .btn {
    padding: 12px 16px;
    min-height: 44px;
    font-size: 15px;
  }
}

/* 触摸设备优化 */
@media (hover: none) and (pointer: coarse) {
  .back-btn,
  .btn {
    min-height: 44px; /* iOS推荐的最小触摸目标 */
  }

  .back-btn:active,
  .btn:active {
    transform: scale(0.98);
    transition: transform 0.1s ease;
  }
}

/* 安全区域适配 */
@supports (padding: max(0px)) {
  .profile-page {
    padding-top: max(0px, env(safe-area-inset-top));
    padding-bottom: max(0px, env(safe-area-inset-bottom));
    padding-left: max(0px, env(safe-area-inset-left));
    padding-right: max(0px, env(safe-area-inset-right));
  }
}
</style>
