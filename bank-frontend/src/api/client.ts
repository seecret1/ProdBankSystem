import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import type { JwtAuthenticationDto } from '../types/bank'

const TOKEN_KEY = 'prodbank.token'
const REFRESH_KEY = 'prodbank.refresh'

export const SESSION_EXPIRED_EVENT = 'prodbank:session-expired'
export const TOKENS_UPDATED_EVENT = 'prodbank:tokens-updated'

export const tokenStore = {
  getAccess: () => localStorage.getItem(TOKEN_KEY),
  getRefresh: () => localStorage.getItem(REFRESH_KEY),
  set: (token: string, refreshToken: string) => {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(REFRESH_KEY, refreshToken)
    window.dispatchEvent(new Event(TOKENS_UPDATED_EVENT))
  },
  clear: () => {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(REFRESH_KEY)
  },
}

export const api = axios.create({
  baseURL: '/api/v1',
  timeout: 12_000,
})

let refreshRequest: Promise<string> | null = null

api.interceptors.request.use((config) => {
  const token = tokenStore.getAccess()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

interface RetryableRequest extends InternalAxiosRequestConfig {
  _retry?: boolean
}

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const request = error.config as RetryableRequest | undefined
    const refreshToken = tokenStore.getRefresh()
    const isAuthRequest = request?.url?.includes('/auth/') ?? false

    if (error.response?.status === 401 && request && !request._retry && !isAuthRequest && refreshToken) {
      request._retry = true
      refreshRequest ??= axios
        .post<JwtAuthenticationDto>('/api/v1/auth/refresh', { refreshToken })
        .then(({ data }) => {
          tokenStore.set(data.token, data.refreshToken)
          return data.token
        })
        .finally(() => {
          refreshRequest = null
        })

      try {
        const token = await refreshRequest
        request.headers.Authorization = `Bearer ${token}`
        return api(request)
      } catch {
        tokenStore.clear()
        window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
      }
    }

    return Promise.reject(error)
  },
)

export function getApiErrorMessage(error: unknown, fallback: string): string {
  if (!axios.isAxiosError(error)) return fallback
  if (!error.response) {
    return `${fallback} Не удалось связаться с сервисом. Попробуйте позже.`
  }
  const data = error.response?.data
  if (typeof data === 'string' && data.trim()) return data
  if (data && typeof data === 'object') {
    const body = data as Record<string, unknown>
    const message = body.message ?? body.error
    if (typeof message === 'string' && message.trim()) return message
  }
  if (error.response.status === 503) {
    return `${fallback} Сервис временно недоступен. Попробуйте позже.`
  }
  return fallback
}
