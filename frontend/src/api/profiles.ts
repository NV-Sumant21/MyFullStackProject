import { apiClient } from './client'
import type { CreateInvestorProfileRequest, InvestorProfile } from '../types/api'

/** POST /api/profiles — creates an investor profile (HTTP 201). */
export async function createInvestorProfile(payload: CreateInvestorProfileRequest): Promise<InvestorProfile> {
  const response = await apiClient.post<InvestorProfile>('/profiles', payload)
  return response.data
}
