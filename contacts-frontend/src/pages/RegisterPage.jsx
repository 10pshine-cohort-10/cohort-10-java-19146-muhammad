import { Link } from 'react-router-dom'
import { identifierPayload, validateIdentifier } from '../auth/identifier'
import { useAuth } from '../auth/useAuth'
import { useAuthForm } from '../auth/useAuthForm'
import AuthLayout from '../components/AuthLayout'
import Button from '../components/Button'
import FormError from '../components/FormError'
import IdentifierField from '../components/IdentifierField'
import TextField from '../components/TextField'

function validateName(label, value) {
  if (!value.trim()) return `Enter your ${label}`
  if (value.length > 50) return 'Keep it under 50 characters'
}

function validatePassword(password) {
  if (!password.trim()) return 'Choose a password'
  if (password.length < 8) return 'Too short, use at least 8 characters'
  if (password.length > 128) return 'Too long, 128 characters is the limit'
}

// same rules as RegisterRequest in the backend. if you change one change the other also, i will forget
const validate = (values) => ({
  firstName: validateName('first name', values.firstName),
  lastName: validateName('last name', values.lastName),
  [values.identifierType]: validateIdentifier(values.identifierType, values[values.identifierType]),
  password: validatePassword(values.password),
})

export default function RegisterPage() {
  const { register } = useAuth()
  const { values, errors, formError, submitting, setValue, handleSubmit } = useAuthForm({
    initialValues: { firstName: '', lastName: '' },
    validate,
    submit: (form) =>
      register({
        firstName: form.firstName,
        lastName: form.lastName,
        password: form.password,
        ...identifierPayload(form.identifierType, form[form.identifierType]),
      }),
  })

  const firstName = values.firstName.trim()
  const lastName = values.lastName.trim()
  const letter = [...lastName.toUpperCase()][0]

  return (
    <AuthLayout
      title="Create your account"
      letter={letter}
      aside={
        // the new user's own directory entry, filled in while they type
        <div aria-hidden="true">
          <p className="min-h-48 font-display text-[12rem] leading-none font-bold">{letter}</p>
          <p className="mt-6 border-t-2 border-ink pt-4 font-display text-2xl font-semibold wrap-anywhere">
            {lastName || 'Last name'}, {firstName || 'First name'}
          </p>
          <p className="mt-1 min-h-6 wrap-anywhere text-ink-soft">{values[values.identifierType]}</p>
        </div>
      }
    >
      <title>Create account - Contacts</title>
      <form onSubmit={handleSubmit} noValidate>
        <FormError message={formError} />
        <fieldset disabled={submitting} className="min-w-0 space-y-3">
          <div className="grid gap-3 sm:grid-cols-2">
            <TextField
              required
              label="First name"
              name="firstName"
              autoComplete="given-name"
              value={values.firstName}
              error={errors.firstName}
              onChange={(value) => setValue('firstName', value)}
            />
            <TextField
              required
              label="Last name"
              name="lastName"
              autoComplete="family-name"
              value={values.lastName}
              error={errors.lastName}
              onChange={(value) => setValue('lastName', value)}
            />
          </div>
          <IdentifierField legend="Sign up with" values={values} errors={errors} onChange={setValue} />
          <TextField
            required
            label="Password"
            name="password"
            type="password"
            autoComplete="new-password"
            hint="At least 8 characters"
            value={values.password}
            error={errors.password}
            onChange={(value) => setValue('password', value)}
          />
          <Button type="submit" className="w-full">
            {submitting ? 'Creating account…' : 'Create account'}
          </Button>
        </fieldset>
      </form>
      <p className="mt-6 text-ink-soft">
        Already have an account?{' '}
        <Link to="/login" className="rounded-sm font-semibold whitespace-nowrap text-accent underline underline-offset-2 hover:text-accent-deep active:text-ink">
          Log in
        </Link>
      </p>
    </AuthLayout>
  )
}
