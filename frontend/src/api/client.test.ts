import { afterEach, beforeEach, describe, expect, test, vi } from 'vitest'

import { ApiError, request } from './client'

const fetchMock = vi.fn()

describe('request', () => {
  beforeEach(() => {
    vi.stubEnv('VITE_BASE_URL', '/api')
    vi.stubGlobal('fetch', fetchMock)
    fetchMock.mockReset()
    document.cookie = 'XSRF-TOKEN=abc-123'
  })

  afterEach(() => {
    document.cookie = 'XSRF-TOKEN=; max-age=0'
  })

  test('sends the CSRF token on writes but not on reads', async () => {
    fetchMock.mockResolvedValue({ ok: true, status: 200, json: async () => ({}) })

    await request('/notes', { method: 'POST', body: { title: 'x' } })
    await request('/notes')

    expect(fetchMock.mock.calls[0][1].headers).toEqual({
      'Content-Type': 'application/json',
      'X-XSRF-TOKEN': 'abc-123',
    })
    expect(fetchMock.mock.calls[1][1].headers).toEqual({})
  })

  test('exposes client error messages but hides server ones', async () => {
    const json = async () => ({ success: false, message: 'detalle' })
    fetchMock.mockResolvedValueOnce({ ok: false, status: 400, json }).mockResolvedValueOnce({ ok: false, status: 500, json })

    await expect(request('/x')).rejects.toMatchObject({ status: 400, userMessage: 'detalle' })
    const serverError = await request('/x').catch((e: unknown) => e)
    expect(serverError).toBeInstanceOf(ApiError)
    expect((serverError as ApiError).userMessage).toBeUndefined()
  })
})
