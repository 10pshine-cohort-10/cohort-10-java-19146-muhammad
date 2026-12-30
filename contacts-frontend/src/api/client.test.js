import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api, clearToken, getToken, onTokenChangedElsewhere, onUnauthorized, saveToken } from './client'

const KEY = 'contacts.token'
const answer = (status, body) => new Response(body === undefined ? null : JSON.stringify(body), { status })

describe('token', () => {
  beforeEach(() => saveToken('mine'))

  it('does not leave an older login behind when the new one cannot be stored', () => {
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('full', 'QuotaExceededError')
    })
    saveToken('newer')
    expect(getToken()).toBe('newer')
    expect(localStorage.getItem(KEY)).toBeNull()
  })

  it('logout keeps the login another tab stored', () => {
    localStorage.setItem(KEY, 'other tab')
    clearToken()
    expect(getToken()).toBeNull()
    expect(localStorage.getItem(KEY)).toBe('other tab')
  })

  it('follows a login in another tab', () => {
    const handler = vi.fn()
    const stop = onTokenChangedElsewhere(handler)
    localStorage.setItem(KEY, 'other tab')
    window.dispatchEvent(new StorageEvent('storage', { key: 'something else' }))
    expect(handler).not.toHaveBeenCalled()
    window.dispatchEvent(new StorageEvent('storage', { key: KEY }))
    expect(handler).toHaveBeenCalledOnce()
    expect(getToken()).toBe('other tab')
    stop()
  })
})

describe('api', () => {
  beforeEach(() => saveToken('mine'))

  it('sends JSON with the token', async () => {
    const fetch = vi.spyOn(globalThis, 'fetch').mockResolvedValue(answer(200, { id: 1 }))
    await expect(api('/x', { method: 'POST', body: { a: 1 } })).resolves.toEqual({ id: 1 })
    expect(fetch.mock.calls[0][1]).toEqual({
      method: 'POST',
      headers: { Authorization: 'Bearer mine', 'Content-Type': 'application/json' },
      body: '{"a":1}',
    })
  })

  it('leaves the content type of an upload to the browser', async () => {
    const fetch = vi.spyOn(globalThis, 'fetch').mockResolvedValue(answer(200, {}))
    const body = new FormData()
    await api('/x', { method: 'POST', body })
    expect(fetch.mock.calls[0][1].body).toBe(body)
    expect(fetch.mock.calls[0][1].headers).not.toHaveProperty('Content-Type')
  })

  it('passes on the message and field errors of the backend', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(answer(400, { message: 'Nope', fieldErrors: { title: 'Too long' } }))
    await expect(api('/x')).rejects.toMatchObject({ message: 'Nope', status: 400, fieldErrors: { title: 'Too long' } })
  })

  it('has its own message when the server is down', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'))
    await expect(api('/x')).rejects.toMatchObject({ status: 0, message: expect.stringContaining("Can't reach the server") })
  })

  it('only a rejected current token ends the session', async () => {
    const handler = vi.fn()
    onUnauthorized(handler)
    const fetch = vi.spyOn(globalThis, 'fetch').mockImplementationOnce(async () => {
      saveToken('newer') // logged in again while the old request was on its way
      return answer(401, {})
    })
    await expect(api('/x')).rejects.toMatchObject({ status: 401 })
    expect(handler).not.toHaveBeenCalled()

    fetch.mockResolvedValueOnce(answer(401, {}))
    await expect(api('/x')).rejects.toMatchObject({ status: 401 })
    expect(handler).toHaveBeenCalledOnce()
    expect(getToken()).toBeNull()
    onUnauthorized(null)
  })
})
