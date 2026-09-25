import type { IndividualRequest } from '../types/bank'
import { api } from './client'

export async function completeIndividualProfile(payload: IndividualRequest): Promise<void> {
  await api.post('/public/individuals', payload)
}
