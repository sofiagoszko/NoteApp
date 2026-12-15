import { render } from '@testing-library/react'
import type { ReactNode } from 'react'
import { vi } from 'vitest'

import { AuthContext, type AuthContextType } from '../context/useAuth'
import type { User } from '../types/User'

export const testUser: User = { id: 1, nickname: 'natalia', email: 'natalia@mail.com', role: 'USER' }

/** Renderiza con una sesión ya resuelta, sin pasar por la API. */
export function renderWithAuth(ui: ReactNode, auth: Partial<AuthContextType> = {}) {
  const value: AuthContextType = {
    user: testUser,
    loading: false,
    isAdmin: false,
    loginUser: vi.fn(),
    logoutUser: vi.fn(),
    ...auth,
  }
  return render(<AuthContext.Provider value={value}>{ui}</AuthContext.Provider>)
}
