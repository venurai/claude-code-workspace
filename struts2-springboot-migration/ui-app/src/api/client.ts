import axios from 'axios'
import { toApiError } from '../utils/errors'

// Shared HTTP client for the Spring Boot API. Base URL comes from VITE_API_BASE_URL.
// No auth yet: auth is deferred (see docs/progress.md).
export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  headers: { Accept: 'application/json' },
  timeout: 15_000,
})

// Every failed request rejects with an ApiError, so callers handle one error type.
apiClient.interceptors.response.use(
  (response) => response,
  (error: unknown) => Promise.reject(toApiError(error)),
)
