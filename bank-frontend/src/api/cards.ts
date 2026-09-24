import type { BankCard, CardCreateRequest, PageResponse } from '../types/bank'
import { api } from './client'

export async function fetchYourCards(): Promise<BankCard[]> {
  const { data } = await api.get<PageResponse<BankCard>>('/public/cards/your', {
    params: { page: 0, size: 20 },
  })
  return data.data ?? []
}

export async function createCard(payload: CardCreateRequest): Promise<BankCard> {
  const { data } = await api.post<BankCard>('/public/cards', payload)
  return data
}
