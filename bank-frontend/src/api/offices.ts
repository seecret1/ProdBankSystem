import type { CityOption, OfficeOption, PageResponse } from '../types/bank'
import { api } from './client'

export async function searchCities(
  countryCode: string,
  query: string,
  signal?: AbortSignal,
): Promise<CityOption[]> {
  const { data } = await api.get<CityOption[]>('/public/offices/cities', {
    params: { countryCode, query },
    signal,
  })
  return data
}

export async function fetchOfficesByCity(
  countryCode: string,
  city: string,
  page: number,
  size = 6,
  signal?: AbortSignal,
): Promise<PageResponse<OfficeOption>> {
  const { data } = await api.get<PageResponse<OfficeOption>>('/public/offices', {
    params: { countryCode, city, number: page, size },
    signal,
  })
  return data
}
