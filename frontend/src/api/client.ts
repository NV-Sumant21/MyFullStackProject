import axios from 'axios'
import type { ApiErrorResponse } from '../types/api'

const baseURL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api'

/**
 * Shared Axios instance for all backend calls.
 * The base URL comes from VITE_API_BASE_URL (see .env.example);
 * the chat service overrides the timeout per request because AI
 * responses can take longer than ordinary requests.
 */
export const apiClient = axios.create({
  baseURL,
  timeout: 30_000,
  headers: {
    'Content-Type': 'application/json',
  },
})

/**
 * Turns an unknown caught error into a user-friendly message.
 * Backend errors use ApiErrorResponse { status, error, message, path }.
 */
export function getErrorMessage(error: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (axios.isAxiosError<ApiErrorResponse>(error)) {
    const serverMessage = error.response?.data?.message
    if (typeof serverMessage === 'string' && serverMessage.trim() !== '') {
      return serverMessage
    }
    if (error.response) {
      return `Request failed with status ${error.response.status}. Please try again.`
    }
    return 'Unable to reach the server. Please check that the backend is running and try again.'
  }
  if (error instanceof Error) {
    return error.message
  }
  return fallback
}
