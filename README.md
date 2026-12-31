# NoteApp
 
Aplicación web para crear, editar, archivar y filtrar notas personales: API REST en Spring Boot y SPA en React.

**Demo:** [note-app-self-tau.vercel.app](https://note-app-self-tau.vercel.app)

> El backend usa un plan gratuito que se suspende tras 15 minutos sin uso: el primer ingreso puede demorar un minuto o
> más. Si falla, esperá un momento y reintentá.
 
## Funcionalidades

- **Cuenta propia**: registro, inicio y cierre de sesión. La sesión se mantiene al recargar la página.
- **Notas**: crear, editar, archivar, desarchivar y eliminar, con confirmación antes de borrar.
- **Filtro** entre notas activas y archivadas, de la más nueva a la más vieja y con carga por páginas.
- **Privacidad**: cada usuario ve y modifica solo sus notas.
- **Roles `USER` y `ADMIN`**: el administrador puede operar sobre cualquier cuenta o nota desde la API.
- **Seguridad**: JWT en una cookie `HttpOnly`, protección CSRF, contraseñas con BCrypt y límite de intentos por IP.

## Capturas

<details open>
<summary>Página de inicio</summary>

![Página de inicio](docs/screenshots/inicio.png)

</details>

<details>
<summary>Primer ingreso, sin notas</summary>

![Primer ingreso, sin notas](docs/screenshots/home.png)

</details>

<details>
<summary>Crear una nota</summary>

![Crear una nota](docs/screenshots/create.png)

</details>

<details>
<summary>Editar una nota</summary>

![Editar una nota](docs/screenshots/edit.png)

</details>

<details>
<summary>Notas activas</summary>

![Notas activas](docs/screenshots/list.png)

</details>

<details>
<summary>Notas archivadas</summary>

![Notas archivadas](docs/screenshots/archive.png)

</details>

## Equipo y mi aporte

NoteApp fue un trabajo en grupo de tres personas.

### Mi parte — Sofia

- **Backend**: desarrollo inicial de la API en Spring Boot, con modelos, DTOs, repositorios, servicios y controllers.
- **Autenticación y autorización**: JWT, roles `USER`/`ADMIN`, sesión en cookie `HttpOnly`, protección CSRF y rate
  limiting por IP, con sus tests.
- **Frontend**: desarrollo inicial de la SPA en React (páginas, componentes y contexto de sesión), capa de acceso a la API, manejo de la sesión y paginación de notas.
- **Docker**: imágenes de backend y frontend, ejecutadas con usuarios sin privilegios de root.
- **CI/CD**: workflow de GitHub Actions y, en Jenkins, la publicación automática de Releases.

### Resto del equipo

- **Dana**: tests de backend y frontend, ambientes DEV y PROD, health checks del deploy, paleta de
  colores y corrección del acceso a notas de otros usuarios.
- **Silvia**: `Jenkinsfile` inicial, su adaptación a Windows y la documentación de Jenkins.

---

## Requisitos

Se necesitan tener las siguientes herramientas con sus versiones mínimas:
 
| Herramienta | Versión mínima | Verificar con |
|-------------|---------------|---------------|
| Java (JDK)  | 21            | `java -version` |
| Maven       | 3.9           | `mvn -version` |
| Node.js     | 22.13          | `node --version` |
| npm         | 10.x          | `npm -version` |
| MySQL       | 8.0           | `mysql --version` |
 
<details>
<summary>Versiones exactas y dependencias</summary>

### Versiones usadas en desarrollo
 
| Herramienta | Versión exacta |
|-------------|---------------|
| Java (JDK)  | 21.0.4 |
| Maven       | 3.9.9 |
| Spring Boot | 4.0.5   |
| Node.js     | 22.13.0 |
| npm         | 11.0.0 |
| MySQL       | 8.0.37 |

### Dependencias del frontend
 
| Paquete | Versión |
|---------|---------|
| React | 19.2.4 |
| TypeScript | 6.0.2 |
| Vite | 8.0.4 |
| Tailwind CSS | 4.2.2 |
| React Router DOM | 7.14.1 |
| React Hot Toast | 2.6.0 |
| Lucide React | 1.8.0 |
 
### Dependencias del backend
 
| Paquete | Versión |
|---------|---------|
| Spring Boot Starter Web MVC | 4.0.5 |
| Spring Boot Starter Data JPA | 4.0.5 |
| Spring Boot Starter Security | 4.0.5 |
| Spring Boot Starter Validation | 4.0.5 |
| Spring Boot Starter Actuator | 4.0.5 |
| MySQL Connector/J | 9.x |
| Lombok | 1.18.x |

</details>

---
 
## Estructura del proyecto
 
```
NoteApp/
├── README.md                   
├── Jenkinsfile                 ← CI + deploy DEV/PROD
├── .github/workflows/ci.yml    ← CI de PRs
├── docs/
│    ├── JENKINS.md             ← guía de Jenkins
│    └── screenshots/           ← capturas del README
├── backend/
│    ├── README.md
│    ├── Dockerfile
│    ├── docker-compose.yaml    
│    ├── mvnw
│    ├── pom.xml
│    └── src/
│        ├── main/
│        │   ├── java/com/hirelens/noteapp/
│        │   │   ├── config/          ← SecurityConfig, DataInitializer, *Properties
│        │   │   ├── controllers/
│        │   │   ├── dto/
│        │   │   ├── enums/
│        │   │   ├── exceptions/      ← GlobalExceptionHandler
│        │   │   ├── mappers/
│        │   │   ├── models/
│        │   │   ├── repositories/
│        │   │   ├── responses/
│        │   │   ├── security/        ← JwtService, RateLimitFilter, AuthorizationService, handlers REST
│        │   │   ├── services/
│        │   │   └── NoteappApplication.java
│        │   └── resources/
│        │       └── application.properties 
│        └── test/
│            ├── java/com/hirelens/noteapp/   ← services/, controllers/, security/, integration/
│            └── resources/application.properties  ← perfil de test (H2 en memoria)
└── frontend/
    ├── README.md
    ├── Dockerfile
    ├── docker-compose.yml     
    ├── nginx.conf
    ├── vercel.json            ← deploy en Vercel: proxy de /api y cabeceras
    ├── .env.example
    └── src/
        ├── api/               ← único acceso a la API (cliente HTTP, CSRF, errores)
        ├── hooks/             ← useNotes
        ├── components/        (+ *.test.tsx)
        ├── context/           ← AuthContext (provider) y useAuth
        ├── pages/             (+ *.test.tsx)
        ├── types/
        ├── test/              ← setup de Vitest y helpers
        ├── constants.ts       ← límites de los formularios
        ├── App.tsx
        ├── index.css
        └──main.tsx
```
 
---
 
## Inicio rápido
 
### Docker Compose

Cada servicio tiene su propio `docker-compose` ([`backend/docker-compose.yaml`](backend/docker-compose.yaml), [`frontend/docker-compose.yml`](frontend/docker-compose.yml)), que se levantan siempre **juntos como un solo stack**: el frontend necesita compartir red con el backend para que funcione `/api/`.

> **Requisito**: el backend necesita `APP_JWT_SECRET` (mínimo 32 caracteres) y
> `MYSQL_ROOT_PASSWORD`. Para Docker Compose usá un archivo por ambiente:
> ```bash
> cp backend/.env.dev.example backend/.env.dev
> cp backend/.env.prod.example backend/.env.prod
> ```
> `docker compose` lee esos archivos con `--env-file` para completar las variables `${...}` de los compose.

**Stack completo DEV**, desde la raíz del repo (el backend debe listarse primero, para que las rutas de build de ambos `Dockerfile` se resuelvan bien):

```bash
git clone <url-del-repositorio>
cd <nombre-del-repo>
cp backend/.env.dev.example backend/.env.dev      # y completar secretos

docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml up --build -d
```

Con Docker Compose:
- MySQL 8 se levanta automáticamente con usuario `root` y el password definido en `MYSQL_ROOT_PASSWORD`.
- El backend se conecta a la DB dentro de la red interna creada por el project name de Docker Compose.
- DEV usa la red `noteapp-dev_noteapp-network`; PROD local usa `noteapp-prod_noteapp-network`.
- El frontend se sirve con nginx; en DEV escucha en `5173` y en PROD local en `5174`.
- Los datos de la DB persisten en volúmenes Docker independientes por ambiente.
- MySQL y el backend se publican solo en `127.0.0.1`. Desde otra máquina se entra por el frontend.
- La cookie de sesión es `Secure`: funciona en `http://localhost` (Chrome, Edge y Firefox) y por HTTPS. Para entrar
  por `http://` con una IP de la red local hay que definir `APP_AUTH_COOKIE_SECURE=false` en el archivo de entorno.

Para detener:
```bash
docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml down
```

**Stack completo PROD local**:

```bash
cp backend/.env.prod.example backend/.env.prod      # y completar secretos

docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml up --build -d
```

Para detener PROD sin borrar datos:

```bash
docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml down
```

DEV y PROD pueden estar levantados al mismo tiempo porque usan project names distintos:

| Ambiente | Project name | Frontend | Backend | MySQL host | Base | Volumen DB |
|----------|--------------|----------|---------|------------|------|------------|
| DEV | `noteapp-dev` | `http://localhost:5173` | `http://localhost:8080` | `localhost:3307` | `noteapp_dev` | `noteapp-dev_noteapp-db-data` |
| PROD local | `noteapp-prod` | `http://localhost:5174` | `http://localhost:8082` | `localhost:3308` | `noteapp_prod` | `noteapp-prod_noteapp-db-data` |

Verificación rápida de funcionamiento:

| Ambiente | Backend health | Frontend |
|----------|----------------|----------|
| DEV | `http://localhost:8080/actuator/health` | `http://localhost:5173/` |
| PROD local | `http://localhost:8082/actuator/health` | `http://localhost:5174/` |
 
---
 
## Configuración manual
 
 
### 1. Base de datos
 
```sql
CREATE DATABASE noteapp CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
 
### 2. Backend — application.properties
 
Copiá la plantilla y completá tus datos de MySQL y el secreto JWT:
 
```bash
cd backend
cp src/main/resources/application.properties.example src/main/resources/application.properties
```
 
Editá al menos:
 
```properties
spring.datasource.username=TU_USUARIO
spring.datasource.password=TU_PASSWORD

# Obligatorio, mínimo 32 caracteres.  Generar:  openssl rand -base64 48
app.jwt.secret=UN_SECRETO_LARGO_Y_ALEATORIO
```
 
### 3. Arrancar el backend
 
```bash
./mvnw spring-boot:run
```
 
### 4. Arrancar el frontend
 
```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```
La app queda disponible en `http://localhost:5173`. Vite redirige `/api` a `http://localhost:8080`; para apuntar a
otro backend, definí `API_PROXY_TARGET`.

### Actualizar una instalación existente

1. **`backend/src/main/resources/application.properties`**: volver a copiarlo desde el `.example`. Sin las propiedades
   nuevas (`app.auth.cookie.*`, `app.ratelimit.register.*`) el backend no arranca.
2. **`frontend/.env`**: cambiar a `VITE_BASE_URL=/api`. Con la URL anterior el navegador no guarda la cookie de sesión.
3. **`backend/.env.dev` y `.env.prod`**: agregar `APP_AUTH_COOKIE_NAME` con un valor distinto en cada uno.
4. **Base de datos**: hacer un backup y buscar duplicados, que impedirían crear las restricciones únicas:

   ```sql
   SELECT email, COUNT(*) FROM users GROUP BY email HAVING COUNT(*) > 1;
   SELECT nickname, COUNT(*) FROM users GROUP BY nickname HAVING COUNT(*) > 1;
   SELECT id FROM notes WHERE CHAR_LENGTH(title) > 100;
   ```

   Arrancar el backend una vez (ajusta solo los largos de las columnas) y después crear **a mano** las restricciones
   únicas. Hibernate las crea en bases nuevas, pero no en tablas que ya existen:

   ```sql
   ALTER TABLE users
     ADD CONSTRAINT uk_users_email UNIQUE (email),
     ADD CONSTRAINT uk_users_nickname UNIQUE (nickname);
   ```

---
 
## Pruebas

### Backend

```bash
cd backend
./mvnw test
```

Los tests corren contra una base **H2 en memoria** (`src/test/resources/application.properties`),
así que **no necesitan MySQL ni `application.properties` local ni `APP_JWT_SECRET`**. Cubren:

| Suite | Qué prueba |
|-------|------------|
| `services/` | `UserService` y `NoteService` con Mockito (unitarios) |
| `controllers/` | `NoteController` / `UserController` vía `MockMvc` + JWT simulado |
| `security/` | emisión/validación de JWT, cookie de sesión y CSRF, autorización self-or-admin, rate limiting por IP |
| `integration/` | flujo end-to-end (`@SpringBootTest`): registro → login → CRUD de notas |

Un test puntual: `./mvnw test -Dtest=NoteControllerTest` · un método: `./mvnw test -Dtest=NoteControllerTest#getNoteByIdReturnsNoteForUser`

### Frontend

```bash
cd frontend
npm run test:ci     # una corrida (CI)
npm run test        # modo watch
```

Vitest + Testing Library + jsdom. Cubren `AuthContext`, `ProtectedRoute`, `Login` y `Notes`
(mockeando `fetch`), incluyendo el envío del token CSRF, la paginación y el fin de sesión al recibir 401.

---
 
## Endpoints principales
 
### Usuarios
 
| Método | Endpoint | Descripción |
|--------|----------|-------------|
| `POST` | `/api/users/register` | Registrar usuario e iniciar sesión (devuelve `{ user }` y setea la cookie) |
| `POST` | `/api/users/login` | Iniciar sesión (devuelve `{ user }` y setea la cookie) |
| `POST` | `/api/users/logout` | Cerrar sesión (borra la cookie) |
| `GET` | `/api/users/me` | Usuario de la sesión actual |
| `GET` | `/api/users/{id}` | Obtener usuario (sin sus notas) |
| `PUT` | `/api/users/{id}` | Editar nickname y email |
| `PATCH` | `/api/users/{id}/password` | Cambiar contraseña (`currentPassword`, `password`, `passwordConfirm`) |
| `DELETE` | `/api/users/{id}` | Eliminar usuario |
 
### Notas
 
| Método | Endpoint | Descripción |
|--------|----------|-------------|
| `GET` | `/api/notes/users` | Listar todas las notas del sistema (solo `ADMIN`) |
| `GET` | `/api/notes/users/{userId}/active?active=true` | Notas activas |
| `GET` | `/api/notes/users/{userId}/active?active=false` | Notas archivadas |
| `GET` | `/api/notes/users/{userId}/notes/{noteId}` | Obtener una nota |
| `POST` | `/api/notes/users/{userId}/notes` | Crear nota |
| `PUT` | `/api/notes/users/{userId}/notes/{noteId}` | Editar nota |
| `PATCH` | `/api/notes/users/{userId}/notes/{noteId}/toggle-active` | Archivar/desarchivar |
| `DELETE` | `/api/notes/users/{userId}/notes/{noteId}` | Eliminar nota |
 

Los listados son paginados (`page`, `size`), de la más nueva a la más vieja:

```json
{ "content": [], "page": 0, "size": 12, "totalElements": 0, "totalPages": 0 }
```

El tamaño por defecto es 12 y el máximo 50, aunque se pida más (`APP_PAGE_SIZE_DEFAULT`, `APP_PAGE_SIZE_MAX`).

### Autenticación

- El login y el registro setean un JWT de 1 hora en una cookie `HttpOnly; Secure; SameSite=Strict`. JavaScript no puede leerla.
- Las escrituras (`POST`, `PUT`, `PATCH`, `DELETE`) autenticadas por cookie deben repetir el valor de la cookie
  `XSRF-TOKEN` en el header `X-XSRF-TOKEN`; si falta, responden 403. Login y registro están exentos.
- Para clientes que no son navegadores también se acepta `Authorization: Bearer <jwt>`, sin CSRF.
- Un usuario solo opera sobre su cuenta y sus notas; un `ADMIN`, sobre cualquiera. Un admin puede cambiar la
  contraseña de otro usuario sin `currentPassword`.
- Límites por IP: 5 logins cada 15 minutos, 10 registros por hora y 100 peticiones por minuto en el resto.

### Errores

Todos usan `{ "success": false, "message": "...", "data": null }`: 400 validación, 401 sin sesión, 403 sin permiso o sin
CSRF, 404 inexistente o ajeno, 409 conflicto de datos, 429 límite excedido y 500 sin detalles internos.

---
 
## Usuario administrador
 
Si se define la variable de entorno `APP_ADMIN_PASSWORD`, al iniciar por primera vez se crea
automáticamente un usuario administrador. Si no se define, no se crea ninguno.
 
| Campo | Valor |
|-------|-------|
| Email | `admin@noteapp.com` |
| Password | el valor de `APP_ADMIN_PASSWORD` |
| Rol | `ADMIN` |
 
---
 
## Futuras mejoras
 
- **Panel de administración** — la separación de roles `USER` / `ADMIN` ya está implementada en el backend. Como mejora futura se puede agregar un panel web para que el administrador gestione todos los usuarios y notas del sistema desde una interfaz dedicada.
- **Refresh tokens** — hoy al vencer el token (1 h) hay que volver a iniciar sesión.
- **Bloqueo de cuenta** — sumar bloqueo tras N intentos fallidos, además del rate limiting por IP.
- **Revocación de tokens** — cambiar la contraseña no invalida los tokens ya emitidos, que siguen vigentes hasta 1 h.
- Búsqueda de notas por texto libre
- Categorías personalizadas por usuario
- Filtros por categorías

---

## CI/CD

| | GitHub Actions | Jenkins |
|---|---|---|
| Archivo | [`.github/workflows/ci.yml`](.github/workflows/ci.yml) | [`Jenkinsfile`](Jenkinsfile) |
| Cuándo | PRs hacia `dev`/`main` y push a esas ramas | push a cualquier rama |
| Qué hace | tests backend · lint, tests y build frontend · `npm audit` · validación de Compose | mismas validaciones + deploy de `dev` y `main` |
| Auditoría de dependencias | bloquea si hay vulnerabilidades altas en producción | solo informa, para no frenar un deploy |

El pipeline de Jenkins valida todas las ramas. En `dev` y `main` además construye las imágenes, levanta el stack con
Docker Compose y comprueba que responda; en `main` también publica un Release en GitHub. La instalación, las
credenciales, la configuración del job y el webhook están en [docs/JENKINS.md](docs/JENKINS.md).

Ese deploy es local, en la máquina de Jenkins. La demo pública se despliega aparte, como se explica a continuación.

---

## Despliegue en la nube

| Parte | Servicio |
|-------|----------|
| Frontend | [Vercel](https://vercel.com) |
| Backend | [Render](https://render.com) |
| Base de datos | [TiDB Cloud Starter](https://tidbcloud.com), compatible con MySQL |

```
Navegador -> Vercel (SPA) ──/api/* -> Render (API) -> TiDB Cloud
```

El navegador solo se comunica con Vercel, que reenvía `/api` a Render. Así el frontend y la API comparten origen, algo
necesario para que funcione la cookie de sesión. Es el mismo papel que cumple nginx en Docker.

Vercel y Render vuelven a desplegar con cada push a `main`.
