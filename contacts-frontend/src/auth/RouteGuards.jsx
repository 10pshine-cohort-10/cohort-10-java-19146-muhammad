import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from './useAuth'

export function ProtectedRoute() {
  const { user } = useAuth()
  return user ? <Outlet /> : <Navigate to="/login" replace />
}

/** Login and register make no sense when logged in. This is also what redirects after a successful login. */
export function GuestRoute() {
  const { user } = useAuth()
  return user ? <Navigate to="/contacts" replace /> : <Outlet />
}
