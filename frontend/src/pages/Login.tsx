import { useState } from "react"
import { useNavigate } from "react-router-dom"
import toast from "react-hot-toast"
import { ApiError } from "../api/client"
import { login } from "../api/users"
import AuthLayout from "../components/AuthLayout"
import FormField from "../components/FormField"
import SubmitButton from "../components/SubmitButton"
import { useAuth } from "../context/useAuth"

export default function LoginPage() {
  const { loginUser } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setLoading(true);
    try {
      const { user } = await login(email, password);
      loginUser(user);
      toast.success(`¡Bienvenido, ${user.nickname}!`);
      navigate("/notes");
    } catch (error) {
      toast.error(error instanceof ApiError ? error.userMessage ?? "No se pudo iniciar sesión" : "Error de conexión");
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      title="Iniciar sesión"
      switchText="¿No tenés cuenta?"
      switchLabel="Registrate"
      switchTo="/register"
      panelText="Iniciá sesión para ver tus notas y seguir donde lo dejaste."
      panelSide="left"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        <FormField label="Email" type="email" autoComplete="username" value={email}
          onChange={(e) => setEmail(e.target.value)} placeholder="tu@email.com" required />
        <FormField label="Contraseña" type="password" autoComplete="current-password" value={password}
          onChange={(e) => setPassword(e.target.value)} placeholder="••••••••" required />
        <SubmitButton loading={loading} label="Iniciar sesión" loadingLabel="Ingresando..." />
      </form>
    </AuthLayout>
  )
}
