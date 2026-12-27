import { useState } from 'react'
import { flushSync } from 'react-dom'

/** State, errors and submit handling for all forms. Errors are matched to the inputs by their name. */
export function useForm({ initialValues, validate, submit }) {
  const [values, setValues] = useState(initialValues)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  /** Pass errorPrefix when only a part of the value changed, like "emails[1].email". */
  const setValue = (name, value, errorPrefix = name) => {
    setValues((current) => ({ ...current, [name]: value }))
    setErrors((current) =>
      Object.fromEntries(Object.entries(current).filter(([key]) => !key.startsWith(errorPrefix))),
    )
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
      await submit(values)
      setSubmitting(false)
    } catch (error) {
      // the fields are disabled while sending and can't be focused, so enable them first
      flushSync(() => setSubmitting(false))
      if (showErrors(form, error.fieldErrors ?? {})) return
      setFormError(error.message)
      form.querySelector('[type=submit]').focus()
    }
  }

  return { values, errors, formError, submitting, setValue, handleSubmit }
}
