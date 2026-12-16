# NoteApp — Backend


## Estructura

```
backend/
├── Dockerfile                 ← build multi-stage 
├── docker-compose.yaml        ← DB (MySQL) + backend
├── .dockerignore
├── pom.xml
├── mvnw / mvnw.cmd            ← Maven wrapper 
└── src/
    ├── main/
    │   ├── java/com/hirelens/noteapp/
    │   │   ├── NoteappApplication.java
    │   │   ├── config/            ← SecurityConfig, DataInitializer, JwtProperties, RateLimitProperties, AuthCookieProperties
    │   │   ├── controllers/       ← NoteController, UserController
    │   │   ├── dto/                ← NoteDTO*, UserDTO*, LoginRequest, AuthResponse, PageResponse
    │   │   ├── enums/              ← Role
    │   │   ├── exceptions/         ← GlobalExceptionHandler, BusinessException (400),
    │   │   │                          ResourceNotFoundException (404), InvalidCredentialsException (401)
    │   │   ├── mappers/            ← NoteMapper
    │   │   ├── models/             ← Note, User (entidades JPA), FieldLimits
    │   │   ├── repositories/       ← NoteRepository, UserRepository
    │   │   ├── responses/          ← Response
    │   │   ├── security/           ← JwtService, AuthCookieService, CookieTokenFilter,
    │   │   │                          RateLimitFilter, ClientIpResolver, ErrorResponseWriter,
    │   │   │                          AuthorizationService (@authz), RestAuthenticationEntryPoint,
    │   │   │                          RestAccessDeniedHandler
    │   │   └── services/           ← NoteService, UserService
    │   └── resources/
    │       ├── application.properties           ← generado localmente (gitignored)
    │       └── application.properties.example   ← plantilla
    └── test/
        ├── java/com/hirelens/noteapp/
        │   ├── NoteappApplicationTests.java
        │   ├── services/           ← NoteServiceTest, UserServiceTest (unitarios con Mockito)
        │   ├── controllers/        ← NoteControllerTest, UserControllerTest (MockMvc + JWT simulado)
        │   ├── security/           ← JwtServiceTest, AuthIntegrationTest, CookieSessionTest, *RateLimitTest
        │   └── integration/        ← BackendIntegrationTest, ErrorHandlingIntegrationTest (@SpringBootTest)
        └── resources/
            └── application.properties           ← perfil de test: H2 en memoria, secreto JWT de test
```

## Dependencias

| Herramienta / librería | Versión |
|---|---|
| Java (JDK) | 21 |
| Maven | 3.9 (via `mvnw`, no requiere instalación) |
| Spring Boot | 4.0.5 |
| Spring Boot Starter Web MVC | 4.0.5 |
| Spring Boot Starter Data JPA | 4.0.5 |
| Spring Boot Starter Security | 4.0.5 |
| Spring Boot Starter OAuth2 Resource Server | 4.0.5 |
| Spring Boot Starter Validation | 4.0.5 |
| Bucket4j (`bucket4j_jdk17-core`) | 8.19.0 |
| Caffeine | (gestionada por el BOM) |
| MySQL Connector/J | 9.x |
| Lombok | 1.18.x |
| MySQL (motor de base de datos) | 8.0 |
| H2 | test — base en memoria |

Definidas en [`pom.xml`](pom.xml). El paquete base de la aplicación es `com.hirelens.noteapp`.

## Cómo levantarlo

### Opción A — Manual 

1. Crear la base de datos:
   ```sql
   CREATE DATABASE noteapp CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. Crear la configuración local a partir de la plantilla (copiarla entera: hay propiedades obligatorias):
   ```bash
   cp src/main/resources/application.properties.example src/main/resources/application.properties
   ```
   y completar al menos:
   ```properties
   spring.datasource.username=TU_USUARIO
   spring.datasource.password=TU_PASSWORD

   # Obligatorio, no tiene valor por defecto: mínimo 32 caracteres. Generá uno con:  openssl rand -base64 48
   app.jwt.secret=UN_SECRETO_LARGO_Y_ALEATORIO_DE_32_O_MAS_CHARS
   ```
3. Arrancar:
   ```bash
   ./mvnw spring-boot:run
   ```

El backend queda disponible en `http://localhost:8080`.

### Autenticación

El JWT (1 hora, `app.jwt.expiration`) viaja en una cookie `HttpOnly` que setean `POST /api/users/login` y `/register`.
Las escrituras requieren además el header `X-XSRF-TOKEN`. También se acepta `Authorization: Bearer <token>` para
clientes que no son navegadores. El detalle está en el [README principal](../README.md#autenticación).

Orden de los filtros: `CorsFilter` → `RateLimitFilter` → `CsrfFilter` → `CookieTokenFilter` → bearer token.
`CookieTokenFilter` **tiene que ir después de `CsrfFilter`**: Spring Security omite CSRF cuando la petición ya trae un
bearer token, así que adelantarlo dejaría sin protección a las peticiones con cookie.

### Variables de configuración

| Variable | Default | Uso |
|---|---|---|
| `APP_JWT_SECRET` | — (obligatoria) | clave HS256, mínimo 32 caracteres |
| `APP_JWT_EXPIRATION` | `1h` | duración del token y de la cookie |
| `APP_AUTH_COOKIE_NAME` | `noteapp_token` | distinto por ambiente: `localhost` comparte cookies entre puertos |
| `APP_AUTH_COOKIE_SECURE` | `true` | `false` solo para `http://` fuera de `localhost` |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | orígenes permitidos, separados por coma |
| `APP_PAGE_SIZE_DEFAULT` / `APP_PAGE_SIZE_MAX` | `12` / `50` | paginación |
| `APP_RATELIMIT_{LOGIN,REGISTER,GLOBAL}_CAPACITY` | `5` / `10` / `100` | intentos por ventana e IP |
| `APP_RATELIMIT_{LOGIN,REGISTER,GLOBAL}_WINDOW` | `15m` / `1h` / `1m` | ventana |
| `APP_RATELIMIT_TRUST_PROXY_HEADERS` | `false` (`true` en Compose) | usar `X-Real-IP`; solo detrás de un proxy que lo sobrescriba |
| `APP_ADMIN_PASSWORD` | vacía | si se define, crea `admin@noteapp.com` |

### Opción B — Docker Compose

El backend y el frontend se levantan juntos desde la raíz del repo; ver
[Docker Compose en el README principal](../README.md#docker-compose). Para levantar solo MySQL y la API:

```bash
cp backend/.env.dev.example backend/.env.dev    # y completar los secretos
docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml up --build -d
```

Si falta `APP_JWT_SECRET` o `MYSQL_ROOT_PASSWORD`, Compose corta antes de crear los contenedores.

- **`db`**: MySQL 8 en `127.0.0.1:3307`, con datos en el volumen `noteapp-db-data`.
- **`backend`**: la API en `http://127.0.0.1:8080`, conectada a `db` por la red `noteapp-network`.

Para detener:
```bash
docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml down   # agregar -v BORRA los datos
```

## Usuario administrador

Solo se crea si está definida la variable `APP_ADMIN_PASSWORD`. Si no, no se siembra ningún admin.

| Campo | Valor |
|---|---|
| Email | `admin@noteapp.com` |
| Password | el valor de `APP_ADMIN_PASSWORD` |
| Rol | `ADMIN` |

## Pruebas

```bash
./mvnw test
```

Corren contra **H2 en memoria** (`src/test/resources/application.properties`), con su propio secreto
JWT de test: **no necesitan MySQL, ni `application.properties` local, ni `APP_JWT_SECRET`**.

| Paquete | Tipo | Cubre |
|---|---|---|
| `services/` | unitario (Mockito) | reglas de `UserService` (registro, validaciones, `authenticate`) y `NoteService` (CRUD, filtro por dueño) |
| `controllers/` | slice (`@SpringBootTest` + `MockMvc` + `SecurityMockMvcRequestPostProcessors.jwt()`) | contratos HTTP, códigos de estado, forma de `AuthResponse`, 401 sin token, 403 fuera de tu path |
| `security/` | integración | emisión/validación del JWT (`JwtServiceTest`), `@authz.isSelfOrAdmin` y rol `ADMIN` (`AuthIntegrationTest`), cookie y CSRF (`CookieSessionTest`), rate limiting por IP (`RateLimitTest`, `UntrustedProxyRateLimitTest`) |
| `integration/` | end-to-end (`@SpringBootTest`) | registro → login → crear/listar/editar/archivar; acceso cruzado entre usuarios (403 por path ajeno, 404 por nota que no es tuya); paginación; errores sin detalles internos (`ErrorHandlingIntegrationTest`) |

Ejecutar una sola clase o método:

```bash
./mvnw test -Dtest=AuthIntegrationTest
./mvnw test -Dtest=NoteControllerTest#getNoteByIdReturnsNoteForUser
```

