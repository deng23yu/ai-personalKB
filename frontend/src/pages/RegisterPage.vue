<template>
  <div class="auth-page">
    <div class="auth-container">
      <div class="auth-header">
        <div class="logo">
          <svg viewBox="0 0 32 32" class="logo-icon">
            <rect width="32" height="32" rx="6" fill="var(--color-primary)"/>
            <path d="M8 8h16v2H10v12h12v-6h2v8H8V8z" fill="var(--color-bg-page)"/>
            <circle cx="22" cy="11" r="2" fill="var(--color-accent)"/>
          </svg>
        </div>
        <h1 class="auth-title">创建账户</h1>
        <p class="auth-subtitle">开始构建您的个人知识库</p>
      </div>

      <form class="auth-form" @submit.prevent="handleSubmit">
        <div class="form-group">
          <label for="username" class="form-label">用户名</label>
          <input
            id="username"
            v-model="form.username"
            type="text"
            class="form-input"
            placeholder="请输入用户名 (至少3位)"
            required
            autocomplete="username"
          />
        </div>

        <div class="form-group">
          <label for="email" class="form-label">邮箱</label>
          <input
            id="email"
            v-model="form.email"
            type="email"
            class="form-input"
            placeholder="请输入邮箱 (可选)"
            autocomplete="email"
          />
        </div>

        <div class="form-group">
          <label for="nickname" class="form-label">昵称</label>
          <input
            id="nickname"
            v-model="form.nickname"
            type="text"
            class="form-input"
            placeholder="请输入昵称 (可选)"
            autocomplete="nickname"
          />
        </div>

        <div class="form-group">
          <label for="password" class="form-label">密码</label>
          <input
            id="password"
            v-model="form.password"
            type="password"
            class="form-input"
            placeholder="请输入密码 (至少8位)"
            required
            autocomplete="new-password"
            minlength="8"
          />
        </div>

        <div class="form-group">
          <label for="confirmPassword" class="form-label">确认密码</label>
          <input
            id="confirmPassword"
            v-model="form.confirmPassword"
            type="password"
            class="form-input"
            placeholder="请再次输入密码"
            required
            autocomplete="new-password"
          />
        </div>

        <div v-if="errorMessage" class="error-message">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/>
            <line x1="12" y1="8" x2="12" y2="12"/>
            <line x1="12" y1="16" x2="12.01" y2="16"/>
          </svg>
          {{ errorMessage }}
        </div>

        <div v-if="successMessage" class="success-message">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M22 11.08V12a10 10 0 11-5.93-9.14"/>
            <polyline points="22,4 12,14.01 9,11.01"/>
          </svg>
          {{ successMessage }}
        </div>

        <button type="submit" class="submit-btn" :disabled="loading">
          <span v-if="loading" class="loading-spinner"></span>
          <span v-else>注 册</span>
        </button>
      </form>

      <div class="auth-footer">
        <span class="footer-text">已有账户？</span>
        <router-link to="/login" class="footer-link">立即登录</router-link>
      </div>
    </div>

    <div class="auth-decoration">
      <div class="deco-card deco-card-1"></div>
      <div class="deco-card deco-card-2"></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const form = ref({
  username: '',
  email: '',
  nickname: '',
  password: '',
  confirmPassword: ''
})
const loading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')

async function handleSubmit() {
  errorMessage.value = ''
  successMessage.value = ''

  if (form.value.password !== form.value.confirmPassword) {
    errorMessage.value = '两次输入的密码不一致'
    return
  }

  if (form.value.password.length < 8) {
    errorMessage.value = '密码长度至少为 8 位'
    return
  }

  if (form.value.username.length < 3) {
    errorMessage.value = '用户名长度至少为 3 位'
    return
  }

  loading.value = true

  try {
    await authStore.register(
      form.value.username,
      form.value.password,
      form.value.email || undefined,
      form.value.nickname || undefined
    )
    successMessage.value = '注册成功，正在跳转...'
    setTimeout(() => {
      router.push('/login')
    }, 1500)
  } catch (error: unknown) {
    errorMessage.value = error instanceof Error ? error.message : '注册失败'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-6);
  background: var(--color-bg-page);
  position: relative;
  overflow: hidden;
}

.auth-container {
  width: 100%;
  max-width: 400px;
  background: var(--color-bg-surface);
  border-radius: var(--radius-xl);
  padding: var(--space-10);
  box-shadow: var(--shadow-xl);
  position: relative;
  z-index: 1;
  animation: slideUp 0.6s ease-out;
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.auth-header {
  text-align: center;
  margin-bottom: var(--space-8);
}

.logo {
  display: flex;
  justify-content: center;
  margin-bottom: var(--space-6);
}

.logo-icon {
  width: 48px;
  height: 48px;
}

.auth-title {
  font-size: var(--text-2xl);
  font-weight: 700;
  color: var(--color-text-primary);
  margin-bottom: var(--space-2);
  letter-spacing: -0.02em;
}

.auth-subtitle {
  color: var(--color-text-secondary);
  font-size: var(--text-sm);
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.form-label {
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-text-primary);
}

.form-input {
  height: 48px;
  padding: 0 var(--space-4);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: var(--text-base);
  color: var(--color-text-primary);
  background: var(--color-bg-surface);
  transition: all var(--transition-fast);
}

.form-input:focus {
  border-color: var(--color-accent);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.form-input::placeholder {
  color: var(--color-text-tertiary);
}

.error-message {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  background: rgba(220, 38, 38, 0.08);
  border-radius: var(--radius-md);
  color: var(--color-error);
  font-size: var(--text-sm);
}

.error-message svg {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}

.success-message {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  background: rgba(5, 150, 105, 0.08);
  border-radius: var(--radius-md);
  color: var(--color-success);
  font-size: var(--text-sm);
}

.success-message svg {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}

.submit-btn {
  height: 48px;
  background: var(--color-primary);
  color: var(--color-text-inverse);
  font-size: var(--text-base);
  font-weight: 600;
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
  display: flex;
  align-items: center;
  justify-content: center;
}

.submit-btn:hover:not(:disabled) {
  background: var(--color-primary-dark);
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.submit-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.loading-spinner {
  width: 20px;
  height: 20px;
  border: 2px solid transparent;
  border-top-color: currentColor;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.auth-footer {
  margin-top: var(--space-6);
  text-align: center;
  display: flex;
  justify-content: center;
  gap: var(--space-2);
}

.footer-text {
  color: var(--color-text-secondary);
  font-size: var(--text-sm);
}

.footer-link {
  color: var(--color-accent);
  font-size: var(--text-sm);
  font-weight: 500;
}

.auth-decoration {
  position: absolute;
  inset: 0;
  pointer-events: none;
  overflow: hidden;
}

.deco-card {
  position: absolute;
  border-radius: var(--radius-xl);
}

.deco-card-1 {
  width: 300px;
  height: 300px;
  background: linear-gradient(135deg, var(--color-accent) 0%, transparent 60%);
  top: -100px;
  left: -100px;
  opacity: 0.08;
}

.deco-card-2 {
  width: 200px;
  height: 200px;
  border: 2px solid var(--color-border);
  bottom: 10%;
  right: 5%;
  opacity: 0.3;
}
</style>
