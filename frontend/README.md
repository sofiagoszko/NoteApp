# NoteApp — Frontend

SPA en React + Vite para la interfaz de NoteApp (login, registro, y gestión de notas activas/archivadas).


## Estructura

```
frontend/
├── Dockerfile              ← build 
├── docker-compose.yml      ← contenedor del frontend
├── .dockerignore
├── nginx.conf              ← sirve la SPA, proxya /api/, caché + cabeceras de seguridad
├── .env.example            ← plantilla de variables de entorno
├── vite.config.ts          ← config de Vite y de Vitest (bloque `test`)
├── index.html
├── package.json
└── src/
    ├── main.tsx
    ├── App.tsx
    ├── index.css
    ├── constants.ts        ← límites de los formularios (espejo de FieldLimits.java)
    ├── api/                ← client.ts (fetch, CSRF, errores, 401), users.ts, notes.ts (+ client.test.ts)
    ├── hooks/              ← useNotes: carga, paginación y cambios de notas
    ├── assets/
    ├── components/         ← Navbar, GuestNavbar, NoteCard, NoteModal, ConfirmModal, ProtectedRoute,
    │                          AuthLayout, FormField, SubmitButton
    │                          (+ ProtectedRoute.test.tsx)
    ├── context/            ← AuthContext (provider) y useAuth (+ AuthContext.test.tsx)
    ├── pages/              ← HomePage, Login, Register, Notes
    │                          (+ Login.test.tsx, Notes.test.tsx)
    ├── test/               ← setup.ts (jest-dom + cleanup) y render.tsx (renderWithAuth)
    └── types/              ← Note, User
```

## Dependencias

| Paquete | Versión |
|---|---|
| React | 19.2.4 |
| React DOM | 19.2.4 |
| TypeScript | 6.0.2 |
| Vite | 8.0.4 |
| Tailwind CSS | 4.2.2 |
| React Router DOM | 7.14.1 |
| React Hot Toast | 2.6.0 |
| Lucide React | 1.8.0 |
| Node.js (runtime/build) | 22.x (≥ 22.13) |


## Cómo levantarlo

### Opción A — Manual

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

La app queda disponible en `http://localhost:5173`. Vite redirige `/api` a `http://localhost:8080` (o a
`API_PROXY_TARGET`), igual que nginx en Docker.

### Opción B — Docker Compose

El frontend se levanta junto con el backend, desde la raíz del repo: ver
[Docker Compose en el README principal](../README.md#docker-compose). Por sí solo no sirve, porque `nginx.conf` envía
`/api/` a `http://backend:8080` y necesita compartir red con ese contenedor.

En ambos modos `VITE_BASE_URL` es `/api`. Tiene que ser el mismo origen: apuntar directo a `http://localhost:8080/api`
impide que el navegador guarde la cookie de sesión.

## Convenciones

- **API**: los componentes no llaman a `fetch`; usan las funciones de `src/api/`. `client.ts` agrega el token CSRF,
  convierte los errores en `ApiError` y avisa cuando vence la sesión. Solo se muestran mensajes del backend en errores 4xx.
- **Sesión**: el JWT está en una cookie `HttpOnly`. `AuthProvider` la valida al cargar con `GET /users/me`; no se guarda
  nada en `localStorage`. `ProtectedRoute` es solo navegación: el control de acceso real está en el backend.
- **Estilos**: los colores son tokens de Tailwind definidos en `@theme` (`src/index.css`): `bg-primary`, `text-dark`, etc.

## Pruebas

```bash
npm run test:ci     # una corrida (para CI)
npm run test        # modo watch
```

Vitest + Testing Library + jsdom (config en `vite.config.ts`, setup en `src/test/setup.ts`).
`fetch` se mockea en cada test — **no hace falta levantar el backend**.

| Archivo | Cubre |
|---|---|
| `context/AuthContext.test.tsx` | restauración de la sesión, `isAdmin`, logout, fin de sesión ante un 401, nada en `localStorage` |
| `components/ProtectedRoute.test.tsx` | redirección a `/login` sin sesión y espera mientras se valida |
| `pages/Login.test.tsx` | submit del formulario, respuesta `{ user }`, toasts de error |
| `pages/Notes.test.tsx` | carga/creación/edición/archivado/borrado, "Cargar más", respuestas tardías de otra pestaña |
| `api/client.test.ts` | token CSRF en escrituras, mensajes de error que se muestran u ocultan |



