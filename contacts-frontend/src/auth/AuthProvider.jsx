import { useEffect, useState } from 'react'
import { api, clearToken, getToken, onUnauthorized, saveToken } from '../api/client'
import Button from '../components/Button'
import { AuthContext } from './useAuth'

export default function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  // with a saved token we first have to ask the backend who it belongs to
  const [restoring, setRestoring] = useState(() => getToken() !== null)
  const [restoreError, setRestoreError] = useState(null)

  const logout = () => {
    clearToken()
    setUser(null)
  }

  useEffect(() => {
    onUnauthorized(() => {
      clearToken()
      setUser(null)
    })
    return () => onUnauthorized(null)
  }, [])

  useEffect(() => {
    if (!restoring) return
    let ignore = false

    api('/api/users/me')
      .then((profile) => {
        if (!ignore) setUser(profile)
      })
      .catch((error) => {
        if (ignore || error.status === 401) return
        // the account is gone but the token is still valid
        if (error.status === 404) clearToken()
        else setRestoreError(error.message)
      })
      .finally(() => {
        if (!ignore) setRestoring(false)
      })

    return () => {
      ignore = true
    }
  }, [restoring])

  const startSession = ({ token, user: profile }) => {
    saveToken(token)
    setUser(profile)
  }

  const login = async (details) =>
    startSession(await api('/api/auth/login', { method: 'POST', body: details }))

  const register = async (details) =>
    startSession(await api('/api/auth/register', { method: 'POST', body: details }))

  const retry = () => {
    setRestoreError(null)
    setRestoring(true)
  }

  if (restoring) {
    return <p role="status" className="p-6 text-ink-soft">Loading…</p>
  }

  // don't log the user out just because the server is down
  if (restoreError) {
    return (
      <main className="max-w-md space-y-4 p-6">
        <h1 className="text-2xl">We couldn't load your account</h1>
        <p role="alert">{restoreError}</p>
        <Button onClick={retry}>Try again</Button>
      </main>
    )
  }

  return <AuthContext value={{ user, login, register, logout }}>{children}</AuthContext>
}
