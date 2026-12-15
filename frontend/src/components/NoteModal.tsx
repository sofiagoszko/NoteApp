import { useId, useState } from "react"
import { X } from "lucide-react"
import { NOTE_CONTENT_MAX, NOTE_TITLE_MAX } from "../constants"
import type { Note } from "../types/Note"
import { fieldClass } from "./fieldClass"

interface Props {
  onClose: () => void;
  onSave: (title: string, content: string) => Promise<void>;
  noteToEdit: Note | null;
}

export default function NoteModal({ onClose, onSave, noteToEdit }: Props) {
  const [title, setTitle] = useState(noteToEdit?.title ?? "");
  const [content, setContent] = useState(noteToEdit?.content ?? "");
  const [loading, setLoading] = useState(false);
  const titleId = useId();
  const contentId = useId();

  const handleSubmit = async (e:  React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (!title.trim() || !content.trim()) return;
    setLoading(true);
    await onSave(title.trim(), content.trim()); 
    setLoading(false);
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[rgba(26,26,46,0.6)]"
      onClick={(e) => e.target === e.currentTarget && onClose()}
    >
      <div className="w-full max-w-lg rounded-3xl p-8 shadow-2xl bg-white">
        <div className="flex items-center justify-between mb-6">
          <h2 className="font-black text-dark text-2xl">
            {noteToEdit ? "Editar nota" : "Nueva nota"}
          </h2>
          <button type="button" aria-label="Cerrar" onClick={onClose} className="p-2 rounded-xl transition-all hover:scale-110 bg-surface">
            <X size={18} color="var(--color-muted)" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <div>
            <label htmlFor={titleId} className="block text-sm font-bold mb-1 text-dark">Título</label>
            <input
              id={titleId}
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Dale un nombre a tu nota..."
              required
              maxLength={NOTE_TITLE_MAX}
              className={fieldClass}
            />
          </div>

          <div>
            <label htmlFor={contentId} className="block text-sm font-bold mb-1 text-dark">Contenido</label>
            <textarea
              id={contentId}
              value={content}
              onChange={(e) => setContent(e.target.value)}
              placeholder="Escribí tu nota acá..."
              required
              maxLength={NOTE_CONTENT_MAX}
              rows={5}
              className={`${fieldClass} resize-none`}
            />
            <p className="text-xs mt-1 text-right text-faint">{content.length}/{NOTE_CONTENT_MAX}</p>
          </div>

          <div className="flex gap-3 mt-2">
            <button
              type="button"
              onClick={onClose}
              className="flex-1 py-3 rounded-xl font-bold text-sm transition-all hover:scale-[1.02] bg-surface text-muted"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={loading}
              className="flex-1 py-3 rounded-xl font-bold text-sm transition-all hover:scale-[1.02] hover:shadow-lg disabled:opacity-60 bg-primary text-white"
            >
              {loading ? "Guardando..." : noteToEdit ? "Guardar cambios" : "Crear nota →"}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
