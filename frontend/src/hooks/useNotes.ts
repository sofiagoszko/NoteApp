import { useCallback, useEffect, useState } from "react"
import toast from "react-hot-toast"
import * as notesApi from "../api/notes"
import { ApiError } from "../api/client"
import type { Note } from "../types/Note"

interface LoadedNotes {
  /** Consulta a la que corresponden los datos: si no es la actual, todavía se está cargando. */
  key: string;
  notes: Note[];
  total: number;
  page: number;
  totalPages: number;
}

const EMPTY = { notes: [], total: 0, page: 0, totalPages: 0 };

function notifyError(error: unknown, fallback: string) {
  if (error instanceof ApiError && error.status === 401) return; // ya lo avisa AuthProvider
  toast.error(error instanceof ApiError ? error.userMessage ?? fallback : fallback);
}

export function useNotes(userId: number, active: boolean) {
  const [version, setVersion] = useState(0);
  const [loaded, setLoaded] = useState<LoadedNotes | null>(null);
  const [loadingMore, setLoadingMore] = useState(false);

  const key = `${userId}:${active}:${version}`;
  const current = loaded?.key === key ? loaded : null;
  const { notes, total, page, totalPages } = current ?? EMPTY;

  useEffect(() => {
    const controller = new AbortController();
    notesApi.fetchNotes(userId, active, 0, controller.signal)
      .then((res) => {
        if (controller.signal.aborted) return;
        setLoaded({ key, notes: res.content, total: res.totalElements, page: res.page, totalPages: res.totalPages });
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) return;
        setLoaded({ key, ...EMPTY });
        notifyError(error, "Error al cargar las notas");
      });
    return () => controller.abort();
  }, [userId, active, key]);

  const loadMore = async () => {
    setLoadingMore(true);
    try {
      const res = await notesApi.fetchNotes(userId, active, page + 1);
      setLoaded((prev) => {
        if (prev?.key !== key) return prev; // cambió la pestaña o se recargó mientras tanto
        const known = new Set(prev.notes.map((note) => note.id));
        return {
          key,
          notes: [...prev.notes, ...res.content.filter((note) => !known.has(note.id))],
          total: res.totalElements,
          page: res.page,
          totalPages: res.totalPages,
        };
      });
    } catch (error) {
      notifyError(error, "Error al cargar más notas");
    } finally {
      setLoadingMore(false);
    }
  };

  /** Ejecuta un cambio, avisa el resultado y recarga la lista. Devuelve si salió bien. */
  const mutate = useCallback(async (action: () => Promise<unknown>, success: string, failure: string) => {
    try {
      await action();
    } catch (error) {
      notifyError(error, failure);
      return false;
    }
    toast.success(success);
    setVersion((v) => v + 1);
    return true;
  }, []);

  return {
    notes,
    total,
    hasMore: page + 1 < totalPages,
    loading: current === null,
    loadingMore,
    loadMore,
    createNote: (title: string, content: string) =>
      mutate(() => notesApi.createNote(userId, title, content), "Nota creada", "Error al crear la nota"),
    updateNote: (note: Note, title: string, content: string) =>
      mutate(() => notesApi.updateNote(userId, note.id, title, content), "Nota actualizada", "Error al actualizar la nota"),
    toggleNote: (note: Note) =>
      mutate(() => notesApi.toggleNote(userId, note.id), note.active ? "Nota archivada" : "Nota restaurada", "Error al cambiar el estado"),
    deleteNote: (note: Note) =>
      mutate(() => notesApi.deleteNote(userId, note.id), "Nota eliminada", "Error al eliminar la nota"),
  };
}
