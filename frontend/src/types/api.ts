/**
 * TypeScript types matching the backend response DTOs (records in
 * com.smartinvest.dto and classes in com.smartinvest.ai.dto).
 * Field names are exactly the JSON property names returned by the APIs.
 */

export interface Opportunity {
  id: number
  code: string
  name: string
  description: string
  unitPrice: number
  unitsLeft: number
  expectedReturnPercent: string
  riskLevel: string
  lockInMonths: number
  exitConditions: string
  status: string
  createdAt: string
  updatedAt: string
}

export interface CompareOpportunitiesRequest {
  codes: string[]
}

export interface CompareOpportunitiesResponse {
  opportunities: Opportunity[]
}

export interface CreateInvestorProfileRequest {
  name: string
  email: string
  riskTolerance: string
  investmentHorizon: string
}

export interface InvestorProfile {
  id: number
  name: string
  email: string
  riskTolerance: string
  investmentHorizon: string
  createdAt: string
  updatedAt: string
}

export interface ApiErrorResponse {
  timestamp: string
  status: number
  error: string
  message: string
  path: string
}

export interface ChatRequest {
  message: string
  profileId: number
  conversationId?: number | null
}

export interface ChatResponse {
  response: string
  conversationId: number
  messageId: number
}

export interface ConversationMessage {
  id: number
  senderType: string
  content: string
  createdAt: string
}

export interface ConversationDetail {
  id: number
  title: string | null
  status: string | null
  createdAt: string
  updatedAt: string
  messages: ConversationMessage[]
}

/** Local chat message shape used only inside the chat view. */
export interface ChatMessage {
  key: number
  sender: 'user' | 'assistant'
  content: string
  createdAt?: string
}
