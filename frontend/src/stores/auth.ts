import { defineStore } from 'pinia'
import axios from '../api/axios'

interface UserState {
  id: number
  username: string
  email: string
  fullName: string
  department: string
  enabled: boolean
  roles: string[]
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('dsems_token') || '',
    user: JSON.parse(localStorage.getItem('dsems_user') || 'null') as UserState | null,
    loading: false,
  }),
  getters: {
    isAuthenticated: (state) => !!state.token && !!state.user,
    roles: (state) => state.user?.roles || [],
    isAdmin(): boolean {
      return this.roles.includes('ROLE_ADMIN')
    },
    isManager(): boolean {
      return this.roles.includes('ROLE_MANAGER')
    },
    isUser(): boolean {
      return this.roles.includes('ROLE_USER')
    },
    fullName: (state) => state.user?.fullName || '',
    username: (state) => state.user?.username || '',
  },
  actions: {
    async login(username: string, password: string) {
      this.loading = true
      try {
        const response = await axios.post('/api/v1/auth/login', { username, password })
        const token = response.data.data.accessToken
        this.token = token
        localStorage.setItem('dsems_token', token)
        
        // Fetch current user details via GET /api/v1/users/me
        const userResponse = await axios.get('/api/v1/users/me')
        const userDetail = userResponse.data.data
        this.user = userDetail
        localStorage.setItem('dsems_user', JSON.stringify(userDetail))
        
        return true
      } catch (error) {
        this.logout()
        throw error
      } finally {
        this.loading = false
      }
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('dsems_token')
      localStorage.removeItem('dsems_user')
    },
  },
})
