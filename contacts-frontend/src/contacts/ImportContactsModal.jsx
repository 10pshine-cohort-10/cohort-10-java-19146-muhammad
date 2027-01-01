import { useEffect, useRef, useState } from 'react'
import { api } from '../api/client'
import Button from '../components/Button'
import FormError from '../components/FormError'
import Modal, { ModalActions } from '../components/Modal'
import { useForm } from '../hooks/useForm'

const MAX_SIZE = 2 * 1024 * 1024 // same as the backend

function validate({ file }) {
  if (!file) return { file: 'Choose a file first' }
  if (file.size > MAX_SIZE) return { file: 'That file is too big, 2 MB is the limit' }
  return {}
}

const contactCount = (count) => `${count} ${count === 1 ? 'contact' : 'contacts'}`

export default function ImportContactsModal({ onImported, onClose }) {
  const [result, setResult] = useState(null)
  const { errors, formError, submitting, setValue, handleSubmit } = useForm({
    initialValues: { file: null },
    validate,
    submit: async ({ file }) => {
      const body = new FormData()
      body.append('file', file)
      const imported = await api('/api/contacts/import', { method: 'POST', body })
      setResult(imported)
      if (imported.imported > 0) onImported()
    },
  })

  return (
    <Modal title="Import contacts" busy={submitting} onClose={onClose}>
      {result ? (
        <ImportSummary result={result} onClose={onClose} />
      ) : (
        <form onSubmit={handleSubmit} noValidate>
          <p className="mb-4">
            Use a CSV file from this app or from Google Contacts. To make your own, start with an exported file and keep
            its first row.
          </p>
          <FormError message={formError} />
          <fieldset disabled={submitting} className="min-w-0">
            <label htmlFor="import-file" className="mb-1 block text-sm font-semibold">
              CSV file
            </label>
            <input
              id="import-file"
              type="file"
              name="file"
              accept=".csv,text/csv"
              required
              aria-invalid={Boolean(errors.file)}
              aria-describedby="import-file-message"
              onChange={(event) => setValue('file', event.target.files[0] ?? null)}
              className="w-full cursor-pointer rounded-sm border border-field-rule bg-paper file:mr-3 file:h-11 file:cursor-pointer file:border-r file:border-field-rule file:bg-paper-deep file:px-4 file:font-semibold hover:border-ink disabled:cursor-not-allowed disabled:opacity-55 aria-invalid:border-danger"
            />
            <p
              id="import-file-message"
              className={`mt-1 min-h-5 text-sm ${errors.file ? 'text-danger' : 'text-ink-soft'}`}
            >
              {errors.file ?? 'Up to 2000 contacts'}
            </p>
            <ModalActions>
              <Button variant="quiet" onClick={onClose}>
                Cancel
              </Button>
              <Button type="submit">{submitting ? 'Importing…' : 'Import'}</Button>
            </ModalActions>
          </fieldset>
        </form>
      )}
    </Modal>
  )
}

function ImportSummary({ result: { imported, duplicateRows, rejectedRows }, onClose }) {
  const headlineRef = useRef(null)

  // the form with the focused button is gone now
  useEffect(() => headlineRef.current.focus(), [])

  return (
    <>
      <p ref={headlineRef} tabIndex={-1} className="font-semibold">
        {imported === 0 ? 'No contacts were added.' : `${contactCount(imported)} added.`}
      </p>
      {duplicateRows.length > 0 && (
        <p className="mt-3 wrap-anywhere">
          {contactCount(duplicateRows.length)} skipped, you already have them ({duplicateRows.length === 1 ? 'row' : 'rows'}{' '}
          {duplicateRows.join(', ')}).
        </p>
      )}
      {rejectedRows.length > 0 && (
        <section className="mt-5">
          <h3 className="font-semibold">{contactCount(rejectedRows.length)} could not be added</h3>
          <p className="mt-1 text-ink-soft">Fix these rows in the file and import it again, nothing gets added twice.</p>
          <ul className="mt-3 border-t border-rule">
            {rejectedRows.map(({ row, reasons }) => (
              <li key={row} className="flex gap-4 border-b border-rule py-2">
                <span className="w-20 shrink-0 text-ink-soft">Row {row}</span>
                <span className="min-w-0 wrap-anywhere">{reasons.join('. ')}</span>
              </li>
            ))}
          </ul>
        </section>
      )}
      <ModalActions>
        <Button onClick={onClose}>Done</Button>
      </ModalActions>
    </>
  )
}
