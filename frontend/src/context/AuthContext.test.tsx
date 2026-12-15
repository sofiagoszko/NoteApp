import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import toast from 'react-hot-toast'
import { beforeEach, describe, expect, test, vi } from 'vitest'

import { request } from '../api/client'
import { AuthProvider } from './AuthContext'
import { useAuth } from './useAuth'

vi.mock('react-hot-toast', () => ({ default: { error: vi.fn(), success: vi.fn() } }))

const fetchMock = vi.fn()
const regularUser = { id: 1, nickname: 'natalia', email: 'natalia@mail.com', role: 'USER' as const }
const ok = (body: unknown) => ({ ok: true, status: 200, json: async () => body })
const fail = (status: number) => ({ ok: false, status, json: async () => ({ success: false }) })

function AuthConsumer() {
  const { user, loading, loginUser, logoutUser, isAdmin } = useAuth()
  return (
    <div>
      <span>Loading: {loading ? 'yes' : 'no'}</span>
      <span>User: {user?.nickname ?? 'none'}</span>
      <span>Admin: {isAdmin ? 'yes' : 'no'}</span>
      <button onClick={() => loginUser(regularUser)}>Login</button>
      <button onClick={() => logoutUser().catch(() => {})}>Logout</button>
      <button onClick={() => request('/notes').catch(() => {})}>Request</button>
    </div>
  )
}

async function renderAuthContext() {
  render(<AuthProvider><AuthConsumer /></AuthProvider>)
  await screen.findByText('Loading: no')
}

describe('AuthContext', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.stubEnv('VITE_BASE_URL', 'http://api.test')
    vi.stubGlobal('fetch', fetchMock)
    fetchMock.mockReset()
  })

  test('restores the session from the API', async () => {
    fetchMock.mockResolvedValueOnce(ok({ ...regularUser, nickname: 'admin', role: 'ADMIN' }))

    await renderAuthContext()

    expect(fetchMock).toHaveBeenCalledWith('http://api.test/users/me', expect.objectContaining({ method: 'GET' }))
    expect(screen.getByText('User: admin')).toBeInTheDocument()
    expect(screen.getByText('Admin: yes')).toBeInTheDocument()
  })

  test('starts without user when there is no session, without warning', async () => {
    fetchMock.mockResolvedValueOnce(fail(401))

    await renderAuthContext()

    expect(screen.getByText('User: none')).toBeInTheDocument()
    expect(toast.error).not.toHaveBeenCalled()
  })

  test('removes legacy credentials and never stores the session', async () => {
    localStorage.setItem('token', 'old-token')
    localStorage.setItem('user', 'json-corrupto')
    fetchMock.mockResolvedValueOnce(fail(401))

    await renderAuthContext()
    await userEvent.click(screen.getByRole('button', { name: 'Login' }))

    expect(screen.getByText('User: natalia')).toBeInTheDocument()
    expect(localStorage).toHaveLength(0)
  })

  test('logout clears the user only when the server confirms', async () => {
    fetchMock
      .mockResolvedValueOnce(ok(regularUser))
      .mockResolvedValueOnce(fail(500))
      .mockResolvedValueOnce({ ok: true, status: 204 })

    await renderAuthContext()
    await userEvent.click(screen.getByRole('button', { name: 'Logout' }))
    expect(screen.getByText('User: natalia')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Logout' }))
    expect(await screen.findByText('User: none')).toBeInTheDocument()
  })

  test('a 401 on any request ends the session', async () => {
    fetchMock.mockResolvedValueOnce(ok(regularUser)).mockResolvedValueOnce(fail(401))

    await renderAuthContext()
    await userEvent.click(screen.getByRole('button', { name: 'Request' }))

    await waitFor(() => expect(screen.getByText('User: none')).toBeInTheDocument())
    expect(toast.error).toHaveBeenCalledTimes(1)
  })
})
