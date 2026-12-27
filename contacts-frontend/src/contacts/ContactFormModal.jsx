import { api } from '../api/client'
import Button from '../components/Button'
import FormError from '../components/FormError'
import Modal, { ModalActions } from '../components/Modal'
import TextField from '../components/TextField'
import { useForm } from '../hooks/useForm'
import { cleanPhone, isEmail, isPhone } from '../validation'
import EntryFields from './EntryFields'

// rows need a key that survives removing one in the middle, the index doesn't
let lastKey = 0
const newRow = (label, value = '') => ({ key: ++lastKey, label, value })

const toValues = (contact) => ({
  firstName: contact?.firstName ?? '',
  lastName: contact?.lastName ?? '',
  title: contact?.title ?? '',
  phones: contact ? contact.phones.map(({ label, phone }) => newRow(label, phone)) : [newRow('Mobile')],
  emails: contact ? contact.emails.map(({ label, email }) => newRow(label, email)) : [newRow('Personal')],
})

const toRequest = (values) => ({
  firstName: values.firstName,
  lastName: values.lastName,
  title: values.title,
  phones: values.phones.map(({ label, value }) => ({ label, phone: cleanPhone(value) })),
  emails: values.emails.map(({ label, value }) => ({ label, email: value.trim() })),
})

/** Only the obvious mistakes. Length limits are checked by the backend and end up on the same fields. */
function validate(values) {
  const errors = {}
  if (!values.firstName.trim()) errors.firstName = 'Enter a first name'
  if (!values.lastName.trim()) errors.lastName = 'Enter a last name'

  values.phones.forEach(({ label, value }, index) => {
    if (!label.trim()) errors[`phones[${index}].label`] = 'Add a label'
    if (!value.trim()) errors[`phones[${index}].phone`] = 'Enter a phone number'
    else if (!isPhone(value)) errors[`phones[${index}].phone`] = 'A phone number has 7 to 15 digits'
  })
  values.emails.forEach(({ label, value }, index) => {
    if (!label.trim()) errors[`emails[${index}].label`] = 'Add a label'
    if (!value.trim()) errors[`emails[${index}].email`] = 'Enter an email'
    else if (!isEmail(value)) errors[`emails[${index}].email`] = "That email doesn't look right"
  })
  return errors
}

/** Used for both create and edit. Without a contact it starts empty. */
export default function ContactFormModal({ contact, onSaved, onClose }) {
  const { values, errors, formError, submitting, setValue, handleSubmit } = useForm({
    initialValues: () => toValues(contact),
    validate,
    submit: async (form) => {
      const path = contact ? `/api/contacts/${contact.id}` : '/api/contacts'
      onSaved(await api(path, { method: contact ? 'PUT' : 'POST', body: toRequest(form) }))
    },
  })

  const textField = (name, label, props) => (
    <TextField
      label={label}
      name={name}
      autoComplete="off"
      value={values[name]}
      error={errors[name]}
      onChange={(value) => setValue(name, value)}
      {...props}
    />
  )

  return (
    <Modal title={contact ? 'Edit contact' : 'New contact'} busy={submitting} onClose={onClose}>
      <form onSubmit={handleSubmit} noValidate>
        <fieldset disabled={submitting} className="min-w-0">
          <div className="grid gap-x-3 sm:grid-cols-2">
            {textField('firstName', 'First name', { required: true })}
            {textField('lastName', 'Last name', { required: true })}
          </div>
          {textField('title', 'Title (optional)')}

          <EntryFields
            legend="Phone numbers"
            list="phones"
            field="phone"
            fieldLabel="Number"
            inputType="tel"
            addLabel="Add a number"
            suggestions={['Mobile', 'Home', 'Work']}
            rows={values.phones}
            errors={errors}
            createRow={() => newRow('Work')}
            onChange={setValue}
          />
          <EntryFields
            legend="Emails"
            list="emails"
            field="email"
            fieldLabel="Email"
            inputType="email"
            addLabel="Add an email"
            suggestions={['Personal', 'Work']}
            rows={values.emails}
            errors={errors}
            createRow={() => newRow('Work')}
            onChange={setValue}
          />

          <FormError message={formError} />
          <ModalActions>
            <Button variant="quiet" onClick={onClose}>
              Cancel
            </Button>
            <Button type="submit">{submitting ? 'Saving…' : 'Save'}</Button>
          </ModalActions>
        </fieldset>
      </form>
    </Modal>
  )
}
