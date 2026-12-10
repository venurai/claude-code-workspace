import { AxiosError } from 'axios'

/** Legacy text (ExceptionInterceptor), kept verbatim. Used when the server gives no usable message. */
export const UNEXPECTED_MESSAGE = 'Some error occur while processing'

/** New text, no legacy equivalent: shown when the API cannot be reached (no response, or timeout). */
export const NETWORK_MESSAGE = 'Cannot reach the server. Check your connection and try again.'

export class ApiError extends Error {
  readonly status: number | undefined

  constructor(message: string, status?: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

function hasMessage(data: unknown): data is { message: string } {
  return (
    typeof data === 'object' &&
    data !== null &&
    typeof (data as { message?: unknown }).message === 'string'
  )
}

/** Converts any thrown value into an ApiError. Server `{ message }` bodies are shown as-is. */
export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error

  if (error instanceof AxiosError) {
    if (!error.response) return new ApiError(NETWORK_MESSAGE)

    const { status, data } = error.response
    const message = hasMessage(data) && data.message ? data.message : UNEXPECTED_MESSAGE
    return new ApiError(message, status)
  }

  return new ApiError(UNEXPECTED_MESSAGE)
}

/** The user-facing message for any error. */
export function getErrorMessage(error: unknown): string {
  return toApiError(error).message
}
