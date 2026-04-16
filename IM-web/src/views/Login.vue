<script setup>
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { forgotPassword, loginByEmail, registerByEmail, sendAuthCode } from '@/services/auth'

const router = useRouter()

const activeTab = ref('login')
const loading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')
const showPassword = ref(false)
const showConfirmPassword = ref(false)

const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const phoneRegex = /^$|^[0-9+\-\s]{6,20}$/
const codeRegex = /^\d{6}$/

const loginForm = reactive({
  email: '',
  password: '',
  code: '',
})

const registerForm = reactive({
  email: '',
  displayName: '',
  phone: '',
  password: '',
  confirmPassword: '',
  code: '',
})

const forgotForm = reactive({
  email: '',
  code: '',
  password: '',
  confirmPassword: ''
})

const formErrors = reactive({
  login: { email: '', password: '', code: '' },
  register: { email: '', displayName: '', phone: '', password: '', confirmPassword: '', code: '' },
  forgot: { email: '', code: '', password: '', confirmPassword: '' },
})

const codeState = reactive({
  login: { countdown: 0, sending: false, timer: null, lastClickAt: 0 },
  register: { countdown: 0, sending: false, timer: null, lastClickAt: 0 },
  forgot: { countdown: 0, sending: false, timer: null, lastClickAt: 0 },
})

const passwordStrength = computed(() => {
  const password = registerForm.password
  if (!password) return { text: '' }

  let score = 0
  if (password.length >= 6) score++
  if (password.length >= 8) score++
  if (/[A-Z]/.test(password)) score++
  if (/[0-9]/.test(password)) score++
  if (/[^A-Za-z0-9]/.test(password)) score++

  if (score <= 1) return { text: '密码强度：弱' }
  if (score <= 3) return { text: '密码强度：中' }
  return { text: '密码强度：强' }
})

function resetMessage() {
  errorMessage.value = ''
  successMessage.value = ''
}

function resetErrors() {
  Object.values(formErrors).forEach((tabErrors) => {
    Object.keys(tabErrors).forEach((field) => {
      tabErrors[field] = ''
    })
  })
}

function clearAllTimers() {
  Object.values(codeState).forEach((state) => {
    if (state.timer) {
      clearInterval(state.timer)
      state.timer = null
    }
  })
}

function validateField(tab, field, value) {
  if (field === 'email') {
    if (!value) {
      formErrors[tab][field] = '请输入邮箱'
      return
    }
    formErrors[tab][field] = emailRegex.test(value) ? '' : '请输入正确的邮箱'
    return
  }

  if (field === 'code') {
    if (!value) {
      formErrors[tab][field] = '请输入验证码'
      return
    }
    formErrors[tab][field] = codeRegex.test(value) ? '' : '验证码为 6 位数字'
    return
  }

  if (field === 'displayName') {
    if (!value || !value.trim()) {
      formErrors[tab][field] = '请输入昵称'
      return
    }
    formErrors[tab][field] = value.trim().length > 60 ? '昵称不能超过 60 个字符' : ''
    return
  }

  if (field === 'phone') {
    formErrors[tab][field] = phoneRegex.test(value) ? '' : '手机号格式不正确'
    return
  }

  if (field === 'password') {
    if (!value) {
      formErrors[tab][field] = '请输入密码'
      return
    }
    if (tab === 'register' || tab === 'forgot') {
      formErrors[tab][field] = value.length < 6 ? '密码至少 6 位' : ''
      return
    }
    formErrors[tab][field] = ''
    return
  }

  if (field === 'confirmPassword') {
    if (!value) {
      formErrors[tab][field] = '请确认密码'
      return
    }
    const compareValue = tab === 'register' ? registerForm.password : forgotForm.password
    formErrors[tab][field] = value === compareValue ? '' : '两次密码输入不一致'
  }
}

function isFormValid(tab) {
  if (tab === 'login') {
    validateField('login', 'email', loginForm.email)
    validateField('login', 'password', loginForm.password)
    validateField('login', 'code', loginForm.code)
    return !formErrors.login.email && !formErrors.login.password && !formErrors.login.code
  }

  if (tab === 'register') {
    validateField('register', 'email', registerForm.email)
    validateField('register', 'displayName', registerForm.displayName)
    validateField('register', 'phone', registerForm.phone)
    validateField('register', 'password', registerForm.password)
    validateField('register', 'confirmPassword', registerForm.confirmPassword)
    validateField('register', 'code', registerForm.code)

    return !formErrors.register.email
      && !formErrors.register.displayName
      && !formErrors.register.phone
      && !formErrors.register.password
      && !formErrors.register.confirmPassword
      && !formErrors.register.code
  }

  validateField('forgot', 'email', forgotForm.email)
  validateField('forgot', 'code', forgotForm.code)
  validateField('forgot', 'password', forgotForm.password)
  validateField('forgot', 'confirmPassword', forgotForm.confirmPassword)
  return !formErrors.forgot.email && !formErrors.forgot.code && !formErrors.forgot.password && !formErrors.forgot.confirmPassword
}

function getFormByTab(tab) {
  if (tab === 'register') return registerForm
  if (tab === 'forgot') return forgotForm
  return loginForm
}

function getSceneByTab(tab) {
  if (tab === 'register') return 'REGISTER'
  if (tab === 'forgot') return 'FORGOT_PASSWORD'
  return 'LOGIN'
}

function startCountdown(tab) {
  const state = codeState[tab]
  state.countdown = 60
  if (state.timer) clearInterval(state.timer)
  state.timer = setInterval(() => {
    state.countdown -= 1
    if (state.countdown <= 0) {
      clearInterval(state.timer)
      state.timer = null
      state.countdown = 0
    }
  }, 1000)
}

async function sendCode(tab) {
  resetMessage()
  const form = getFormByTab(tab)
  const email = (form.email || '').trim()
  validateField(tab, 'email', email)
  if (formErrors[tab].email) return
  if (!emailRegex.test(email)) {
    formErrors[tab].email = '请输入正确的邮箱'
    return
  }

  const state = codeState[tab]
  if (state.sending || state.countdown > 0) return
  const now = Date.now()
  if (now - state.lastClickAt < 800) return
  state.lastClickAt = now

  state.sending = true
  try {
    await sendAuthCode({
      email,
      scene: getSceneByTab(tab),
    })
    successMessage.value = '验证码已发送，请查收邮箱'
    startCountdown(tab)
  } catch (error) {
    errorMessage.value = error.message || '验证码发送失败，请稍后重试'
  } finally {
    state.sending = false
  }
}

function codeButtonText(tab) {
  const state = codeState[tab]
  if (state.sending) return '发送中...'
  if (state.countdown > 0) return `${state.countdown}s 后重试`
  return '发送验证码'
}

async function submitLogin() {
  resetMessage()
  if (!isFormValid('login')) return

  loading.value = true
  try {
    const res = await loginByEmail({
      email: loginForm.email,
      password: loginForm.password,
      code: loginForm.code,
    })

    if (res?.token && res?.user) {
      localStorage.setItem('token', res.token)
      localStorage.setItem('user', JSON.stringify(res.user))
      successMessage.value = '登录成功，正在跳转...'
      setTimeout(() => router.push('/dashboard'), 600)
    }
  } catch (error) {
    errorMessage.value = error.message || '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function submitRegister() {
  resetMessage()
  if (!isFormValid('register')) return

  loading.value = true
  try {
    await registerByEmail({
      email: registerForm.email,
      displayName: registerForm.displayName.trim(),
      phone: registerForm.phone.trim(),
      password: registerForm.password,
      code: registerForm.code,
    })

    successMessage.value = '注册成功，请登录获取 token'
    setTimeout(() => {
      activeTab.value = 'login'
      registerForm.email = ''
      registerForm.displayName = ''
      registerForm.phone = ''
      registerForm.password = ''
      registerForm.confirmPassword = ''
      registerForm.code = ''
      resetErrors()
    }, 800)
  } catch (error) {
    errorMessage.value = error.message || '注册失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function submitForgotPassword() {
  resetMessage()
  if (!isFormValid('forgot')) return

  loading.value = true
  try {
    await forgotPassword({
      email: forgotForm.email,
      code: forgotForm.code,
      password: forgotForm.password,
    })
    successMessage.value = '密码已重置，请使用新密码登录'
  } catch (error) {
    errorMessage.value = error.message || '发送失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

watch(activeTab, () => {
  resetMessage()
  resetErrors()
})

onBeforeUnmount(() => {
  clearAllTimers()
})
</script>

<template>
  <main class="auth-page">
    <section class="auth-card">
      <h1>账号中心</h1>
      <p class="subtitle">登录、注册与找回密码</p>

      <div class="tabs">
        <button 
          :class="['tab', { active: activeTab === 'login' }]" 
          @click="activeTab = 'login'"
        >
          登录
        </button>
        <button 
          :class="['tab', { active: activeTab === 'register' }]" 
          @click="activeTab = 'register'"
        >
          注册
        </button>
        <button 
          :class="['tab', { active: activeTab === 'forgot' }]" 
          @click="activeTab = 'forgot'"
        >
          找回
        </button>
      </div>

      <form v-if="activeTab === 'login'" class="form" @submit.prevent="submitLogin">
        <label class="form-label">
          <span class="label-text">邮箱</span>
          <input 
            v-model="loginForm.email" 
            type="email" 
            class="input"
            @blur="validateField('login', 'email', loginForm.email)" 
          />
          <span v-if="formErrors.login.email" class="error-text">{{ formErrors.login.email }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">密码</span>
          <div class="input-with-button">
            <input
              v-model="loginForm.password"
              :type="showPassword ? 'text' : 'password'"
              class="input"
              @blur="validateField('login', 'password', loginForm.password)"
            />
            <button type="button" class="toggle-btn" @click="showPassword = !showPassword">
              {{ showPassword ? '隐藏' : '显示' }}
            </button>
          </div>
          <span v-if="formErrors.login.password" class="error-text">{{ formErrors.login.password }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">验证码</span>
          <div class="input-with-button">
            <input 
              v-model="loginForm.code" 
              maxlength="6" 
              class="input"
              @blur="validateField('login', 'code', loginForm.code)" 
            />
            <button
              type="button"
              class="code-btn"
              :disabled="codeState.login.sending || codeState.login.countdown > 0"
              @click="sendCode('login')"
            >
              <span v-if="codeState.login.sending" class="spinner"></span>
              <span>{{ codeButtonText('login') }}</span>
            </button>
          </div>
          <span v-if="formErrors.login.code" class="error-text">{{ formErrors.login.code }}</span>
        </label>

        <button type="submit" class="submit-btn" :disabled="loading">
          {{ loading ? '登录中...' : '登录' }}
        </button>
      </form>

      <form v-if="activeTab === 'register'" class="form" @submit.prevent="submitRegister">
        <label class="form-label">
          <span class="label-text">邮箱</span>
          <input 
            v-model="registerForm.email" 
            type="email" 
            class="input"
            @blur="validateField('register', 'email', registerForm.email)" 
          />
          <span v-if="formErrors.register.email" class="error-text">{{ formErrors.register.email }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">昵称</span>
          <input 
            v-model="registerForm.displayName" 
            class="input"
            @blur="validateField('register', 'displayName', registerForm.displayName)" 
          />
          <span v-if="formErrors.register.displayName" class="error-text">{{ formErrors.register.displayName }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">手机号（可选）</span>
          <input 
            v-model="registerForm.phone" 
            class="input"
            @blur="validateField('register', 'phone', registerForm.phone)" 
          />
          <span v-if="formErrors.register.phone" class="error-text">{{ formErrors.register.phone }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">密码</span>
          <input
            v-model="registerForm.password"
            :type="showPassword ? 'text' : 'password'"
            class="input"
            @blur="validateField('register', 'password', registerForm.password)"
          />
          <span v-if="formErrors.register.password" class="error-text">{{ formErrors.register.password }}</span>
          <span v-else-if="passwordStrength.text" class="strength-text">{{ passwordStrength.text }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">确认密码</span>
          <div class="input-with-button">
            <input
              v-model="registerForm.confirmPassword"
              :type="showConfirmPassword ? 'text' : 'password'"
              class="input"
              @blur="validateField('register', 'confirmPassword', registerForm.confirmPassword)"
            />
            <button type="button" class="toggle-btn" @click="showConfirmPassword = !showConfirmPassword">
              {{ showConfirmPassword ? '隐藏' : '显示' }}
            </button>
          </div>
          <span v-if="formErrors.register.confirmPassword" class="error-text">{{ formErrors.register.confirmPassword }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">验证码</span>
          <div class="input-with-button">
            <input 
              v-model="registerForm.code" 
              maxlength="6" 
              class="input"
              @blur="validateField('register', 'code', registerForm.code)" 
            />
            <button
              type="button"
              class="code-btn"
              :disabled="codeState.register.sending || codeState.register.countdown > 0"
              @click="sendCode('register')"
            >
              <span v-if="codeState.register.sending" class="spinner"></span>
              <span>{{ codeButtonText('register') }}</span>
            </button>
          </div>
          <span v-if="formErrors.register.code" class="error-text">{{ formErrors.register.code }}</span>
        </label>

        <button type="submit" class="submit-btn" :disabled="loading">
          {{ loading ? '注册中...' : '注册' }}
        </button>
      </form>

      <form v-if="activeTab === 'forgot'" class="form" @submit.prevent="submitForgotPassword">
        <label class="form-label">
          <span class="label-text">邮箱</span>
          <input 
            v-model="forgotForm.email" 
            type="email" 
            class="input"
            @blur="validateField('forgot', 'email', forgotForm.email)" 
          />
          <span v-if="formErrors.forgot.email" class="error-text">{{ formErrors.forgot.email }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">验证码</span>
          <div class="input-with-button">
            <input 
              v-model="forgotForm.code" 
              maxlength="6" 
              class="input"
              @blur="validateField('forgot', 'code', forgotForm.code)" 
            />
            <button
              type="button"
              class="code-btn"
              :disabled="codeState.forgot.sending || codeState.forgot.countdown > 0"
              @click="sendCode('forgot')"
            >
              <span v-if="codeState.forgot.sending" class="spinner"></span>
              <span>{{ codeButtonText('forgot') }}</span>
            </button>
          </div>
          <span v-if="formErrors.forgot.code" class="error-text">{{ formErrors.forgot.code }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">新密码</span>
          <div class="input-with-button">
            <input
              v-model="forgotForm.password"
              :type="showPassword ? 'text' : 'password'"
              class="input"
              @blur="validateField('forgot', 'password', forgotForm.password)"
            />
            <button type="button" class="toggle-btn" @click="showPassword = !showPassword">
              {{ showPassword ? '隐藏' : '显示' }}
            </button>
          </div>
          <span v-if="formErrors.forgot.password" class="error-text">{{ formErrors.forgot.password }}</span>
        </label>

        <label class="form-label">
          <span class="label-text">确认密码</span>
          <div class="input-with-button">
            <input
              v-model="forgotForm.confirmPassword"
              :type="showConfirmPassword ? 'text' : 'password'"
              class="input"
              @blur="validateField('forgot', 'confirmPassword', forgotForm.confirmPassword)"
            />
            <button type="button" class="toggle-btn" @click="showConfirmPassword = !showConfirmPassword">
              {{ showConfirmPassword ? '隐藏' : '显示' }}
            </button>
          </div>
          <span v-if="formErrors.forgot.confirmPassword" class="error-text">{{ formErrors.forgot.confirmPassword }}</span>
        </label>

        <button type="submit" class="submit-btn" :disabled="loading">
          {{ loading ? '提交中...' : '重置密码' }}
        </button>
      </form>

      <p v-if="errorMessage" class="message error">{{ errorMessage }}</p>
      <p v-if="successMessage" class="message success">{{ successMessage }}</p>
    </section>
  </main>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background-color: var(--color-light-gray);
}

.auth-card {
  width: 100%;
  max-width: 480px;
  background-color: var(--color-white);
  border-radius: 8px;
  padding: 40px;
  box-shadow: var(--shadow-card);
}

h1 {
  font-size: 28px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 8px;
  text-align: center;
}

.subtitle {
  font-size: 14px;
  color: var(--color-text-tertiary);
  text-align: center;
  margin-bottom: 32px;
}

.tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 24px;
  background-color: var(--color-light-gray);
  border-radius: 11px;
  padding: 4px;
}

.tab {
  flex: 1;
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

.form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-label {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.label-text {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.input {
  height: 44px;
  padding: 0 14px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  font-size: 17px;
  color: var(--color-text-primary);
  background-color: var(--color-white);
  transition: all 0.2s ease;
}

.input:focus {
  outline: none;
  border-color: var(--color-apple-blue);
  box-shadow: 0 0 0 3px rgba(0, 113, 227, 0.1);
}

.input::placeholder {
  color: var(--color-text-tertiary);
}

.input-with-button {
  display: flex;
  gap: 10px;
}

.input-with-button .input {
  flex: 1;
}

.toggle-btn,
.code-btn {
  padding: 0 16px;
  height: 44px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  background-color: var(--color-button-light);
  color: var(--color-apple-blue);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.toggle-btn:hover,
.code-btn:not(:disabled):hover {
  background-color: var(--color-button-active);
}

.code-btn:disabled,
.submit-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.spinner {
  display: inline-block;
  width: 14px;
  height: 14px;
  border: 2px solid rgba(0, 113, 227, 0.2);
  border-top-color: var(--color-apple-blue);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-right: 6px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.error-text {
  font-size: 13px;
  color: #ff3b30;
}

.strength-text {
  font-size: 13px;
  color: var(--color-text-tertiary);
}

.submit-btn {
  height: 44px;
  border: none;
  border-radius: 8px;
  background-color: var(--color-apple-blue);
  color: var(--color-white);
  font-size: 17px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  margin-top: 8px;
}

.submit-btn:hover:not(:disabled) {
  background-color: #0077ed;
}

.submit-btn:active:not(:disabled) {
  background-color: var(--color-button-active);
}

.message {
  margin-top: 20px;
  padding: 12px 16px;
  border-radius: 8px;
  font-size: 14px;
  text-align: center;
}

.message.error {
  background-color: #fff5f5;
  color: #ff3b30;
}

.message.success {
  background-color: #f0fdf4;
  color: #34c759;
}

@media (max-width: 560px) {
  .auth-card {
    padding: 24px 20px;
  }

  .input-with-button {
    flex-direction: column;
  }

  .toggle-btn,
  .code-btn {
    width: 100%;
  }
}
</style>
