import Button from '../components/Button'
import Modal, { ModalActions } from '../components/Modal'

const formatDate = (value) => new Date(value).toLocaleDateString(undefined, { dateStyle: 'medium' })

const linkClass =
  'rounded-sm wrap-anywhere text-accent underline underline-offset-2 hover:text-accent-deep active:text-ink'

function Entries({ title, entries }) {
  return (
    <section className="mt-5">
      <h3 className="font-semibold">{title}</h3>
      <dl className="mt-1 border-t border-rule">
        {entries.map(({ label, value, href }, index) => (
          // two entries can be exactly the same, so the index is the only safe key
          <div key={index} className="grid grid-cols-[minmax(0,1fr)_minmax(0,2fr)] gap-4 border-b border-rule py-2">
            <dt className="wrap-anywhere text-ink-soft">{label}</dt>
            <dd>
              <a href={href} className={linkClass}>
                {value}
              </a>
            </dd>
          </div>
        ))}
      </dl>
    </section>
  )
}

export default function ContactDetailsModal({ contact, onEdit, onClose }) {
  return (
    <Modal title={`${contact.firstName} ${contact.lastName}`} onClose={onClose}>
      {contact.title && <p className="-mt-4 wrap-anywhere text-ink-soft">{contact.title}</p>}
      <Entries
        title="Phone numbers"
        entries={contact.phones.map(({ label, phone }) => ({ label, value: phone, href: `tel:${phone}` }))}
      />
      <Entries
        title="Emails"
        entries={contact.emails.map(({ label, email }) => ({
          label,
          value: email,
          href: `mailto:${encodeURIComponent(email).replace('%40', '@')}`,
        }))}
      />
      <p className="mt-5 text-sm text-ink-soft">
        Added {formatDate(contact.createdAt)}, last changed {formatDate(contact.updatedAt)}
      </p>
      <ModalActions>
        <Button variant="quiet" onClick={onClose}>
          Close
        </Button>
        <Button onClick={() => onEdit(contact)}>Edit</Button>
      </ModalActions>
    </Modal>
  )
}
