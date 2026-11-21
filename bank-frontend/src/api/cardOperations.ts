import { api } from './client'
import type { CardType } from '../types/bank'

export interface Invoice {
  id: string; invoiceNumber: string; currency: string; balance: number
  productType: CardType; status: 'ACTIVE' | 'BLOCKED' | 'FREEZE'
  availableAmount?: number; creditLimit?: number; availableCredit?: number; usedAmount?: number
  spendingLimit?: number; freeLimit?: number
}
export interface CardActionRequest {
  traceId: string; status: 'PENDING' | 'SUCCESS' | 'ERROR' | 'REJECTED'; message?: string
}
export interface InvoiceHistory {
  operations: { id: string; operationType: string; direction: 'INCOME' | 'EXPENSE'; amount: number; fullAmount: number; commissionAmount: number; createdAt: string; isActive: boolean }[]
  invoiceActions: { id: string; action: string; previousStatus: string; createdAt: string }[]
  cardActions: { id: string; action: string; status: string; dateExpiry: string | null; message: string | null }[]
  hasNext: boolean
}
export async function fetchInvoice(id: string, type: CardType) {
  return (await api.get<Invoice>(`/public/invoices/${encodeURIComponent(id)}`, { params: { type } })).data
}
export async function restrictInvoice(id: string, type: CardType, action: 'block' | 'freeze') {
  return (await api.patch<Invoice>(`/invoices/${encodeURIComponent(id)}/${action}`, null, { params: { type } })).data
}
export async function restoreInvoice(id: string, type: CardType, action: 'unblock' | 'unfreeze') {
  return (await api.patch<Invoice>(`/invoices/${encodeURIComponent(id)}/${action}`, null, { params: { type } })).data
}
export async function extendCard(id: string, key: string) {
  return (await api.patch<CardActionRequest>(`/public/cards/${encodeURIComponent(id)}/extend`, null, { headers: { 'Idempotency-Key': key } })).data
}
export async function fetchCardAction(id: string) {
  return (await api.get<CardActionRequest>(`/public/cards/actions/${encodeURIComponent(id)}`)).data
}
export async function fetchInvoiceHistory(id: string, type: CardType, page: number) {
  return (await api.get<InvoiceHistory>(`/public/invoices/${encodeURIComponent(id)}/history`, { params: { type, page } })).data
}
