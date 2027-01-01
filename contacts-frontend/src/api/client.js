const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'
const TOKEN_KEY = 'contacts.token'

let unauthorizedHandler = null

function readStoredToken() {
  try {
    return localStorage.getItem(TOKEN_KEY)
  } catch {
    return null
  }
}

// Each tab uses its own copy, so requests always match the user shown on the page.
// localStorage only keeps it for the next visit. If the browser blocks it, login still works until a refresh.
let currentToken = readStoredToken()

export const getToken = () => currentToken

export function saveToken(token) {
  currentToken = token
  try {
    localStorage.setItem(TOKEN_KEY, token)
  } catch {
    // storage is blocked or full, the copy above is enough for now.
    // but an older token must not stay behind, or the next visit opens that account
    try {
      localStorage.removeItem(TOKEN_KEY)
    } catch {
      // blocked completely, nothing more we can do
    }
  }
}

export function clearToken() {
  const oldToken = currentToken
  currentToken = null
  try {
    // another tab may have logged in as someone else already, leave that one alone
    if (localStorage.getItem(TOKEN_KEY) === oldToken) localStorage.removeItem(TOKEN_KEY)
  } catch {
    // storage is blocked, so nothing was saved there
  }
}

/** Calls the handler after another tab logged in or out. Returns a function that stops listening. */
export function onTokenChangedElsewhere(handler) {
  const listener = (event) => {
    // key is null when the whole storage was cleared
    if (event.key !== TOKEN_KEY && event.key !== null) return
    const token = readStoredToken()
    if (token === currentToken) return
    currentToken = token
    handler()
  }
  window.addEventListener('storage', listener)
  return () => window.removeEventListener('storage', listener)
}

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

/** The body is sent as JSON, or as it is when it's a FormData. */
export async function api(path, { method = 'GET', body, responseType = 'json' } = {}) {
  const token = getToken()
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`
  const isUpload = body instanceof FormData
  // the browser sets the type of an upload itself
  if (body && !isUpload) headers['Content-Type'] = 'application/json'

  let response
  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      headers,
      body: isUpload ? body : body && JSON.stringify(body),
    })
  } catch {
    throw new ApiError("Can't reach the server. Check your connection and try again.", 0)
  }

  if (response.ok && responseType === 'blob') return response.blob()

  // some responses have no body (204), and a proxy error may not be JSON
  const data = await response.json().catch(() => null)
  if (response.ok) return data

  // wrong login details are a 401 too, but then no token was sent.
  // comparing with the current token ignores late answers from an old session
  if (response.status === 401 && token && token === getToken()) {
    // only this tab forgets it. Removing it from storage looks like a logout to the other tabs,
    // and one of them may be waiting for the new token after a password change
    currentToken = null
    unauthorizedHandler?.()
  }
  throw new ApiError(
    data?.message ?? 'Something went wrong. Please try again later.',
    response.status,
    data?.fieldErrors,
  )
}
