import type {
  CardTransferRequest,
  InvoiceTransferRequest,
  PaymentRequest,
  PaymentResponse,
  PaymentSecuritySettings,
  PhoneTransferRequest,
} from '../types/bank'
import { api } from './client'

export async function createPayment(payload: PaymentRequest): Promise<PaymentResponse> {
  const { data } = await api.post<PaymentResponse>('/public/payments', payload)
  return data
}

export async function createInvoiceTransfer(payload: InvoiceTransferRequest): Promise<PaymentResponse> {
  const { data } = await api.post<PaymentResponse>('/public/payments/transfers/by-invoice', payload)
  return data
}

export async function createCardTransfer(payload: CardTransferRequest): Promise<PaymentResponse> {
  const { data } = await api.post<PaymentResponse>('/public/payments/transfers/by-card', payload)
  return data
}

export async function createPhoneTransfer(payload: PhoneTransferRequest): Promise<PaymentResponse> {
  const { data } = await api.post<PaymentResponse>('/public/payments/transfers/by-phone', payload)
  return data
}

export async function confirmPayment(paymentId: string, confirmationToken: string): Promise<PaymentResponse> {
  const { data } = await api.post<PaymentResponse>(`/public/payments/${encodeURIComponent(paymentId)}/confirm`, { confirmationToken })
  return data
}

export async function fetchPayment(paymentId: string): Promise<PaymentResponse> {
  const { data } = await api.get<PaymentResponse>(`/public/payments/${encodeURIComponent(paymentId)}`)
  return data
}

export async function fetchPaymentSecuritySettings(): Promise<PaymentSecuritySettings> {
  const { data } = await api.get<PaymentSecuritySettings>('/public/payments/security-settings')
  return data
}

export async function updatePaymentSecuritySettings(settings: PaymentSecuritySettings): Promise<PaymentSecuritySettings> {
  const { data } = await api.patch<PaymentSecuritySettings>('/public/payments/security-settings', settings)
  return data
}
