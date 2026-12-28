import { Link } from 'react-router-dom'
import { ApiError } from '../api/client'
import { identifierPayload, validateIdentifier } from '../auth/identifier'
import { useAuth } from '../auth/useAuth'
import AuthLayout from '../components/AuthLayout'
import Button from '../components/Button'
import FormError from '../components/FormError'
import IdentifierField from '../components/IdentifierField'
import TextField from '../components/TextField'
import { useForm } from '../hooks/useForm'

const validate = (values) => ({
  [values.identifierType]: validateIdentifier(values.identifierType, values[values.identifierType]),
  password: values.password.trim() ? undefined : 'Enter your password',
})

export default function LoginPage() {
  const { login } = useAuth()
  const { values, errors, formError, submitting, setValue, handleSubmit } = useForm({
    initialValues: { identifierType: 'email', email: '', phone: '', password: '' },
    validate,
    submit: async (form) => {
      const usesEmail = form.identifierType === 'email'
      try {
        await login({ ...identifierPayload(form.identifierType, form[form.identifierType]), password: form.password })
      } catch (error) {
        if (error.status !== 401) throw error
        throw new ApiError(`Wrong ${usesEmail ? 'email' : 'phone number'} or password`, 401)
      }
    },
  })

  return (
    <AuthLayout
      title="Log in"
      aside={
        <p className="max-w-sm font-display text-3xl leading-snug font-semibold">
          For when you know the name but not the number.
        </p>
      }
    >
      <title>Log in - Contacts</title>
      <form onSubmit={handleSubmit} noValidate>
        <FormError message={formError} />
        <fieldset disabled={submitting} className="min-w-0 space-y-3">
          <IdentifierField legend="Log in with" values={values} errors={errors} onChange={setValue} />
          <TextField
            required
            label="Password"
            name="password"
            type="password"
            autoComplete="current-password"
            value={values.password}
            error={errors.password}
            onChange={(value) => setValue('password', value)}
          />
          <Button type="submit" className="w-full">
            {submitting ? 'Logging in…' : 'Log in'}
          </Button>
        </fieldset>
      </form>
      <p className="mt-6 text-ink-soft">
        No account yet?{' '}
        <Link to="/register" className="rounded-sm font-semibold whitespace-nowrap text-accent underline underline-offset-2 hover:text-accent-deep active:text-ink">
          Create one
        </Link>
      </p>
    </AuthLayout>
  )
}
