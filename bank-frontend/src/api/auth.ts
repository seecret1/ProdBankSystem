import type {
  JwtAuthenticationDto,
  SignInByEmailRequest,
  SignInByUsernameRequest,
  SignUpRequest,
} from '../types/bank'
import { api, tokenStore } from './client'

export async function signInByEmail(payload: SignInByEmailRequest): Promise<JwtAuthenticationDto> {
  const { data } = await api.post<JwtAuthenticationDto>('/auth/sign-in/email', payload)
  tokenStore.set(data.token, data.refreshToken)
  return data
}

export async function signInByUsername(payload: SignInByUsernameRequest): Promise<JwtAuthenticationDto> {
  const { data } = await api.post<JwtAuthenticationDto>('/auth/sign-in/username', payload)
  tokenStore.set(data.token, data.refreshToken)
  return data
}

export async function signUp(payload: SignUpRequest): Promise<JwtAuthenticationDto> {
  const { data } = await api.post<JwtAuthenticationDto>('/auth/sign-up', payload)
  tokenStore.set(data.token, data.refreshToken)
  return data
}

export async function signOut(): Promise<void> {
  const refreshToken = tokenStore.getRefresh()
  try {
    if (refreshToken) {
      await api.post('/auth/sign-out', { refreshToken })
    }
  } finally {
    tokenStore.clear()
  }
}
