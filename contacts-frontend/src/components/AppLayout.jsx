import { Link, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import Button from './Button'

export default function AppLayout() {
  const { user, logout } = useAuth()

  return (
    <div className="mx-auto max-w-5xl px-5 sm:px-10">
      <header className="flex items-center justify-between gap-4 border-b-2 border-ink py-4">
        <Link to="/contacts" className="rounded-sm font-display text-lg font-bold hover:text-accent active:text-accent-deep">
          Contacts
        </Link>
        <div className="flex min-w-0 items-center gap-4">
          <span className="truncate text-ink-soft">
            {user.firstName} {user.lastName}
          </span>
          <Button variant="quiet" onClick={logout}>
            Log out
          </Button>
        </div>
      </header>
      <main className="py-10">
        <Outlet />
      </main>
    </div>
  )
}
