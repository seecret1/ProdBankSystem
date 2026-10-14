import type { PaymentRequest, PaymentResponse } from '../types/bank'
import { api } from './client'

export async function createPayment(payload: PaymentRequest): Promise<PaymentResponse> {
  const { data } = await api.post<PaymentResponse>('/public/payments', payload)
  return data
}
