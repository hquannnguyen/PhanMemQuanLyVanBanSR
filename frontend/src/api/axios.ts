import axios from 'axios'
import router from '../router'

const instance = axios.create({
  baseURL: '', // Vite proxy routes '/api' to backend
  timeout: 10000,
})

// Request interceptor to attach JWT token
instance.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('dsems_token')
    if (token && config.headers) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// Response interceptor to handle errors (like 401 Unauthorized)
instance.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('dsems_token')
      localStorage.removeItem('dsems_user')
      
      // Redirect to login page if we are not already there
      if (router.currentRoute.value.path !== '/login') {
        router.push('/login')
      }
    }
    return Promise.reject(error)
  }
)

export default instance
