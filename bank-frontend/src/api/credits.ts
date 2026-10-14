import type { CreditCreateRequest, CreditResponse } from '../types/bank'
import { api } from './client'

export async function createCredit(payload: CreditCreateRequest): Promise<CreditResponse> {
  const { data } = await api.post<CreditResponse>('/public/credits', payload)
  return data
}
