<template>
  <main class="login-page">
    <section class="login-panel-left" aria-label="AI 平台品牌信息">
      <canvas ref="brandCanvas" class="brand-canvas" aria-hidden="true" />
      <div class="brand-content">
        <div class="brand-hero">
          <p class="brand-title">AI 平台</p>
        </div>
      </div>
    </section>

    <section class="login-panel-right">
      <div class="login-container">
        <div class="brand-lockup">
          <el-icon class="brand-mark" :size="34"><Box /></el-icon>
          <span>AI 平台</span>
        </div>

        <header class="login-header">
          <h1 class="login-title">欢迎回来</h1>
          <p class="login-subtitle">登录以访问您的 AI 运维控制台</p>
        </header>

        <el-form :model="form" class="login-form" @submit.prevent="handleLogin">
          <div class="form-item">
            <label class="form-label" for="login-username">用户名</label>
            <el-input
              id="login-username"
              v-model="form.username"
              class="custom-input"
              placeholder="请输入用户名"
              size="large"
              :prefix-icon="User"
              autocomplete="username"
            />
          </div>

          <div class="form-item">
            <label class="form-label" for="login-password">密码</label>
            <el-input
              id="login-password"
              v-model="form.password"
              class="custom-input"
              type="password"
              placeholder="请输入密码"
              size="large"
              show-password
              :prefix-icon="Lock"
              autocomplete="current-password"
              @keyup.enter="handleLogin"
            />
          </div>

          <div class="form-options">
            <el-checkbox v-model="rememberMe">记住我</el-checkbox>
          </div>

          <el-button
            type="primary"
            size="large"
            native-type="submit"
            class="login-btn"
            :loading="loading"
          >
            {{ loading ? '登录中...' : '登录' }}
          </el-button>
        </el-form>
      </div>
    </section>
  </main>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Box, Lock, User } from '@element-plus/icons-vue'
import api from '../api'
import { setAuthToken, setStoredUser } from '../utils/authStorage'

const router = useRouter()
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const rememberMe = ref(false)
const brandCanvas = ref(null)

let animationFrame = 0
let resizeObserver = null
let prefersReducedMotion = false

const resizeCanvas = () => {
  const canvas = brandCanvas.value
  if (!canvas) return
  const bounds = canvas.getBoundingClientRect()
  const scale = Math.min(window.devicePixelRatio || 1, 2)
  canvas.width = Math.max(1, Math.floor(bounds.width * scale))
  canvas.height = Math.max(1, Math.floor(bounds.height * scale))
}

const drawBrandBackground = (time = 0) => {
  const canvas = brandCanvas.value
  if (!canvas) return

  const context = canvas.getContext('2d')
  const scale = Math.min(window.devicePixelRatio || 1, 2)
  const width = canvas.width / scale
  const height = canvas.height / scale
  const phase = time / 6000
  context.setTransform(scale, 0, 0, scale, 0, 0)
  context.clearRect(0, 0, width, height)
  context.fillStyle = '#f5f5f7'
  context.fillRect(0, 0, width, height)

  const orbs = [
    { x: 0.28 + Math.sin(phase) * 0.08, y: 0.26 + Math.cos(phase * 0.8) * 0.06, r: 0.56, color: 'rgba(0, 113, 227, 0.18)' },
    { x: 0.76 + Math.cos(phase * 0.9) * 0.07, y: 0.68 + Math.sin(phase * 0.7) * 0.08, r: 0.62, color: 'rgba(90, 200, 250, 0.22)' },
    { x: 0.34 + Math.cos(phase * 0.6) * 0.06, y: 0.78 + Math.sin(phase * 1.1) * 0.05, r: 0.48, color: 'rgba(88, 86, 214, 0.13)' }
  ]

  orbs.forEach(orb => {
    const cx = width * orb.x
    const cy = height * orb.y
    const radius = Math.max(width, height) * orb.r
    const grad = context.createRadialGradient(cx, cy, 0, cx, cy, radius)
    grad.addColorStop(0, orb.color)
    grad.addColorStop(1, 'rgba(245, 245, 247, 0)')
    context.fillStyle = grad
    context.fillRect(0, 0, width, height)
  })

  if (!prefersReducedMotion) {
    animationFrame = window.requestAnimationFrame(drawBrandBackground)
  }
}

onMounted(() => {
  prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  resizeCanvas()
  resizeObserver = new ResizeObserver(resizeCanvas)
  resizeObserver.observe(brandCanvas.value)
  drawBrandBackground()
})

onBeforeUnmount(() => {
  window.cancelAnimationFrame(animationFrame)
  resizeObserver?.disconnect()
})

const handleLogin = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }

  loading.value = true
  try {
    const res = await api.login(form)
    if (res.data.code === 200) {
      setAuthToken(res.data.data.token)
      setStoredUser(res.data.data)
      ElMessage.success({ message: '登录成功，欢迎回来！', duration: 1500 })
      router.push('/dashboard')
    } else {
      ElMessage.error(res.data.message || '登录失败')
    }
  } catch (e) {
    ElMessage.error('登录失败，请检查网络连接')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: clamp(500px, 43vw, 720px) minmax(0, 1fr);
  min-height: 100vh;
  background: #ffffff;
}

.login-panel-left {
  min-height: 100vh;
  position: relative;
  overflow: hidden;
  background-color: var(--bg-base);
  border-right: 1px solid var(--border-color);
}

.brand-canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.brand-content {
  position: relative;
  z-index: 1;
  display: flex;
  min-height: 100vh;
  flex-direction: column;
  justify-content: center;
  padding: clamp(64px, 8vw, 132px) clamp(64px, 5.7vw, 96px);
  padding-bottom: clamp(180px, 24vh, 300px);
  color: var(--text-primary);
}

.brand-hero {
  max-width: 100%;
}

.brand-title {
  margin: 0;
  color: var(--text-primary);
  font-size: clamp(48px, 4.8vw, 72px);
  font-weight: 600;
  letter-spacing: -0.035em;
  line-height: 1.06;
}

.login-panel-right {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 0;
  padding: 64px 48px;
  background: #ffffff;
}

.login-container {
  width: min(100%, 440px);
  padding: 0 var(--space-6);
  animation: form-enter 320ms var(--ease-out) both;
}

.brand-lockup {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin-bottom: var(--space-8);
  color: var(--text-primary);
  font-size: 20px;
  font-weight: 600;
  letter-spacing: -0.02em;
  line-height: 1;
}

.brand-mark {
  color: var(--accent-cyan);
  width: 24px;
  height: 24px;
}

.login-header {
  margin-bottom: var(--space-8);
}

.login-title {
  margin: 0;
  color: var(--text-primary);
  font-size: 32px;
  font-weight: 600;
  letter-spacing: -0.028em;
  line-height: 1.18;
}

.login-subtitle {
  margin: 10px 0 0;
  color: var(--text-muted);
  font-size: 15px;
  line-height: 1.5;
}

.login-form {
  display: grid;
  gap: 20px;
}

.form-item {
  display: grid;
  gap: 8px;
}

.form-label {
  color: var(--text-secondary);
  font-size: 13px;
  font-weight: 600;
  line-height: 1.4;
}

.custom-input :deep(.el-input__wrapper) {
  min-height: 44px;
  padding: 0 14px;
  border: 1px solid var(--border-strong);
  border-radius: 12px;
  background: #fafafc;
  box-shadow: none !important;
  transition: border-color var(--transition-fast), box-shadow var(--transition-fast), background-color var(--transition-fast);
}

.custom-input :deep(.el-input__wrapper:hover) {
  border-color: #b8b8bf;
  background: #ffffff;
}

.custom-input :deep(.el-input__wrapper.is-focus) {
  border-color: var(--accent-cyan) !important;
  background: #ffffff;
  box-shadow: var(--focus-ring) !important;
}

.custom-input :deep(.el-input__inner) {
  color: var(--text-primary);
  font-size: 15px;
}

.custom-input :deep(.el-input__inner::placeholder) {
  color: var(--text-muted);
}

.custom-input :deep(.el-input__prefix-inner),
.custom-input :deep(.el-input__suffix-inner) {
  color: var(--text-muted);
}

.form-options {
  display: flex;
  align-items: center;
  min-height: 20px;
  margin-top: -2px;
}

.form-options :deep(.el-checkbox__label) {
  color: var(--text-secondary);
  font-size: 13.5px;
}

.form-options :deep(.el-checkbox__inner) {
  width: 16px;
  height: 16px;
  border-color: var(--border-strong);
  border-radius: 5px;
}

.form-options :deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
  border-color: var(--accent-cyan);
  background: var(--accent-cyan);
}

.login-btn {
  width: 100%;
  height: 44px;
  margin-top: 4px;
  border-radius: 12px;
  background: var(--accent-cyan);
  border-color: var(--accent-cyan);
  box-shadow: 0 2px 8px rgba(0, 113, 227, 0.22);
  color: #ffffff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: -0.01em;
}

.login-btn:hover:not(.is-loading),
.login-btn:focus-visible:not(.is-loading) {
  background: var(--accent-blue-hover);
  border-color: var(--accent-blue-hover);
  box-shadow: 0 6px 18px rgba(0, 113, 227, 0.28);
}

.login-btn:focus-visible {
  outline: none;
  box-shadow: var(--focus-ring);
}

@keyframes form-enter {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 1320px) {
  .login-page {
    grid-template-columns: clamp(460px, 41vw, 570px) minmax(0, 1fr);
  }
}

@media (max-width: 1100px) {
  .login-page {
    grid-template-columns: clamp(440px, 40vw, 520px) minmax(0, 1fr);
  }

  .login-panel-right {
    padding: 48px var(--space-8);
  }

  .login-container {
    padding: 0;
  }

  .brand-content {
    padding-inline: 48px;
  }

}

@media (max-width: 960px) {
  .login-page {
    display: block;
  }

  .login-panel-left {
    display: none;
  }

  .login-panel-right {
    min-height: 100vh;
    padding: 40px var(--space-6);
  }

  .login-container {
    width: min(100%, 440px);
  }
}

@media (max-width: 480px) {
  .login-panel-right {
    padding: var(--space-8) var(--space-6);
  }

  .brand-lockup {
    margin-bottom: var(--space-8);
    font-size: 21px;
  }

  .login-header {
    margin-bottom: 40px;
  }

  .login-title {
    font-size: 32px;
  }

  .login-form {
    gap: var(--space-6);
  }
}

@media (prefers-reduced-motion: reduce) {
  .login-container {
    animation: none;
  }
}
</style>
