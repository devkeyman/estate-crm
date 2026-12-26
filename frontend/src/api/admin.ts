import type {
  AdminSummary,
  ApiStatusReport,
  BatchJob,
  BatchJobDetail,
  LookupDetail,
  LookupFilter,
  LookupRow,
  PageResponse,
} from '@/types/ledger'
import { requestData } from './http'

export function getAdminSummary(): Promise<AdminSummary> {
  return requestData<AdminSummary>('/api/admin/summary')
}

export function listLookups(filter: LookupFilter = {}): Promise<PageResponse<LookupRow>> {
  return requestData<PageResponse<LookupRow>>('/api/admin/lookups', {
    query: {
      status: filter.status,
      source: filter.source,
      from: filter.from,
      to: filter.to,
      q: filter.q?.trim(),
      page: filter.page ?? 0,
      size: filter.size ?? 20,
    },
  })
}

export function getLookup(id: number): Promise<LookupDetail> {
  return requestData<LookupDetail>(`/api/admin/lookups/${id}`)
}

export function getApiStatus(hours = 24): Promise<ApiStatusReport> {
  return requestData<ApiStatusReport>('/api/admin/api-status', { query: { hours } })
}

/** 관리자 토큰 필요(계획서 7.9). 토큰이 없거나 다르면 FORBIDDEN(403). */
export function probeApiStatus(adminToken: string): Promise<ApiStatusReport> {
  return requestData<ApiStatusReport>('/api/admin/api-status/probe', {
    method: 'POST',
    adminToken,
  })
}

export function listBatches(page = 0, size = 20): Promise<PageResponse<BatchJob>> {
  return requestData<PageResponse<BatchJob>>('/api/admin/batches', { query: { page, size } })
}

export function getBatch(id: number): Promise<BatchJobDetail> {
  return requestData<BatchJobDetail>(`/api/admin/batches/${id}`)
}

/** 202 + BatchJob(QUEUED). 관리자 토큰 필요. */
export function runBatch(adminToken: string, jobType = 'PROPERTY_REVERIFY'): Promise<BatchJob> {
  return requestData<BatchJob>('/api/admin/batches', {
    method: 'POST',
    body: { job_type: jobType },
    adminToken,
  })
}
