import { Navigate } from "react-router-dom"
import { useAuth } from "../context/useAuth"
import { type ReactNode } from "react"

/** Solo mejora la navegación: el control de acceso real lo hace el backend en cada endpoint. */
export default function ProtectedRoute({ children }: { children: ReactNode }) {
  const { user, loading } = useAuth()
  if (loading) return <div className="min-h-screen bg-bg" role="status" aria-label="Cargando" />
  if (!user) return <Navigate to="/login" replace />
  return <>{children}</>
}
