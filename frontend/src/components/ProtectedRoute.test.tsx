import { screen } from '@testing-library/react'
import { describe, expect, test } from 'vitest'
import { MemoryRouter, Route, Routes } from 'react-router-dom'

import ProtectedRoute from './ProtectedRoute'
import type { AuthContextType } from '../context/useAuth'
import { renderWithAuth } from '../test/render'

const renderRoute = (auth: Partial<AuthContextType>) =>
  renderWithAuth(
    <MemoryRouter initialEntries={['/notes']}>
      <Routes>
        <Route path="/notes" element={<ProtectedRoute><h1>Protected content</h1></ProtectedRoute>} />
        <Route path="/login" element={<h1>Login page</h1>} />
      </Routes>
    </MemoryRouter>,
    auth,
  )

describe('ProtectedRoute', () => {
  test('renders children when user is authenticated', () => {
    renderRoute({})

    expect(screen.getByRole('heading', { name: 'Protected content' })).toBeInTheDocument()
  })

  test('redirects unauthenticated users to login', () => {
    renderRoute({ user: null })

    expect(screen.getByRole('heading', { name: 'Login page' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Protected content' })).not.toBeInTheDocument()
  })

  test('waits for the session check instead of redirecting', () => {
    renderRoute({ user: null, loading: true })

    expect(screen.getByRole('status')).toBeInTheDocument()
    expect(screen.queryByRole('heading')).not.toBeInTheDocument()
  })
})
