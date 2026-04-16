<template>
  <section class="login-page">
    <div class="login-card">
      <h2>ZChat 管理后台</h2>
      <p>使用管理员账号登录，验证后自动进入后台</p>

      <label>
        邮箱
        <input v-model.trim="email" type="email" placeholder="admin@example.com" />
      </label>

      <label>
        密码
        <input v-model="password" type="password" placeholder="请输入密码" @keyup.enter="submit" />
      </label>

      <p class="login-tip">点击登录后将进行拼图验证，验证成功自动登录。</p>

      <p v-if="error" class="error-text">{{ error }}</p>

      <button class="btn btn-primary login-btn" :disabled="loading" @click="submit">
        {{ loading ? '登录中...' : '去验证并登录' }}
      </button>
    </div>

    <div v-if="showCaptchaDialog" class="captcha-dialog-mask" @click.self="closeCaptchaDialog">
      <div class="captcha-dialog" role="dialog" aria-modal="true" aria-label="滑动拼图验证">
        <div class="captcha-header">
          <strong>滑动拼图验证</strong>
          <button class="captcha-refresh" type="button" @click="refreshCaptcha">换一张</button>
        </div>

        <div class="captcha-stage">
          <div class="captcha-art">
            <div class="captcha-grid"></div>
            <div class="captcha-copy">
              <span>ZCHAT</span>
              <p>按住滑块拖动，让拼图对齐缺口位置</p>
            </div>
            <div class="captcha-slot" :style="slotStyle"></div>
            <div class="captcha-piece" :style="pieceStyle">
              <span></span>
            </div>
          </div>

          <div ref="sliderTrackRef" class="captcha-slider">
            <div class="captcha-slider-fill" :style="fillStyle"></div>
            <div class="captcha-slider-track-text">
              {{ loading ? '验证通过，正在登录...' : '按住滑块，拖动完成拼图' }}
            </div>
            <button
              class="captcha-handle"
              type="button"
              :class="{ passed: loading, dragging: dragging }"
              :style="handleStyle"
              :disabled="loading"
              @pointerdown="startDrag"
            >
              <span>{{ loading ? '✓' : '»' }}</span>
            </button>
          </div>
        </div>

        <p class="captcha-tip" :class="{ success: loading, error: !loading && captchaTip }">
          {{ captchaTip || '验证成功后将自动登录' }}
        </p>

        <div class="captcha-actions">
          <button class="btn btn-secondary" type="button" :disabled="loading" @click="closeCaptchaDialog">取消</button>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '../services/admin'

const router = useRouter()
const email = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')
const showCaptchaDialog = ref(false)
const sliderTrackRef = ref(null)
const dragging = ref(false)
const captchaTip = ref('')
const sliderOffset = ref(0)
const targetOffset = ref(0)
const targetTop = ref(0)

const CAPTCHA_ART_HEIGHT = 148
const PIECE_SIZE = 54
const HANDLE_SIZE = 46
const TRACK_PADDING = 6
const SUCCESS_TOLERANCE = 10

let dragStartX = 0
let dragStartOffset = 0

const slotStyle = computed(() => ({
  left: `${targetOffset.value}px`,
  top: `${targetTop.value}px`,
}))

const pieceStyle = computed(() => ({
  left: `${sliderOffset.value}px`,
  top: `${targetTop.value}px`,
}))

const fillStyle = computed(() => ({
  width: `${sliderOffset.value + HANDLE_SIZE / 2}px`,
}))

const handleStyle = computed(() => ({
  left: `${sliderOffset.value}px`,
}))

function getMaxOffset() {
  const width = sliderTrackRef.value?.clientWidth ?? 0
  return Math.max(width - HANDLE_SIZE - TRACK_PADDING * 2, 0)
}

function refreshCaptcha() {
  stopDrag()
  sliderOffset.value = 0
  captchaTip.value = '请拖动滑块完成拼图'

  const maxOffset = getMaxOffset()
  const min = Math.min(72, maxOffset)
  const max = Math.max(min, maxOffset - 24)
  targetOffset.value = max > min ? Math.round(min + Math.random() * (max - min)) : maxOffset
  const maxTop = Math.max(CAPTCHA_ART_HEIGHT - PIECE_SIZE - 14, 14)
  targetTop.value = Math.round(14 + Math.random() * (maxTop - 14))
}

function startDrag(event) {
  if (loading.value) return
  dragging.value = true
  dragStartX = event.clientX
  dragStartOffset = sliderOffset.value
  window.addEventListener('pointermove', onDrag)
  window.addEventListener('pointerup', stopDrag)
}

function onDrag(event) {
  if (!dragging.value) return
  const next = dragStartOffset + event.clientX - dragStartX
  sliderOffset.value = Math.min(Math.max(next, 0), getMaxOffset())
}

function stopDrag() {
  const wasDragging = dragging.value
  dragging.value = false
  window.removeEventListener('pointermove', onDrag)
  window.removeEventListener('pointerup', stopDrag)

  if (!wasDragging) return
  verifyCaptcha()
}

async function verifyCaptcha() {
  if (Math.abs(sliderOffset.value - targetOffset.value) <= SUCCESS_TOLERANCE) {
    sliderOffset.value = targetOffset.value
    captchaTip.value = '验证通过，正在登录...'
    await performLogin()
    return
  }

  captchaTip.value = '拼图未对齐，已刷新，请重试'
  refreshCaptcha()
}

async function submit() {
  if (!email.value || !password.value) {
    error.value = '请输入邮箱和密码'
    return
  }
  openCaptchaDialog()
}

function openCaptchaDialog() {
  error.value = ''
  captchaTip.value = ''
  showCaptchaDialog.value = true
  nextTick(() => {
    refreshCaptcha()
  })
}

function closeCaptchaDialog() {
  if (loading.value) return
  stopDrag()
  showCaptchaDialog.value = false
}

async function performLogin() {
  loading.value = true
  error.value = ''
  try {
    await login(email.value, password.value)
    closeCaptchaDialog()
    router.replace('/dashboard')
  } catch (e) {
    error.value = e.message || '登录失败'
    captchaTip.value = '登录失败，拼图已刷新，请重试'
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(() => {
  stopDrag()
})
</script>
