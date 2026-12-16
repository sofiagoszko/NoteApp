import { useEffect, useState, type ReactNode } from "react"
import toast from "react-hot-toast"
import { setSessionExpiredHandler } from "../api/client"
import { fetchCurrentUser, logout } from "../api/users"
import type { User } from "../types/User"
import { AuthContext } from "./useAuth"

// Versiones anteriores guardaban la sesión en localStorage; se borra lo que haya quedado.
const LEGACY_STORAGE_KEYS = ["user", "token"];

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    LEGACY_STORAGE_KEYS.forEach((key) => localStorage.removeItem(key));

    setSessionExpiredHandler(() => {
      setUser(null);
      toast.error("Tu sesión expiró, iniciá sesión de nuevo", { id: "session-expired" });
    });

    let cancelled = false;
    fetchCurrentUser()
      .then((current) => { if (!cancelled) setUser(current); })
      .catch(() => { /* sin sesión válida */ })
      .finally(() => { if (!cancelled) setLoading(false); });

    return () => {
      cancelled = true;
      setSessionExpiredHandler(null);
    };
  }, []);

  const logoutUser = async () => {
    await logout();
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, loading, isAdmin: user?.role === "ADMIN", loginUser: setUser, logoutUser }}>
      {children}
    </AuthContext.Provider>
  )
}
