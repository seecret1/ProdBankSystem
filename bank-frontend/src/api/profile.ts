import type { CurrentUserResponse, IndividualProfileResponse, IndividualRequest } from '../types/bank'
import { api } from './client'

export async function completeIndividualProfile(payload: IndividualRequest): Promise<void> {
  await api.post('/public/individuals', payload)
}

export async function fetchIndividualProfile(): Promise<IndividualProfileResponse> {
  const { data } = await api.get<IndividualProfileResponse>('/public/individuals/me')
  return data
}

export async function fetchUnmaskedIndividualProfile(): Promise<IndividualProfileResponse> {
  const { data } = await api.get<IndividualProfileResponse>('/public/individuals/me/unmasked')
  return data
}

export async function updateIndividualProfile(payload: IndividualRequest): Promise<IndividualProfileResponse> {
  const { data } = await api.put<IndividualProfileResponse>('/public/individuals', payload)
  return data
}

export async function fetchCurrentUser(): Promise<CurrentUserResponse> {
  const { data } = await api.get<CurrentUserResponse>('/public/users/me')
  return data
}
