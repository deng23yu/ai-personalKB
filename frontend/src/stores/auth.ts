import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/api'

export interface User {
  id: string
  username: string
  email?: string
  nickname?: string
  avatarUrl?: string
  role: string
  status: string
  createdAt?: string
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem('token'))
  const user = ref<User | null>(null)

  const isAuthenticated = computed(() => !!token.value)
  const isAdmin = computed(() => user.value?.role === 'ADMIN')

  async function login(username: string, password: string) {
    const response = await api.post<{ tokenName: string; tokenValue: string; user: User }>('/auth/login', {
      account: username,
      password
    })
    token.value = response.tokenValue
    user.value = response.user
    localStorage.setItem('token', response.tokenValue)
    return response
  }

  async function register(username: string, password: string, email?: string, nickname?: string) {
    const response = await api.post<User>('/auth/register', {
      username,
      password,
      email,
      nickname
    })
    return response
  }

  async function fetchCurrentUser() {
    if (!token.value) return null
    try {
      const response = await api.get<User>('/auth/me')
      user.value = response
      return response
    } catch {
      logout()
      return null
    }
  }

  function logout() {
    token.value = null
    user.value = null
    localStorage.removeItem('token')
  }

  return {
    token,
    user,
    isAuthenticated,
    isAdmin,
    login,
    register,
    fetchCurrentUser,
    logout
  }
})
