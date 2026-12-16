import { createContext, useContext } from "react"
import type { User } from "../types/User"

export interface AuthContextType {
  user: User | null;
  /** true hasta saber si la cookie de sesión sigue siendo válida. */
  loading: boolean;
  isAdmin: boolean;
  loginUser: (user: User) => void;
  /** Rechaza si el servidor no pudo borrar la cookie: en ese caso la sesión sigue abierta. */
  logoutUser: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextType | null>(null);

export const useAuth = (): AuthContextType => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth debe usarse dentro de un AuthProvider");
  }
  return context;
};
