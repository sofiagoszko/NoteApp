import { useState } from "react"
import { Plus } from "lucide-react"
import { useAuth } from "../context/useAuth"
import { useNotes } from "../hooks/useNotes"
import type { Note } from "../types/Note"
import Navbar from "../components/Navbar"
import NoteCard from "../components/NoteCard"
import NoteModal from "../components/NoteModal"
import ConfirmModal from "../components/ConfirmModal"

const TABS = [{ label: "Activas", value: true }, { label: "Archivadas", value: false }];
const SKELETON_CARDS = 6;

export default function NotesPage() {
  const { user } = useAuth();
  return user ? <NotesView userId={user.id} /> : null;
}

function NotesView({ userId }: { userId: number }) {
  const [activeTab, setActiveTab] = useState(true);
  const [editor, setEditor] = useState<{ noteToEdit: Note | null } | null>(null);
  const [noteToDelete, setNoteToDelete] = useState<Note | null>(null);
  const { notes, total, hasMore, loading, loadingMore, loadMore, createNote, updateNote, toggleNote, deleteNote } =
    useNotes(userId, activeTab);

  const handleSave = async (title: string, content: string) => {
    const note = editor?.noteToEdit;
    const saved = note ? await updateNote(note, title, content) : await createNote(title, content);
    if (saved) setEditor(null);
  };

  const handleDelete = async () => {
    if (noteToDelete && await deleteNote(noteToDelete)) setNoteToDelete(null);
  };

  const plural = total !== 1 ? "s" : "";

  return (
    <div className="min-h-screen bg-bg">
      <Navbar />

      <main className="max-w-6xl mx-auto px-6 py-8">
        {/* Header */}
        <div className="flex items-center justify-between mb-8">
          <div>
            <h1 className="font-black text-dark text-4xl">
              Mis notas
            </h1>
            <p className="text-sm mt-1 text-muted">
              {total} nota{plural} {activeTab ? "activa" : "archivada"}{plural}
            </p>
          </div>

          <button
            onClick={() => setEditor({ noteToEdit: null })}
            className="flex items-center gap-2 px-5 py-3 rounded-2xl font-bold text-sm transition-all hover:scale-105 hover:shadow-lg bg-primary text-white"
          >
            <Plus size={18} />
            Nueva nota
          </button>
        </div>

        {/* Tabs */}
        <div className="flex gap-2 mb-8">
          {TABS.map((tab) => (
            <button
              key={String(tab.value)}
              onClick={() => setActiveTab(tab.value)}
              className={`px-5 py-2 rounded-full font-bold text-sm transition-all hover:scale-105 border-2 ${
                activeTab === tab.value ? "bg-dark text-accent border-dark" : "bg-white text-muted border-line"
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {/* Grid */}
        {loading ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {Array.from({ length: SKELETON_CARDS }, (_, i) => (
              <div key={i} className="rounded-2xl animate-pulse bg-surface h-[180px]" />
            ))}
          </div>
        ) : notes.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-24 text-center">
            <h3  className="font-black text-dark text-2xl mb-8">
              {activeTab ? "No tenés notas activas" : "No tenés notas archivadas"}
            </h3>
            <p className="text-sm mb-6 text-muted">
              {activeTab ? "Creá tu primera nota para empezar." : "Las notas que archives van a aparecer acá."}
            </p>
            {activeTab && (
              <button
                onClick={() => setEditor({ noteToEdit: null })}
                className="px-6 py-3 rounded-2xl font-bold text-sm transition-all hover:scale-105 bg-primary text-white"
              >
                + Crear primera nota
              </button>
            )}
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {notes.map((note) => (
              <NoteCard
                key={note.id}
                note={note}
                onEdit={(note) => setEditor({ noteToEdit: note })}
                onToggle={toggleNote}
                onDelete={setNoteToDelete}
              />
            ))}
          </div>
        )}

        {hasMore && (
          <div className="flex justify-center mt-8">
            <button
              onClick={loadMore}
              disabled={loadingMore}
              className="px-6 py-3 rounded-2xl font-bold text-sm transition-all hover:scale-105 disabled:opacity-60 bg-dark text-accent"
            >
              {loadingMore ? "Cargando..." : "Cargar más"}
            </button>
          </div>
        )}
      </main>

      {editor && (
        <NoteModal onClose={() => setEditor(null)} onSave={handleSave} noteToEdit={editor.noteToEdit} />
      )}

      <ConfirmModal
        isOpen={noteToDelete !== null}
        onClose={() => setNoteToDelete(null)}
        onConfirm={handleDelete}
        title="¿Eliminar nota?"
        message={`"${noteToDelete?.title}" se va a eliminar para siempre.`}
      />
    </div>
  )
}
