import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi } from '../api'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('cycle_token') || '')
  const user = ref<any>(JSON.parse(localStorage.getItem('cycle_user') || 'null'))

  const isLogin = computed(() => !!token.value)
  const userType = computed(() => user.value?.userType || '')
  const isPlatform = computed(() => userType.value === 'PLATFORM')
  const homePath = computed(() => (isPlatform.value ? '/platform/dashboard' : '/tenant/dashboard'))

  async function login(payload: any) {
    const data: any = await authApi.login(payload)
    token.value = data.token
    user.value = data.user
    localStorage.setItem('cycle_token', data.token)
    localStorage.setItem('cycle_user', JSON.stringify(data.user))
    return data.user
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('cycle_token')
    localStorage.removeItem('cycle_user')
  }

  return { token, user, isLogin, userType, isPlatform, homePath, login, logout }
})
