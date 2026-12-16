import type { Note, Page } from "../types/Note"
import { request } from "./client"

const notesPath = (userId: number) => `/notes/users/${userId}/notes`;

export const fetchNotes = (userId: number, active: boolean, page: number, signal?: AbortSignal) =>
  request<Page<Note>>(`/notes/users/${userId}/active?active=${active}&page=${page}`, { signal });

export const createNote = (userId: number, title: string, content: string) =>
  request<Note>(notesPath(userId), { method: "POST", body: { title, content } });

export const updateNote = (userId: number, noteId: number, title: string, content: string) =>
  request<unknown>(`${notesPath(userId)}/${noteId}`, { method: "PUT", body: { title, content } });

export const toggleNote = (userId: number, noteId: number) =>
  request<unknown>(`${notesPath(userId)}/${noteId}/toggle-active`, { method: "PATCH" });

export const deleteNote = (userId: number, noteId: number) =>
  request<unknown>(`${notesPath(userId)}/${noteId}`, { method: "DELETE" });
