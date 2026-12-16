import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import toast from 'react-hot-toast'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, test, vi } from 'vitest'

import { renderWithAuth } from '../test/render'
import NotesPage from './Notes'

vi.mock('react-hot-toast', () => ({
  default: {
    error: vi.fn(),
    success: vi.fn(),
  },
}))

const fetchMock = vi.fn()

const page = (content: unknown[], extra = {}) => ({
  ok: true,
  status: 200,
  json: async () => ({ content, page: 0, size: 12, totalElements: content.length, totalPages: 1, ...extra }),
})

const renderNotes = () => renderWithAuth(<MemoryRouter><NotesPage /></MemoryRouter>)

const titleInput = () => screen.getByPlaceholderText('Dale un nombre a tu nota...')
const contentInput = () => screen.getByPlaceholderText('Escribí tu nota acá...')

describe('NotesPage', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.stubEnv('VITE_BASE_URL', 'http://api.test')
    vi.stubGlobal('fetch', fetchMock)
    fetchMock.mockReset()
  })

  test('loads and renders active notes', async () => {
    fetchMock.mockResolvedValueOnce(page([
        {
          id: 10,
          title: 'Comprar pan',
          content: 'Pasar por la panadería',
          active: true,
          createdAt: '2026-09-01T10:00:00',
          updatedAt: null,
        },
      ]))

    renderNotes()

    expect(await screen.findByText('Comprar pan')).toBeInTheDocument()
    expect(screen.getByText('Pasar por la panadería')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith('http://api.test/notes/users/1/active?active=true&page=0', expect.objectContaining({ method: 'GET', headers: {} }))
  })

  test('renders empty active state when there are no notes', async () => {
    fetchMock.mockResolvedValueOnce(page([]))

    renderNotes()

    expect(await screen.findByText('No tenés notas activas')).toBeInTheDocument()
    expect(screen.getByText('Creá tu primera nota para empezar.')).toBeInTheDocument()
  })

  test('shows error when notes cannot be loaded', async () => {
    fetchMock.mockResolvedValueOnce({
      ok: false,
      status: 500,
      json: async () => [],
    })

    renderNotes()

    await waitFor(() => expect(toast.error).toHaveBeenCalledWith('Error al cargar las notas'))
  })

  test('creates a note and reloads the list', async () => {
    const user = userEvent.setup()
    fetchMock
      .mockResolvedValueOnce(page([]))
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => ({}),
      })
      .mockResolvedValueOnce(page([
          {
            id: 11,
            title: 'Nueva idea',
            content: 'Contenido de prueba',
            active: true,
            createdAt: '2026-09-02T10:00:00',
            updatedAt: null,
          },
        ]))

    renderNotes()

    await screen.findByText('No tenés notas activas')
    await user.click(screen.getByRole('button', { name: /nueva nota/i }))
    await user.type(titleInput(), 'Nueva idea')
    await user.type(contentInput(), 'Contenido de prueba')
    await user.click(screen.getByRole('button', { name: /crear nota/i }))

    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(3))
    expect(fetchMock).toHaveBeenNthCalledWith(2, 'http://api.test/notes/users/1/notes', expect.objectContaining({
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: 'Nueva idea', content: 'Contenido de prueba' }),
    }))
    expect(await screen.findByText('Nueva idea')).toBeInTheDocument()
    expect(toast.success).toHaveBeenCalledWith('Nota creada')
  })

  test('archives a note and reloads the list', async () => {
    const user = userEvent.setup()
    fetchMock
      .mockResolvedValueOnce(page([
          {
            id: 10,
            title: 'Comprar pan',
            content: 'Pasar por la panadería',
            active: true,
            createdAt: '2026-09-01T10:00:00',
            updatedAt: null,
          },
        ]))
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => ({}),
      })
      .mockResolvedValueOnce(page([]))

    renderNotes()

    await screen.findByText('Comprar pan')
    await user.click(screen.getByTitle('Archivar'))

    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(3))
    expect(fetchMock).toHaveBeenNthCalledWith(2, 'http://api.test/notes/users/1/notes/10/toggle-active', expect.objectContaining({ method: 'PATCH' }))
    expect(toast.success).toHaveBeenCalledWith('Nota archivada')
  })

  test('edits a note and reloads the list', async () => {
    const user = userEvent.setup()
    fetchMock
      .mockResolvedValueOnce(page([
          {
            id: 10,
            title: 'Comprar pan',
            content: 'Pasar por la panadería',
            active: true,
            createdAt: '2026-09-01T10:00:00',
            updatedAt: null,
          },
        ]))
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => ({}),
      })
      .mockResolvedValueOnce(page([]))

    renderNotes()

    await screen.findByText('Comprar pan')
    await user.click(screen.getByTitle('Editar'))
    await user.clear(titleInput())
    await user.type(titleInput(), 'Comprar leche')
    await user.clear(contentInput())
    await user.type(contentInput(), 'Pasar por el mercado')
    await user.click(screen.getByRole('button', { name: /guardar cambios/i }))

    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(3))
    expect(fetchMock).toHaveBeenNthCalledWith(2, 'http://api.test/notes/users/1/notes/10', expect.objectContaining({
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: 'Comprar leche', content: 'Pasar por el mercado' }),
    }))
    expect(toast.success).toHaveBeenCalledWith('Nota actualizada')
  })

  test('deletes a note after confirmation and reloads the list', async () => {
    const user = userEvent.setup()
    fetchMock
      .mockResolvedValueOnce(page([
          {
            id: 10,
            title: 'Comprar pan',
            content: 'Pasar por la panadería',
            active: true,
            createdAt: '2026-09-01T10:00:00',
            updatedAt: null,
          },
        ]))
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => ({}),
      })
      .mockResolvedValueOnce(page([]))

    renderNotes()

    await screen.findByText('Comprar pan')
    await user.click(screen.getByTitle('Eliminar'))
    const dialog = screen.getByText('¿Eliminar nota?').closest('div')!
    await user.click(within(dialog).getByRole('button', { name: 'Eliminar' }))

    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(3))
    expect(fetchMock).toHaveBeenNthCalledWith(2, 'http://api.test/notes/users/1/notes/10', expect.objectContaining({ method: 'DELETE' }))
    expect(toast.success).toHaveBeenCalledWith('Nota eliminada')
  })

  const note = (id: number, title: string) => ({
    id, title, content: 'Contenido', active: true, createdAt: '2026-09-01T10:00:00', updatedAt: null,
  })

  test('loads more notes and shows the server total', async () => {
    const user = userEvent.setup()
    fetchMock
      .mockResolvedValueOnce(page([note(2, 'Segunda')], { totalElements: 2, totalPages: 2 }))
      .mockResolvedValueOnce(page([note(1, 'Primera')], { page: 1, totalElements: 2, totalPages: 2 }))

    renderNotes()

    expect(await screen.findByText('2 notas activas')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Cargar más' }))

    expect(await screen.findByText('Primera')).toBeInTheDocument()
    expect(screen.getByText('Segunda')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Cargar más' })).not.toBeInTheDocument()
  })

  test('ignores a late response from the previous tab', async () => {
    const user = userEvent.setup()
    let resolveActive: (value: unknown) => void = () => {}
    fetchMock
      .mockReturnValueOnce(new Promise((resolve) => { resolveActive = resolve }))
      .mockResolvedValueOnce(page([note(5, 'Archivada vieja')]))

    renderNotes()
    await user.click(screen.getByRole('button', { name: 'Archivadas' }))
    await screen.findByText('Archivada vieja')
    resolveActive(page([note(6, 'Activa tardía')]))
    await new Promise((resolve) => setTimeout(resolve, 0))

    expect(screen.queryByText('Activa tardía')).not.toBeInTheDocument()
  })

  test('the editor opens empty after creating a note', async () => {
    const user = userEvent.setup()
    fetchMock
      .mockResolvedValueOnce(page([]))
      .mockResolvedValueOnce({ ok: true, status: 201, json: async () => ({}) })
      .mockResolvedValueOnce(page([note(1, 'Primera')]))

    renderNotes()
    await screen.findByText('No tenés notas activas')
    await user.click(screen.getByRole('button', { name: /nueva nota/i }))
    await user.type(titleInput(), 'Primera')
    await user.type(contentInput(), 'Contenido')
    await user.click(screen.getByRole('button', { name: /crear nota/i }))
    await screen.findByText('1 nota activa')
    await user.click(screen.getByRole('button', { name: /nueva nota/i }))

    expect(titleInput()).toHaveValue('')
    expect(contentInput()).toHaveValue('')
  })
})
