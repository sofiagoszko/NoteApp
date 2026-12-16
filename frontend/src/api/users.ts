import type { AuthResponse, User } from "../types/User"
import { request } from "./client"

export interface RegisterForm {
  nickname: string;
  email: string;
  password: string;
  passwordConfirm: string;
}

export const login = (email: string, password: string) =>
  request<AuthResponse>("/users/login", { method: "POST", body: { email, password }, expectUnauthorized: true });

export const register = (form: RegisterForm) =>
  request<AuthResponse>("/users/register", { method: "POST", body: form });

export const logout = () => request<void>("/users/logout", { method: "POST" });

export const fetchCurrentUser = () => request<User>("/users/me", { expectUnauthorized: true });
