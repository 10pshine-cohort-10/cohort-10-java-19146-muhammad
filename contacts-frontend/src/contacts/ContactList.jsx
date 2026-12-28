import Button from '../components/Button'

const firstLetter = (contact) => [...contact.firstName.toUpperCase()][0]

export default function ContactList({ contacts, onView, onEdit, onDelete }) {
  return (
    <ul>
      {contacts.map((contact, index) => {
        const name = `${contact.firstName} ${contact.lastName}`
        const letter = firstLetter(contact)
        const startsLetter = index === 0 || letter !== firstLetter(contacts[index - 1])

        return (
          <li key={contact.id} className="flex gap-3 border-b border-rule py-3 sm:gap-6">
            {/* like in a phone book, the letter only stands next to its first name */}
            <span aria-hidden="true" className="w-6 shrink-0 pt-2 font-display text-xl leading-7 font-bold text-accent">
              {startsLetter && letter}
            </span>
            <div className="flex min-w-0 flex-1 flex-col gap-x-6 gap-y-1 sm:flex-row sm:items-center">
              <div className="min-w-0 flex-1">
                <button
                  type="button"
                  onClick={() => onView(contact)}
                  className="min-h-11 max-w-full cursor-pointer rounded-sm text-left font-semibold wrap-anywhere underline-offset-4 hover:underline active:text-accent-deep"
                >
                  {name}
                </button>
                {contact.title && <p className="-mt-2 wrap-anywhere text-ink-soft">{contact.title}</p>}
              </div>
              <div className="min-w-0 flex-1 text-ink-soft">
                <p>{contact.phones[0]?.phone}</p>
                <p className="truncate">{contact.emails[0]?.email}</p>
              </div>
              <div className="flex shrink-0 gap-2 pt-1 sm:pt-0">
                <Button variant="quiet" aria-label={`Edit ${name}`} onClick={() => onEdit(contact)}>
                  Edit
                </Button>
                <Button variant="quiet" aria-label={`Delete ${name}`} onClick={() => onDelete(contact)}>
                  Delete
                </Button>
              </div>
            </div>
          </li>
        )
      })}
    </ul>
  )
}
