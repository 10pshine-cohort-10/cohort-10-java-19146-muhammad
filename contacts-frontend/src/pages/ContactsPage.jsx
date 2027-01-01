import { useEffect, useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import Button from '../components/Button'
import ContactDetailsModal from '../contacts/ContactDetailsModal'
import ContactFormModal from '../contacts/ContactFormModal'
import ContactList from '../contacts/ContactList'
import DeleteContactModal from '../contacts/DeleteContactModal'
import ExportButton from '../contacts/ExportButton'
import ImportContactsModal from '../contacts/ImportContactsModal'
import { useContacts } from '../contacts/useContacts'

export default function ContactsPage() {
  const [searchText, setSearchText] = useState('')
  const { data, error, loading, search, setPage, reload } = useContacts(searchText)
  // { type: 'create' | 'view' | 'edit' | 'delete' | 'import', contact }, only one can be open
  const [modal, setModal] = useState(null)
  const [notice, setNotice] = useState('')
  const headingRef = useRef(null)
  const savedRef = useRef(false)

  // after an edit the contact may not match the search anymore. then its Edit button is gone, and the focus with it
  useEffect(() => {
    if (savedRef.current && document.activeElement === document.body) headingRef.current.focus()
    savedRef.current = false
  }, [data])

  const open = (type) => (contact) => {
    setNotice('')
    setModal({ type, contact })
  }
  const close = () => setModal(null)

  const handleSaved = (saved) => {
    setNotice(`${saved.firstName} ${saved.lastName} was saved.`)
    savedRef.current = true
    close()
    reload()
  }

  const handleDeleted = (deleted) => {
    setNotice(`${deleted.firstName} ${deleted.lastName} was deleted.`)
    // the row and its button go away, so the focus needs another place
    flushSync(close)
    headingRef.current.focus()
    reload()
  }

  const goToPage = (page) => {
    setNotice('')
    setPage(page)
    headingRef.current.focus()
  }

  const total = data?.page.totalElements

  return (
    <>
      <title>Contacts</title>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <h1 ref={headingRef} tabIndex={-1} className="text-3xl sm:text-4xl">
          Contacts
        </h1>
        <Button onClick={() => open('create')()}>Add contact</Button>
      </div>

      <div className="mt-6 flex flex-wrap items-end justify-between gap-4 border-b-2 border-ink pb-4">
        <div className="w-full max-w-md">
          <label htmlFor="contact-search" className="mb-1 block text-sm font-semibold">
            Search by name
          </label>
          <input
            id="contact-search"
            type="search"
            maxLength={101}
            autoComplete="off"
            value={searchText}
            onChange={(event) => {
              setNotice('')
              setSearchText(event.target.value)
            }}
            className="h-11 w-full rounded-sm border border-field-rule bg-paper px-3 hover:border-ink"
          />
        </div>
        <div className="flex gap-2">
          <Button variant="quiet" onClick={() => open('import')()}>
            Import
          </Button>
          <ExportButton onMessage={setNotice} />
        </div>
      </div>

      <p role="status" className={notice ? 'border-b border-rule bg-paper-deep px-3 py-2 wrap-anywhere' : ''}>
        {notice}
      </p>

      {!data && !error && <p className="py-6 text-ink-soft">Loading contacts…</p>}

      {error && (
        <div className="space-y-4 py-6">
          <p role="alert">{error.message}</p>
          <Button onClick={reload}>{loading ? 'Trying…' : 'Try again'}</Button>
        </div>
      )}

      {data && (
        <div aria-busy={loading} className={loading ? 'opacity-60' : ''}>
          {total > 0 && (
            <ContactList
              contacts={data.content}
              onView={open('view')}
              onEdit={open('edit')}
              onDelete={open('delete')}
            />
          )}
          {total === 0 && search && !loading && (
            <div className="space-y-4 py-6">
              <p className="wrap-anywhere">Nobody called “{search}” in your contacts.</p>
              <Button variant="quiet" onClick={() => setSearchText('')}>
                Clear search
              </Button>
            </div>
          )}
          {total === 0 && !search && !loading && (
            <p className="py-6 text-ink-soft">You haven't saved anyone yet. Use "Add contact" to start, or import a CSV file.</p>
          )}
        </div>
      )}

      {total > 0 && (
        <div className="flex flex-wrap items-center justify-between gap-4 py-5">
          <p className="text-ink-soft">
            {total} {total === 1 ? 'contact' : 'contacts'}
          </p>
          {data.page.totalPages > 1 && (
            <nav aria-label="Pages" className="flex items-center gap-3">
              <Button
                variant="quiet"
                disabled={loading || data.page.number === 0}
                onClick={() => goToPage(data.page.number - 1)}
              >
                Previous
              </Button>
              <span className="whitespace-nowrap">
                {data.page.number + 1} of {data.page.totalPages}
              </span>
              <Button
                variant="quiet"
                disabled={loading || data.page.number + 1 >= data.page.totalPages}
                onClick={() => goToPage(data.page.number + 1)}
              >
                Next
              </Button>
            </nav>
          )}
        </div>
      )}

      {modal?.type === 'view' && (
        <ContactDetailsModal contact={modal.contact} onEdit={open('edit')} onClose={close} />
      )}
      {modal?.type === 'create' && <ContactFormModal onSaved={handleSaved} onClose={close} />}
      {modal?.type === 'import' && <ImportContactsModal onImported={reload} onClose={close} />}
      {modal?.type === 'edit' && (
        <ContactFormModal contact={modal.contact} onSaved={handleSaved} onClose={close} />
      )}
      {modal?.type === 'delete' && (
        <DeleteContactModal contact={modal.contact} onDeleted={handleDeleted} onClose={close} />
      )}
    </>
  )
}
