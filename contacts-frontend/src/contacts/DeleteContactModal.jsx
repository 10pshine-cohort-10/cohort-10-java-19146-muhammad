import { api } from '../api/client'
import Button from '../components/Button'
import FormError from '../components/FormError'
import Modal, { ModalActions } from '../components/Modal'
import { useForm } from '../hooks/useForm'

export default function DeleteContactModal({ contact, onDeleted, onClose }) {
  const { formError, submitting, handleSubmit } = useForm({
    initialValues: {},
    validate: () => ({}),
    submit: async () => {
      try {
        await api(`/api/contacts/${contact.id}`, { method: 'DELETE' })
      } catch (error) {
        // already deleted in another tab, which is what the user wanted anyway
        if (error.status !== 404) throw error
      }
      onDeleted(contact)
    },
  })

  return (
    <Modal title={`Delete ${contact.firstName} ${contact.lastName}?`} busy={submitting} onClose={onClose}>
      <form onSubmit={handleSubmit}>
        <FormError message={formError} />
        <p>Their emails and phone numbers go too. You can't undo this.</p>
        <fieldset disabled={submitting}>
          <ModalActions>
            <Button variant="quiet" onClick={onClose}>
              Cancel
            </Button>
            <Button type="submit" variant="danger">
              {submitting ? 'Deleting…' : 'Delete'}
            </Button>
          </ModalActions>
        </fieldset>
      </form>
    </Modal>
  )
}
