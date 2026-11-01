import type { OfficeOption, PageResponse } from '../types/bank'
import { api } from './client'

export async function fetchOfficesByCity(
  city: string,
  page: number,
  signal?: AbortSignal,
): Promise<PageResponse<OfficeOption>> {
  const { data } = await api.get<PageResponse<OfficeOption>>('/public/offices', {
    params: { city, number: page },
    signal,
  })
  return data
}
