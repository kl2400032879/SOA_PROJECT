import axios from 'axios'

export const api = axios.create({
  // Same-origin in Docker (Nginx proxies /api to the Gateway); Vite uses its dev proxy.
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
  timeout: 15000,
})
api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('carewell.token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})
api.interceptors.response.use((response) => response, (error) => {
  if (error.response?.status === 401 && sessionStorage.getItem('carewell.token')) {
    window.dispatchEvent(new Event('carewell:expired'))
  }
  return Promise.reject(error)
})
export function messageFor(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as { message?: string; detail?: string; error?: string } | undefined
    if (data?.detail) return data.detail
    if (data?.message) return data.message
    if (typeof data?.error === 'string') return data.error
    if (error.code === 'ECONNABORTED') return 'The service took too long to respond. Please try again.'
    if (!error.response) return 'Cannot reach the care services. Check that the gateway and services are running.'
    return `Request failed (${error.response.status}). Please try again.`
  }
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.'
}
