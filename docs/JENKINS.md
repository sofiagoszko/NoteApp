# Jenkins

[← Volver al README](../README.md)

El proyecto incluye un [`Jenkinsfile`](../Jenkinsfile) en la raíz del repositorio para ejecutar el pipeline de integración continua en Windows/Jenkins.

## Requisitos

Antes de iniciar Jenkins es necesario tener instalado:

- Java 21 o superior
- Docker Desktop
- Git
- Node.js
- npm

Docker Desktop debe estar iniciado antes de ejecutar el pipeline.

## Credenciales requeridas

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

## Etapas del pipeline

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

## Estrategia de ambientes y mejoras futuras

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

## Comandos Docker por ambiente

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

## Iniciar Jenkins localmente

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

## Configuración del Job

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

## Configuración con Multibranch Pipeline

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

## Escaneo periódico de GitHub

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

## GitHub Webhook con ngrok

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
