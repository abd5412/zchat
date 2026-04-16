import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getMyProfile, updateProfile } from '@/services/user'

export const useUserStore = defineStore('user', () => {
  const user = ref(null)
  const token = ref(null)
  const loading = ref(false)
  const error = ref(null)

  const isLoggedIn = computed(() => !!token.value && !!user.value)

  const loadFromLocalStorage = () => {
    const storedToken = localStorage.getItem('token')
    const storedUser = localStorage.getItem('user')
    
    if (storedToken) {
      token.value = storedToken
    }
    if (storedUser) {
      try {
        user.value = JSON.parse(storedUser)
      } catch (e) {
        console.error('Failed to parse stored user', e)
      }
    }
  }

  const setUser = (userData) => {
    user.value = userData
    if (userData) {
      localStorage.setItem('user', JSON.stringify(userData))
    }
  }

  const setToken = (authToken) => {
    token.value = authToken
    if (authToken) {
      localStorage.setItem('token', authToken)
    }
  }

  const login = (userData, authToken) => {
    setUser(userData)
    setToken(authToken)
    error.value = null
  }

  const logout = () => {
    user.value = null
    token.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    error.value = null
  }

  const fetchProfile = async () => {
    loading.value = true
    error.value = null
    try {
      const data = await getMyProfile()
      setUser(data)
      return data
    } catch (e) {
      error.value = e.message || 'Failed to fetch profile'
      throw e
    } finally {
      loading.value = false
    }
  }

  const updateUserProfile = async (profileData) => {
    loading.value = true
    error.value = null
    try {
      const updated = await updateProfile(profileData)
      setUser(updated)
      return updated
    } catch (e) {
      error.value = e.message || 'Failed to update profile'
      throw e
    } finally {
      loading.value = false
    }
  }

  return {
    user,
    token,
    loading,
    error,
    isLoggedIn,
    loadFromLocalStorage,
    setUser,
    setToken,
    login,
    logout,
    fetchProfile,
    updateUserProfile
  }
})
