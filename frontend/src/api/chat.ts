import { apiClient } from './client'
import type { ChatRequest, ChatResponse, ConversationDetail } from '../types/api'

/**
 * POST /api/agent/chat — sends a message for the given profile.
 * When conversationId is omitted the backend creates a new conversation
 * and returns its id in the response. The generous timeout allows for
 * AI provider latency (tool rounds can take a while).
 */
export async function sendChatMessage(payload: ChatRequest): Promise<ChatResponse> {
  const response = await apiClient.post<ChatResponse>('/agent/chat', payload, { timeout: 180_000 })
  return response.data
}

/** GET /api/conversations/{id} — loads a conversation with its messages. */
export async function getConversation(conversationId: number): Promise<ConversationDetail> {
  const response = await apiClient.get<ConversationDetail>(`/conversations/${conversationId}`)
  return response.data
}
