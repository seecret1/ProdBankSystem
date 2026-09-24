import type { BankCard } from '../types/bank'
import { api } from './client'

interface PageResponse<T> {
  content: T[]
}

export async function fetchYourCards(): Promise<BankCard[]> {
  const { data } = await api.get<PageResponse<BankCard>>('/public/cards/your', {
    params: { page: 0, size: 20 },
  })
  return data.content ?? []
}
