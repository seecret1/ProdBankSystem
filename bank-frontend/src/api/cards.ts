import type { BankCard, CardCreateRequest, CardSecuritySettings, PageResponse } from '../types/bank'
import { api } from './client'

export async function fetchCard(id: string): Promise<BankCard> {
  const { data } = await api.get<BankCard>(`/public/cards/${encodeURIComponent(id)}`)
  return data
}

export async function fetchYourCards(): Promise<BankCard[]> {
  const cards: BankCard[] = []
  let page = 0
  let totalPages = 1
  do {
    const { data } = await api.get<PageResponse<BankCard>>('/public/cards/your', {
      params: { number: page, size: 20 },
    })
    cards.push(...(data.data ?? []))
    totalPages = data.totalPages
    page += 1
  } while (page < totalPages)
  return cards
}

export async function createCard(payload: CardCreateRequest): Promise<BankCard> {
  const { data } = await api.post<BankCard>('/public/cards', payload)
  return data
}

export async function fetchCardSecurity(cardId: string): Promise<CardSecuritySettings> {
  const { data } = await api.get<CardSecuritySettings>(`/public/cards/${encodeURIComponent(cardId)}/security`)
  return data
}

export async function setCardPin(cardId: string, newPin: string): Promise<CardSecuritySettings> {
  const { data } = await api.put<CardSecuritySettings>(`/public/cards/${encodeURIComponent(cardId)}/security/pin`, { newPin })
  return data
}

export async function removeCardPin(cardId: string): Promise<CardSecuritySettings> {
  const { data } = await api.delete<CardSecuritySettings>(`/public/cards/${encodeURIComponent(cardId)}/security/pin`)
  return data
}

export async function updateCardSecurity(
  cardId: string,
  settings: Pick<CardSecuritySettings, 'requirePinForPayment'>,
): Promise<CardSecuritySettings> {
  const { data } = await api.patch<CardSecuritySettings>(`/public/cards/${encodeURIComponent(cardId)}/security/settings`, settings)
  return data
}
