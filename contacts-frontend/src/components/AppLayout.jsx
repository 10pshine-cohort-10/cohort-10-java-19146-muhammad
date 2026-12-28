import { Link, NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'

export default function AppLayout() {
  const { user } = useAuth()

  return (
    <div className="mx-auto max-w-5xl px-5 sm:px-10">
      <header className="flex items-center justify-between gap-4 border-b-2 border-ink py-4">
        <Link to="/contacts" className="rounded-sm font-display text-lg font-bold hover:text-accent active:text-accent-deep">
          Contacts
        </Link>
        <NavLink
          to="/profile"
          aria-label={`Your profile, ${user.firstName} ${user.lastName}`}
          className="flex h-11 min-w-0 items-center rounded-sm font-semibold underline-offset-4 hover:underline active:text-accent-deep aria-[current=page]:underline"
        >
          <span className="truncate">
            {user.firstName} {user.lastName}
          </span>
        </NavLink>
      </header>
      <main className="py-10">
        <Outlet />
      </main>
    </div>
  )
}
