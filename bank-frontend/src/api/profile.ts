import type { CurrentUserResponse, IndividualRequest } from '../types/bank'
import { api } from './client'

export async function completeIndividualProfile(payload: IndividualRequest): Promise<void> {
  await api.post('/public/individuals', payload)
}

export async function fetchCurrentUser(): Promise<CurrentUserResponse> {
  const { data } = await api.get<CurrentUserResponse>('/public/users/me')
  return data
}
