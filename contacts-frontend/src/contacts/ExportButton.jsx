import { useState } from 'react'
import { api } from '../api/client'
import Button from '../components/Button'

/** The download needs the login token, a plain link can't send that. */
async function downloadContacts() {
  const url = URL.createObjectURL(await api('/api/contacts/export', { responseType: 'blob' }))
  const link = document.createElement('a')
  link.href = url
  link.download = 'contacts.csv'
  link.click()
  // some browsers only start reading it after the click is done
  setTimeout(() => URL.revokeObjectURL(url), 10_000)
}

/** Calls onMessage with an error, or with an empty text when a new try starts. */
export default function ExportButton({ onMessage }) {
  const [exporting, setExporting] = useState(false)

  const handleClick = async () => {
    // not disabled while it runs, that would drop the keyboard focus
    if (exporting) return
    onMessage('')
    setExporting(true)
    try {
      await downloadContacts()
    } catch (error) {
      onMessage(`The export didn't work. ${error.message}`)
    }
    setExporting(false)
  }

  return (
    <Button variant="quiet" onClick={handleClick}>
      {exporting ? 'Exporting…' : 'Export'}
    </Button>
  )
}
