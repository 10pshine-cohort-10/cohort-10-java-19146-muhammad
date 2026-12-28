import { useState } from 'react'
import { useAuth } from '../auth/useAuth'
import Button from '../components/Button'
import ChangePasswordModal from '../components/ChangePasswordModal'

function Detail({ label, value }) {
  return (
    <div className="grid gap-x-6 border-b border-rule py-3 sm:grid-cols-[10rem_minmax(0,1fr)]">
      <dt className="text-ink-soft">{label}</dt>
      <dd className="font-semibold wrap-anywhere">{value}</dd>
    </div>
  )
}

export default function ProfilePage() {
  const { user, logout } = useAuth()
  const [changingPassword, setChangingPassword] = useState(false)
  const [notice, setNotice] = useState('')

  return (
    <div className="max-w-2xl">
      <title>Your profile - Contacts</title>
      <h1 className="text-3xl sm:text-4xl">Your profile</h1>
      <dl className="mt-6 border-t-2 border-ink">
        <Detail label="First name" value={user.firstName} />
        <Detail label="Last name" value={user.lastName} />
        {user.email && <Detail label="Email" value={user.email} />}
        {user.phone && <Detail label="Phone" value={user.phone} />}
      </dl>
      <p role="status" className={notice ? 'border-b border-rule bg-paper-deep px-3 py-2' : ''}>
        {notice}
      </p>

      <div className="mt-6 flex flex-wrap gap-3">
        <Button
          onClick={() => {
            setNotice('')
            setChangingPassword(true)
          }}
        >
          Change password
        </Button>
        <Button variant="quiet" onClick={logout}>
          Log out
        </Button>
      </div>

      {changingPassword && (
        <ChangePasswordModal
          onChanged={() => {
            setChangingPassword(false)
            setNotice('Your password was changed.')
          }}
          onClose={() => setChangingPassword(false)}
        />
      )}
    </div>
  )
}
