import { useState } from 'react'

const commonValues = { identifierType: 'email', email: '', phone: '', password: '' }

/** State and submit handling shared by the login and register forms. */
export function useAuthForm({ initialValues, validate, submit }) {
  const [values, setValues] = useState({ ...commonValues, ...initialValues })
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  const setValue = (name, value) => {
    setValues((current) => ({ ...current, [name]: value }))
    setErrors((current) => ({ ...current, [name]: undefined }))
    setFormError(null)
  }

  /** Shows the errors and focuses the first bad field. False if none of them belongs to a field on the form. */
  const showErrors = (form, found) => {
    setErrors(found)
    const firstInvalid = [...form.elements].find((element) => found[element.name])
    firstInvalid?.focus()
    return Boolean(firstInvalid)
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    const form = event.currentTarget
    setFormError(null)
    if (showErrors(form, validate(values))) return

    setSubmitting(true)
    try {
      // on success the user is set and GuestRoute takes over, nothing left to do here
      await submit(values)
    } catch (error) {
      if (!showErrors(form, error.fieldErrors ?? {})) setFormError(error.message)
    }
    setSubmitting(false)
  }

  return { values, errors, formError, submitting, setValue, handleSubmit }
}
