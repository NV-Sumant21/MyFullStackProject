import { apiClient } from './client'
import type {
  CompareOpportunitiesRequest,
  CompareOpportunitiesResponse,
  Opportunity,
} from '../types/api'

/** GET /api/opportunities — lists all active opportunities. */
export async function listOpportunities(): Promise<Opportunity[]> {
  const response = await apiClient.get<Opportunity[]>('/opportunities')
  return response.data
}

/** GET /api/opportunities/{code} — fetches one opportunity by its code. */
export async function getOpportunity(code: string): Promise<Opportunity> {
  const response = await apiClient.get<Opportunity>(`/opportunities/${encodeURIComponent(code)}`)
  return response.data
}

/** POST /api/opportunities/compare — compares 2 to 5 opportunities by code. */
export async function compareOpportunities(codes: string[]): Promise<Opportunity[]> {
  const payload: CompareOpportunitiesRequest = { codes }
  const response = await apiClient.post<CompareOpportunitiesResponse>('/opportunities/compare', payload)
  return response.data.opportunities
}
