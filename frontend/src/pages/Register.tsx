import { useState } from "react"
import { useNavigate } from "react-router-dom"
import toast from "react-hot-toast"
import { ApiError } from "../api/client"
import { register, type RegisterForm } from "../api/users"
import AuthLayout from "../components/AuthLayout"
import FormField from "../components/FormField"
import SubmitButton from "../components/SubmitButton"
import { EMAIL_MAX, NICKNAME_MAX, PASSWORD_MAX, PASSWORD_MIN } from "../constants"
import { useAuth } from "../context/useAuth"

export default function RegisterPage() {
  const navigate = useNavigate();
  const { loginUser } = useAuth();
  const [form, setForm] = useState<RegisterForm>({ nickname: "", email: "", password: "", passwordConfirm: "" });
  const [loading, setLoading] = useState(false);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }))

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (form.password !== form.passwordConfirm) {
      toast.error("Las contraseñas no coinciden");
      return;
    }
    setLoading(true);
    try {
      const { user } = await register(form);
      loginUser(user);
      toast.success("Cuenta creada. Bienvenido");
      navigate("/notes");
    } catch (error) {
      toast.error(error instanceof ApiError ? error.userMessage ?? "Error al registrarse" : "Error de conexión");
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      title="Creá una cuenta"
      switchText="¿Ya tenés una cuenta?"
      switchLabel="Iniciá sesión"
      switchTo="/login"
      panelText="Creá tu cuenta y empezá a anotar todo lo que importa en segundos."
      panelSide="right"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        <FormField label="Nombre de usuario" type="text" name="nickname" autoComplete="nickname" value={form.nickname}
          onChange={handleChange} placeholder="juanperez" maxLength={NICKNAME_MAX} required />
        <FormField label="Email" type="email" name="email" autoComplete="username" value={form.email}
          onChange={handleChange} placeholder="tu@email.com" maxLength={EMAIL_MAX} required />
        <FormField label="Contraseña" type="password" name="password" autoComplete="new-password" value={form.password}
          onChange={handleChange} placeholder={`Mínimo ${PASSWORD_MIN} caracteres`}
          minLength={PASSWORD_MIN} maxLength={PASSWORD_MAX} required />
        <FormField label="Confirmá tu contraseña" type="password" name="passwordConfirm" autoComplete="new-password"
          value={form.passwordConfirm} onChange={handleChange} placeholder="Repetí tu contraseña"
          minLength={PASSWORD_MIN} maxLength={PASSWORD_MAX} required />
        <SubmitButton loading={loading} label="Crear cuenta" loadingLabel="Creando cuenta..." />
      </form>
    </AuthLayout>
  )
}
