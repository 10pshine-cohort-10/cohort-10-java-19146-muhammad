import { useEffect, useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import { api, clearToken, getToken, onTokenChangedElsewhere, onUnauthorized, saveToken } from '../api/client'
import Button from '../components/Button'
import { AuthContext } from './useAuth'

export default function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  // with a saved token we first have to ask the backend who it belongs to
  const [tokenToRestore, setTokenToRestore] = useState(getToken)
  const [restoreError, setRestoreError] = useState(null)
  // goes up with every login, register, password change and logout, so a slow old answer can be ignored
  const attempt = useRef(0)

  const logout = () => {
    attempt.current++
    // not waiting for the answer: this browser forgets the token either way, even when the server is down
    api('/api/auth/logout', { method: 'POST' }).catch(() => {})
    clearToken()
    setUser(null)
  }

  useEffect(() => {
    onUnauthorized(() => setUser(null))
    return () => onUnauthorized(null)
  }, [])

  // keep this tab on the same account as the others
  useEffect(
    () =>
      onTokenChangedElsewhere(() => {
        attempt.current++
        // right now and not on the next render: an open form still belongs to the old account,
        // and submitting it would already use the new token
        flushSync(() => {
          setUser(null)
          setRestoreError(null)
          setTokenToRestore(getToken())
        })
      }),
    [],
  )

  useEffect(() => {
    if (!tokenToRestore) return
    let ignore = false

    api('/api/users/me')
      .then((profile) => {
        if (!ignore) setUser(profile)
      })
      .catch((error) => {
        // a 401 is already handled by onUnauthorized
        if (!ignore && error.status !== 401) setRestoreError(error.message)
      })
      .finally(() => {
        if (!ignore) setTokenToRestore(null)
      })

    return () => {
      ignore = true
    }
  }, [tokenToRestore])

  const authenticate = async (path, details, method = 'POST') => {
    const current = ++attempt.current
    const { token, user: profile } = await api(path, { method, body: details })
    if (current !== attempt.current) return
    saveToken(token)
    setUser(profile)
  }

  const login = (details) => authenticate('/api/auth/login', details)
  const register = (details) => authenticate('/api/auth/register', details)

  // the backend logs out every device, and sends a new token for this one
  const changePassword = (details) => authenticate('/api/users/me/password', details, 'PUT')

  const retry = () => {
    setRestoreError(null)
    setTokenToRestore(getToken())
  }

  if (tokenToRestore) {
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

  return <AuthContext value={{ user, login, register, changePassword, logout }}>{children}</AuthContext>
}
