# NoteApp
 
Aplicación web para crear, editar, archivar y filtrar notas personales: API REST en Spring Boot y SPA en React.
 
## Requisitos

Se necesitan tener las siguientes herramientas con sus versiones mínimas:
 
| Herramienta | Versión mínima | Verificar con |
|-------------|---------------|---------------|
| Java (JDK)  | 21            | `java -version` |
| Maven       | 3.9           | `mvn -version` |
| Node.js     | 22.13          | `node --version` |
| npm         | 10.x          | `npm -version` |
| MySQL       | 8.0           | `mysql --version` |
 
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

---
 
## Estructura del proyecto
 
```
NoteApp/
├── README.md                   
├── Jenkinsfile                 ← CI + deploy DEV/PROD
├── .github/                    ← CI de PRs (workflows/ci.yml) y Dependabot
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
- **Usuario MySQL dedicado** — hoy la app se conecta como `root`.
- **HTTPS** — necesario para publicar la app fuera de `localhost`.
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

## Jenkins

El proyecto incluye un `Jenkinsfile` en la raíz del repositorio para ejecutar el pipeline de integración continua en Windows/Jenkins.

### Requisitos

Antes de iniciar Jenkins es necesario tener instalado:

- Java 21 o superior
- Docker Desktop
- Git
- Node.js
- npm

Docker Desktop debe estar iniciado antes de ejecutar el pipeline.

### Credenciales requeridas

El pipeline genera `backend/.env.dev` o `backend/.env.prod` según la rama. Antes de la primera corrida, en **Manage Jenkins -> Credentials -> System -> Global credentials -> Add Credentials**, crear las credenciales como **Secret text**:

| ID | Ambiente | Valor |
|----|----------|-------|
| `noteapp-dev-jwt-secret` | DEV | secreto JWT de mínimo 32 caracteres (`openssl rand -base64 48`) |
| `noteapp-dev-admin-password` | DEV | contraseña para `admin@noteapp.com` en DEV |
| `noteapp-dev-mysql-root-password` | DEV | password root de MySQL DEV |
| `noteapp-prod-jwt-secret` | PROD | secreto JWT de mínimo 32 caracteres (`openssl rand -base64 48`) |
| `noteapp-prod-admin-password` | PROD | contraseña para `admin@noteapp.com` en PROD |
| `noteapp-prod-mysql-root-password` | PROD | password root de MySQL PROD |
| `github-release-token` | PROD | token *fine-grained* de GitHub con permiso **Contents: write** sobre este repo |

El usuario administrador inicial se crea al arrancar el backend si `APP_ADMIN_PASSWORD` tiene valor y si todavía no existe `admin@noteapp.com` en la base del ambiente correspondiente.

### Etapas del pipeline

El pipeline actual realiza estas validaciones y acciones:

1. **Checkout**: obtiene el código desde SCM y muestra el último commit construido.
2. **Backend Test**: ejecuta los tests automatizados del backend con:

   ```bash
   mvnw.cmd test
   ```

   Luego publica los reportes JUnit desde `backend/target/surefire-reports/*.xml`.

3. **Frontend Validation**: instala dependencias, corre el lint y los tests, informa el resultado de `npm audit` y compila el build productivo:

   ```bat
   call npm.cmd ci
   call npm.cmd run lint
   call npm.cmd run test:ci
   call npm.cmd audit --omit=dev --audit-level=high
   call npm.cmd run build
   ```

   El script `test:ci` ejecuta `vitest run`.
   En `dev` y `main` se omite `npm run build`, porque la etapa **Docker Build** vuelve a compilar el frontend dentro de la imagen.

4. **Configurar entorno Docker**: solo en `dev` y `main`, genera el archivo de entorno del ambiente:
   - `dev` -> `backend/.env.dev`
   - `main` -> `backend/.env.prod`

   Al terminar el pipeline se borra del workspace, porque contiene secretos.
5. **Docker Build DEV / PROD**: construye las imágenes Docker con los compose de backend y frontend usando el project name del ambiente.
6. **Stop Previous Version DEV / PROD**: baja solamente el stack del ambiente actual, sin borrar volúmenes.
7. **Deploy DEV / PROD**: levanta el stack con Docker Compose.
8. **Health Check DEV / PROD**: valida que `db`, `backend` y `frontend` estén corriendo; espera a que MySQL esté `healthy`; comprueba el backend por HTTP y luego el frontend. DEV y PROD comparten la función `healthCheck`.
9. **GitHub Release PROD**: solo en `main`, crea un Release y su tag sobre el commit desplegado, subiendo el patch del último (`v1.0.0` → `v1.0.1`). Los cambios de minor o major se hacen a mano en GitHub. Requiere que ya exista al menos un Release.

Health checks DEV:

   ```text
   http://localhost:8080/actuator/health
   ```

```text
http://localhost:5173/
```

Health checks PROD local:

```text
http://localhost:8082/actuator/health
```

```text
http://localhost:5174/
```

Comportamiento por rama:

| Rama | Acciones |
|------|----------|
| `feature/*`, `fix/*` y demás | CI solamente: checkout, tests backend, lint, tests y build frontend. No ejecuta Docker build, `down`, deploy ni health check de ambiente. |
| `dev` | CI + build Docker DEV + `down` de `noteapp-dev` + deploy DEV + health check DEV. |
| `main` | CI + build Docker PROD + `down` de `noteapp-prod` + deploy PROD + health check PROD + GitHub Release. |

Un deploy DEV no toca PROD y un deploy PROD no toca DEV porque todos los comandos Docker Compose usan project names separados: `noteapp-dev` y `noteapp-prod`.

### Estrategia de ambientes y mejoras futuras

Actualmente el proyecto no tiene un tercer ambiente permanente previo a DEV. Las ramas `feature/*`, `fix/*` y otras ramas de trabajo ejecutan CI solamente: tests del backend, tests del frontend y build del frontend. No realizan un deploy persistente.

Antes de hacer merge de una feature hacia `dev`, el cambio puede validarse mediante:

- tests backend
- tests frontend
- build frontend
- validación de Docker Compose
- pruebas locales del stack Docker cuando sea necesario

Flujo actual:

```text
feature/fix
|
v
CI
|
v
DEV
|
v
PROD
```

Una mejora futura posible sería incorporar pruebas Docker efímeras dentro del pipeline de CI para ramas `feature/*` y `fix/*`. En ese caso Jenkins podría construir las imágenes, levantar temporalmente un stack Docker aislado, ejecutar health checks o smoke tests, y destruir ese stack al finalizar.

Ese stack debería ser temporal y aislado, por ejemplo usando un project name único como `noteapp-ci-${BUILD_NUMBER}`. No debería convertirse necesariamente en un ambiente permanente ni utilizar puertos fijos compartidos.

Si el proyecto creciera o existiera un equipo de QA, también podría incorporarse un tercer ambiente permanente de QA/Staging entre DEV y PROD:

```text
feature/fix
|
v
CI
|
v
DEV
|
v
QA / Staging
|
v
PROD
```

Ese ambiente serviría para pruebas funcionales, pruebas de integración, pruebas E2E, validaciones manuales de QA y pruebas de una versión candidata antes de producción.

Agregar QA/Staging implicaría recursos separados: un proyecto Docker propio, por ejemplo `noteapp-qa`, puertos propios, red propia, volumen/base de datos propia, credenciales Jenkins propias y reglas de deploy específicas. No es obligatorio para la arquitectura actual; es una evolución posible si el proyecto aumenta en complejidad.

### Comandos Docker por ambiente

Validar configuración DEV:

```powershell
docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml config
```

Levantar DEV:

```powershell
docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml up --build -d
```

Bajar DEV sin borrar datos:

```powershell
docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml down
```

Validar configuración PROD:

```powershell
docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml config
```

Levantar PROD:

```powershell
docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml up --build -d
```

Bajar PROD sin borrar datos:

```powershell
docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml down
```

No usar `down -v` en redeploy normal, porque elimina los volúmenes de MySQL.

### Iniciar Jenkins localmente

Descargar `Jenkins.war` desde el sitio oficial de Jenkins.

Desde la carpeta donde se encuentre el archivo, ejecutar:

```bash
java -jar Jenkins.war --httpPort=8081
```

Se usa el puerto `8081` porque el backend de NoteApp usa `8080`.

Luego acceder desde el navegador a:

```text
http://localhost:8081
```

La primera vez que se inicia Jenkins solicitará una contraseña inicial de administrador. En Windows puede obtenerse desde PowerShell con:

```powershell
Get-Content "$env:USERPROFILE\.jenkins\secrets\initialAdminPassword"
```

Luego se debe completar la configuración inicial de Jenkins, instalar los plugins recomendados y crear un usuario administrador.

### Configuración del Job

Desde el panel principal de Jenkins:

1. Seleccionar **New Item**.
2. Ingresar un nombre para el job, por ejemplo `NoteApp`.
3. Seleccionar **Pipeline**.
4. En la configuración del pipeline seleccionar:
   - **Definition**: `Pipeline script from SCM`
   - **SCM**: `Git`
5. Configurar como repositorio:

   ```text
   https://github.com/sofiagoszko/NoteApp.git
   ```

6. En **Branches to build**, indicar la rama sobre la cual se ejecutará Jenkins.

Durante el desarrollo y prueba del pipeline se puede indicar una rama puntual, por ejemplo:

```text
*/feature/mi-rama
```

Una vez validado y mergeado el `Jenkinsfile`, el job puede configurarse para trabajar sobre:

```text
*/dev
```

Para desplegar PROD local desde Jenkins, la rama que corresponde es:

```text
*/main
```

En **Script Path** indicar:

```text
Jenkinsfile
```

Guardar y ejecutar el job con **Build now**.

### Configuración con Multibranch Pipeline

Otra opción es usar un **Multibranch Pipeline**. Esta configuración es útil cuando Jenkins debe detectar automáticamente ramas nuevas, ejecutar el `Jenkinsfile` de cada rama y mantener el historial separado por branch.

Desde el panel principal de Jenkins:

1. Seleccionar **New Item**.
2. Ingresar un nombre, por ejemplo `NoteApp Multibranch`.
3. Seleccionar **Multibranch Pipeline**.
4. En **Branch Sources**, agregar una fuente:
   - **GitHub** si está instalado el plugin de GitHub Branch Source.
   - **Git** si se configura el repositorio manualmente.
5. Configurar el repositorio:

   ```text
   https://github.com/sofiagoszko/NoteApp.git
   ```

6. Si el repositorio es privado, configurar credenciales de GitHub en Jenkins y seleccionarlas en **Credentials**.
7. En **Behaviors**, dejar habilitado el descubrimiento de ramas. Para este proyecto conviene que Jenkins pueda descubrir:
   - `feature/*`, `fix/*` y otras ramas de trabajo, para CI sin deploy.
   - `dev`, para CI y deploy DEV.
   - `main`, para CI y deploy PROD local.
8. En **Build Configuration**, indicar:

   ```text
   Mode: by Jenkinsfile
   Script Path: Jenkinsfile
   ```

9. Guardar y ejecutar **Scan Multibranch Pipeline Now**.

Jenkins va a crear un job interno por cada rama donde encuentre un `Jenkinsfile`.

### Escaneo periódico de GitHub

Además del webhook, el Multibranch Pipeline puede revisar GitHub periódicamente para detectar ramas nuevas o cambios aunque GitHub no haya podido llamar a Jenkins.

En la configuración del Multibranch Pipeline:

1. Abrir **Scan Multibranch Pipeline Triggers**.
2. Activar:

   ```text
   Periodically if not otherwise run
   ```

3. Elegir un intervalo razonable, por ejemplo:

   ```text
   5 minutes
   ```

   o:

   ```text
   15 minutes
   ```

Esta opción no reemplaza al webhook: el webhook dispara builds casi en tiempo real, mientras que el escaneo periódico funciona como respaldo para que Jenkins no quede desactualizado.

### GitHub Webhook con ngrok

Para que GitHub pueda avisarle a un Jenkins local cada vez que hay un push, Jenkins necesita una URL pública. Una opción para desarrollo es usar ngrok.

1. Iniciar Jenkins localmente en el puerto `8081`:

   ```bash
   java -jar Jenkins.war --httpPort=8081
   ```

2. En otra terminal, exponer Jenkins con ngrok:

   ```bash
   ngrok http 8081
   ```

3. Copiar la URL HTTPS que muestra ngrok, por ejemplo:

   ```text
   https://abc123.ngrok-free.app
   ```

4. En GitHub, entrar al repositorio y abrir:

   ```text
   Settings -> Webhooks -> Add webhook
   ```

5. Completar:

   ```text
   Payload URL: https://abc123.ngrok-free.app/github-webhook/
   Content type: application/json
   Events: Just the push event
   Active: checked
   ```

6. En Jenkins, asegurarse de que el job tenga habilitado el trigger:

   ```text
   GitHub hook trigger for GITScm polling
   ```

7. Guardar el webhook y probar con **Redeliver** desde GitHub o haciendo un push a la rama configurada.

Notas:

- La URL gratuita de ngrok cambia cada vez que se reinicia el túnel, salvo que se use un dominio reservado.
- Si cambia la URL de ngrok, hay que actualizar el `Payload URL` en GitHub.
- Jenkins debe estar levantado y el túnel ngrok activo para recibir el webhook.
