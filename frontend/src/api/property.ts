import type { PageResponse, Property, PropertyDetail, PropertyInput } from '@/types/ledger'
import { requestData, requestNoContent } from './http'

export interface PropertyListParams {
  page?: number
  size?: number
  keyword?: string
}

export function listProperties(params: PropertyListParams = {}): Promise<PageResponse<Property>> {
  return requestData<PageResponse<Property>>('/api/properties', {
    query: { page: params.page ?? 0, size: params.size ?? 20, keyword: params.keyword?.trim() },
  })
}

export function getProperty(id: number): Promise<PropertyDetail> {
  return requestData<PropertyDetail>(`/api/properties/${id}`)
}

export function createProperty(input: PropertyInput): Promise<Property> {
  return requestData<Property>('/api/properties', { method: 'POST', body: input })
}

export function updateProperty(id: number, input: PropertyInput): Promise<Property> {
  return requestData<Property>(`/api/properties/${id}`, { method: 'PUT', body: input })
}

export function deleteProperty(id: number): Promise<void> {
  return requestNoContent(`/api/properties/${id}`, { method: 'DELETE' })
}
