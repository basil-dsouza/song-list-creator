import axios from 'axios'

const apiClient = axios.create({
    baseURL: import.meta.env.DEV ? (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080') : '',
    withCredentials: true
})

apiClient.interceptors.response.use(
    (response) => response,
    (error) => {
        const status = error.response?.status
        const url = error.config?.url || ''
        if (status === 401 && !url.includes('/api/auth/me') && !url.includes('/api/auth/google')) {
            window.dispatchEvent(new CustomEvent('slc:unauthorized'))
        }
        return Promise.reject(error)
    }
)

export default apiClient
