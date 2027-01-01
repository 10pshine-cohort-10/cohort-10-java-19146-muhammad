import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, expect, it, vi } from 'vitest'
import { clearToken } from './api/client'
import App from './App'

const sana = { id: 1, firstName: 'Sana', lastName: 'Khalid', email: 'sana@example.test', phone: null }
const ali = {
  id: 7,
  firstName: 'Ali',
  lastName: 'Malik',
  title: null,
  phones: [{ label: 'Mobile', phone: '+923001234567' }],
  emails: [{ label: 'Work', email: 'ali@example.test' }],
  createdAt: '2026-01-01T00:00:00Z',
  updatedAt: '2026-01-01T00:00:00Z',
}

let routes
let user

const json = (status, body) => new Response(body === undefined ? null : JSON.stringify(body), { status })
const page = (content) => json(200, { content, page: { number: 0, size: 20, totalElements: content.length, totalPages: 1 } })
const callsTo = (key) => fetch.mock.calls.filter(([url, options]) => `${options.method} ${new URL(url).pathname}` === key)

beforeEach(async () => {
  clearToken()
  user = userEvent.setup()
  routes = {
    'POST /api/auth/login': () => json(200, { token: 'first', user: sana }),
    'GET /api/users/me': () => json(200, sana),
    'GET /api/contacts': () => page([ali]),
  }
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (url, options) =>
    routes[`${options.method} ${new URL(url).pathname}`](options),
  )

  window.history.replaceState(null, '', '/login')
  render(<App />)
  await user.type(screen.getByLabelText('Email address'), 'sana@example.test')
  await user.type(screen.getByLabelText('Password'), 'password-1')
  await user.click(screen.getByRole('button', { name: 'Log in' }))
  await screen.findByRole('button', { name: 'Edit Ali Malik' })
})

it('shows mistakes in the contact form without calling the backend', async () => {
  await user.click(screen.getByRole('button', { name: 'Add contact' }))
  await user.type(screen.getByLabelText('Number'), '123')
  await user.click(screen.getByRole('button', { name: 'Save' }))

  expect(screen.getByLabelText('First name')).toHaveFocus()
  expect(screen.getByText('A phone number has 7 to 15 digits')).toBeInTheDocument()
  expect(callsTo('POST /api/contacts')).toHaveLength(0)
})

it('puts a backend error on its field, then saves', async () => {
  routes['PUT /api/contacts/7'] = () => json(400, { message: 'Validation failed', fieldErrors: { title: 'Too long' } })
  await user.click(screen.getByRole('button', { name: 'Edit Ali Malik' }))
  await user.clear(screen.getByLabelText('Number'))
  await user.type(screen.getByLabelText('Number'), '+92 (300) 765-4321')
  await user.click(screen.getByRole('button', { name: 'Save' }))
  expect(await screen.findByText('Too long')).toBeInTheDocument()
  expect(screen.getByLabelText('Title (optional)')).toHaveFocus()

  routes['PUT /api/contacts/7'] = () => json(200, ali)
  await user.click(screen.getByRole('button', { name: 'Save' }))
  expect(await screen.findByText('Ali Malik was saved.')).toBeInTheDocument()
  expect(JSON.parse(callsTo('PUT /api/contacts/7')[1][1].body).phones).toEqual([
    { label: 'Mobile', phone: '+923007654321' },
  ])
})

it('asks before deleting', async () => {
  routes['DELETE /api/contacts/7'] = () => new Response(null, { status: 204 })
  await user.click(screen.getByRole('button', { name: 'Delete Ali Malik' }))
  expect(callsTo('DELETE /api/contacts/7')).toHaveLength(0)

  routes['GET /api/contacts'] = () => page([])
  await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Delete' }))
  expect(await screen.findByText('Ali Malik was deleted.')).toBeInTheDocument()
  expect(await screen.findByText(/You haven't saved anyone yet/)).toBeInTheDocument()
})

it('stays logged in with the new token after a password change', async () => {
  routes['PUT /api/users/me/password'] = () => json(200, { token: 'second', user: sana })
  await user.click(screen.getByRole('link', { name: 'Your profile, Sana Khalid' }))
  await user.click(screen.getByRole('button', { name: 'Change password' }))
  await user.type(screen.getByLabelText('Current password'), 'password-1')
  await user.type(screen.getByLabelText('New password'), 'password-2')
  await user.click(screen.getByRole('button', { name: 'Reset' }))

  expect(await screen.findByText('Your password was changed.')).toBeInTheDocument()
  expect(localStorage.getItem('contacts.token')).toBe('second')
})

it('closes an open form at once when another tab switches the account', async () => {
  await user.click(screen.getByRole('button', { name: 'Add contact' }))
  localStorage.setItem('contacts.token', 'someone else')
  act(() => {
    window.dispatchEvent(new StorageEvent('storage', { key: 'contacts.token' }))
  })
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  expect(await screen.findByRole('button', { name: 'Add contact' })).toBeInTheDocument()
})

it('goes back to login when the backend rejects the token', async () => {
  routes['GET /api/contacts'] = () => json(401, { message: 'You need to log in' })
  await user.type(screen.getByLabelText('Search by name'), 'x')
  expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
})

it('imports a file and lists the rows that did not work', async () => {
  routes['POST /api/contacts/import'] = () =>
    json(200, { imported: 1, duplicateRows: [3, 5], rejectedRows: [{ row: 4, reasons: ['Email is not valid'] }] })
  await user.click(screen.getByRole('button', { name: 'Import' }))
  const dialog = within(screen.getByRole('dialog'))
  await user.click(dialog.getByRole('button', { name: 'Import' }))
  expect(dialog.getByText('Choose a file first')).toBeInTheDocument()

  const file = new File(['First Name'], 'contacts.csv', { type: 'text/csv' })
  await user.upload(dialog.getByLabelText('CSV file'), file)
  await user.click(dialog.getByRole('button', { name: 'Import' }))

  expect(await dialog.findByText('1 contact added.')).toHaveFocus()
  expect(dialog.getByText('2 contacts skipped, you already have them (rows 3, 5).')).toBeInTheDocument()
  expect(dialog.getByText('Row 4')).toBeInTheDocument()
  expect(dialog.getByText('Email is not valid')).toBeInTheDocument()
  expect(callsTo('POST /api/contacts/import')[0][1].body.get('file').name).toBe('contacts.csv')
  await waitFor(() => expect(callsTo('GET /api/contacts')).toHaveLength(2))
})

it('does not upload a file that is too big', async () => {
  await user.click(screen.getByRole('button', { name: 'Import' }))
  const dialog = within(screen.getByRole('dialog'))
  await user.upload(dialog.getByLabelText('CSV file'), new File([new Uint8Array(2 * 1024 * 1024 + 1)], 'big.csv'))
  await user.click(dialog.getByRole('button', { name: 'Import' }))
  expect(dialog.getByText('That file is too big, 2 MB is the limit')).toBeInTheDocument()
})

it('downloads the export, and says so when it fails', async () => {
  URL.createObjectURL = vi.fn(() => 'blob:x')
  URL.revokeObjectURL = vi.fn()
  const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
  routes['GET /api/contacts/export'] = () => new Response('First Name', { status: 200 })
  await user.click(screen.getByRole('button', { name: 'Export' }))
  await waitFor(() => expect(click).toHaveBeenCalledOnce())

  routes['GET /api/contacts/export'] = () => json(500, { message: 'Something went wrong.' })
  await user.click(await screen.findByRole('button', { name: 'Export' }))
  expect(await screen.findByText("The export didn't work. Something went wrong.")).toBeInTheDocument()
})

it('shows all details of a contact', async () => {
  await user.click(screen.getByRole('button', { name: 'Ali Malik' }))
  const dialog = within(screen.getByRole('dialog'))
  expect(dialog.getByRole('link', { name: '+923001234567' })).toHaveAttribute('href', 'tel:+923001234567')
  expect(dialog.getByRole('link', { name: 'ali@example.test' })).toHaveAttribute('href', 'mailto:ali@example.test')
  await user.click(dialog.getByRole('button', { name: 'Edit' }))
  expect(screen.getByLabelText('First name')).toHaveValue('Ali')
})

it('registers with a phone number after logging out', async () => {
  routes['POST /api/auth/logout'] = () => new Response(null, { status: 204 })
  routes['POST /api/auth/register'] = () => json(409, { message: 'An account with this phone number already exists' })
  await user.click(screen.getByRole('link', { name: 'Your profile, Sana Khalid' }))
  await user.click(screen.getByRole('button', { name: 'Log out' }))
  expect(localStorage.getItem('contacts.token')).toBeNull()
  expect(callsTo('POST /api/auth/logout')[0][1].headers.Authorization).toBe('Bearer first')

  await user.click(screen.getByRole('link', { name: 'Create one' }))
  await user.type(screen.getByLabelText('First name'), 'New')
  await user.type(screen.getByLabelText('Last name'), 'User')
  await user.click(screen.getByLabelText('Phone'))
  await user.type(screen.getByLabelText('Phone number'), '+92 300 7654321')
  await user.type(screen.getByLabelText('Password'), 'short')
  await user.click(screen.getByRole('button', { name: 'Create account' }))
  expect(screen.getByText('Too short, use at least 8 characters')).toBeInTheDocument()

  await user.type(screen.getByLabelText('Password'), '-but-longer')
  await user.click(screen.getByRole('button', { name: 'Create account' }))
  expect(await screen.findByRole('alert')).toHaveTextContent('An account with this phone number already exists')
  expect(JSON.parse(callsTo('POST /api/auth/register')[0][1].body)).toEqual({
    firstName: 'New',
    lastName: 'User',
    phone: '+923007654321',
    password: 'short-but-longer',
  })
})
