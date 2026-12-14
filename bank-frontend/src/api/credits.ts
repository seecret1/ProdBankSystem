import type { CreditCreateRequest, CreditResponse } from '../types/bank'
import { api } from './client'

export async function createCredit(payload: CreditCreateRequest): Promise<CreditResponse> {
  const { data } = await api.post<CreditResponse>('/public/credits', payload)
  return data
}

export async function fetchCredits(): Promise<CreditResponse[]> {
  const { data } = await api.get<CreditResponse[]>('/public/credits')
  return data
}

export async function fetchCredit(id: string): Promise<CreditResponse> {
  const { data } = await api.get<CreditResponse>(`/public/credits/${encodeURIComponent(id)}`)
  return data
}
