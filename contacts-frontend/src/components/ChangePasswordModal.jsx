import { useAuth } from '../auth/useAuth'
import { useForm } from '../hooks/useForm'
import { validateNewPassword } from '../validation'
import Button from './Button'
import FormError from './FormError'
import Modal, { ModalActions } from './Modal'
import TextField from './TextField'

const validate = (values) => ({
  currentPassword: values.currentPassword.trim() ? undefined : 'Enter your current password',
  newPassword: validateNewPassword(values.newPassword),
})

export default function ChangePasswordModal({ onChanged, onClose }) {
  const { changePassword } = useAuth()
  const { values, errors, formError, submitting, setValue, handleSubmit } = useForm({
    initialValues: { currentPassword: '', newPassword: '' },
    validate,
    submit: async (form) => {
      await changePassword(form)
      onChanged()
    },
  })

  return (
    <Modal title="Change password" busy={submitting} onClose={onClose}>
      <form onSubmit={handleSubmit} noValidate>
        <p className="mb-4 text-ink-soft">You'll be logged out on your other devices.</p>
        <FormError message={formError} />
        <fieldset disabled={submitting} className="min-w-0 space-y-3">
          <TextField
            required
            label="Current password"
            name="currentPassword"
            type="password"
            autoComplete="current-password"
            value={values.currentPassword}
            error={errors.currentPassword}
            onChange={(value) => setValue('currentPassword', value)}
          />
          <TextField
            required
            label="New password"
            name="newPassword"
            type="password"
            autoComplete="new-password"
            hint="At least 8 characters"
            value={values.newPassword}
            error={errors.newPassword}
            onChange={(value) => setValue('newPassword', value)}
          />
          <ModalActions>
            <Button variant="quiet" onClick={onClose}>
              Cancel
            </Button>
            <Button type="submit">{submitting ? 'Resetting…' : 'Reset'}</Button>
          </ModalActions>
        </fieldset>
      </form>
    </Modal>
  )
}
