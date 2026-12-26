const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'
const TOKEN_KEY = 'contacts.token'

let unauthorizedHandler = null

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const saveToken = (token) => localStorage.setItem(TOKEN_KEY, token)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

/** Called when the backend rejects our token, so the app can send the user back to login. */
export function onUnauthorized(handler) {
  unauthorizedHandler = handler
}

/** Mirrors the ApiError the backend sends. Status 0 means we never got a response. */
export class ApiError extends Error {
  constructor(message, status, fieldErrors = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

export async function api(path, { method = 'GET', body } = {}) {
  const token = getToken()
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`
  if (body) headers['Content-Type'] = 'application/json'

  let response
  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      headers,
      body: body && JSON.stringify(body),
    })
  } catch {
    throw new ApiError("Can't reach the server. Check your connection and try again.", 0)
  }

  // some responses have no body (204), and a proxy error may not be JSON
  const data = await response.json().catch(() => null)
  if (response.ok) return data

  // wrong login details are a 401 too, but then no token was sent.
  // comparing with the current token ignores late answers from an old session
  if (response.status === 401 && token && token === getToken()) {
    unauthorizedHandler?.()
  }
  throw new ApiError(
    data?.message ?? 'Something went wrong. Please try again later.',
    response.status,
    data?.fieldErrors,
  )
}
