// Espera a que db, backend y frontend del stack respondan; si alguno falla, vuelca sus logs y corta el pipeline.
def healthCheck(String label, String project, String envFile, String backendPort, String frontendPort) {
    withEnv([
        "HC_LABEL=${label}", "HC_PROJECT=${project}", "HC_ENV_FILE=${envFile}",
        "HC_BACKEND_PORT=${backendPort}", "HC_FRONTEND_PORT=${frontendPort}"
    ]) {
        powershell '''
            $ErrorActionPreference = 'Stop'
            $compose = @('--env-file', $env:HC_ENV_FILE, '-p', $env:HC_PROJECT, '-f', 'backend/docker-compose.yaml', '-f', 'frontend/docker-compose.yml')

            docker compose @compose ps
            if ($LASTEXITCODE -ne 0) { throw "No se pudo consultar el stack $env:HC_LABEL." }

            $running = @(docker compose @compose ps --services --status running)
            foreach ($service in @('db', 'backend', 'frontend')) {
                if ($running -notcontains $service) {
                    docker compose @compose logs --tail=100
                    throw "El servicio $env:HC_LABEL $service no está ejecutándose."
                }
            }

            $dbContainer = docker compose @compose ps -q db
            if ([string]::IsNullOrWhiteSpace($dbContainer)) {
                docker compose @compose logs --tail=100 db
                throw "No se pudo identificar el contenedor MySQL $env:HC_LABEL."
            }

            $healthy = $false
            for ($attempt = 1; $attempt -le 30; $attempt++) {
                $status = docker inspect --format='{{.State.Health.Status}}' $dbContainer 2>$null
                if ($status -eq 'healthy') { $healthy = $true; break }
                Start-Sleep -Seconds 2
            }
            if (-not $healthy) {
                docker compose @compose logs --tail=100 db
                throw "MySQL $env:HC_LABEL no alcanzó el estado healthy."
            }

            $backendReady = $false
            for ($attempt = 1; $attempt -le 30; $attempt++) {
                try {
                    Invoke-WebRequest -Uri "http://127.0.0.1:$($env:HC_BACKEND_PORT)/actuator/health" -UseBasicParsing -TimeoutSec 10 | Out-Null
                    $backendReady = $true
                    break
                } catch {
                    Start-Sleep -Seconds 3
                }
            }
            if (-not $backendReady) {
                docker compose @compose logs --tail=100 backend
                throw "El backend $env:HC_LABEL no respondió correctamente por HTTP."
            }

            $frontendReady = $false
            for ($attempt = 1; $attempt -le 20; $attempt++) {
                try {
                    Invoke-WebRequest -Uri "http://localhost:$($env:HC_FRONTEND_PORT)/" -UseBasicParsing -TimeoutSec 10 | Out-Null
                    $frontendReady = $true
                    break
                } catch {
                    Start-Sleep -Seconds 3
                }
            }
            if (-not $frontendReady) {
                docker compose @compose logs --tail=100 frontend
                throw "El frontend $env:HC_LABEL no respondió correctamente."
            }

            Write-Host "Health check $env:HC_LABEL de NoteApp completado correctamente."
        '''
    }
}

pipeline {
    // El nodo seleccionado debe ejecutar Windows y tener Git, Docker, Java y Node.js en PATH.
    agent any

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        timestamps()
        timeout(time: 20, unit: 'MINUTES')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                bat '''@echo off
                    echo Commit construido:
                    git log -1 --pretty=format:"Hash: %%H%%nAutor: %%an%%nFecha: %%ad%%nMensaje: %%s%%n"
                '''
            }
        }

        stage('Backend Test') {
            steps {
                dir('backend') {
                    bat 'mvnw.cmd test'
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Frontend Validation') {
            steps {
                dir('frontend') {
                    bat '''@echo off
                        call npm.cmd ci
                        if errorlevel 1 exit /b %errorlevel%
                        rem Precarga jsdom/vitest una vez: con node_modules en frio los forks de Vitest superan su timeout fijo de 60s al arrancar.
                        node --input-type=module -e "await import('jsdom'); await import('vitest'); await import('@testing-library/react')"
                        if errorlevel 1 exit /b %errorlevel%
                        call npm.cmd run lint
                        if errorlevel 1 exit /b %errorlevel%
                        call npm.cmd run test:ci
                    '''
                    // Informativo: un aviso nuevo no debe frenar un deploy. El control bloqueante está en GitHub Actions.
                    bat(returnStatus: true, script: 'call npm.cmd audit --omit=dev --audit-level=high')
                    script {
                        // En dev/main el build se valida en Docker Build (el Dockerfile corre npm run build).
                        if (!['dev', 'main'].contains(env.BRANCH_NAME)) {
                            bat 'call npm.cmd run build'
                        }
                    }
                }
            }
        }

        stage('Configurar entorno Docker') {
            when {
                anyOf {
                    branch 'dev'
                    branch 'main'
                }
            }
            steps {
                script {
                    def isProd = env.BRANCH_NAME == 'main'
                    def envFile = isProd ? 'backend\\.env.prod' : 'backend\\.env.dev'
                    def mysqlDatabase = isProd ? 'noteapp_prod' : 'noteapp_dev'
                    def mysqlHostPort = isProd ? '3308' : '3307'
                    def backendHostPort = isProd ? '8082' : '8080'
                    def frontendHostPort = isProd ? '5174' : '5173'
                    def corsOrigins = "http://localhost:${frontendHostPort}"
                    // Distinto por ambiente: en localhost los navegadores comparten cookies entre puertos.
                    def authCookieName = isProd ? 'noteapp_prod_token' : 'noteapp_dev_token'
                    def jwtCredentialId = isProd ? 'noteapp-prod-jwt-secret' : 'noteapp-dev-jwt-secret'
                    def adminCredentialId = isProd ? 'noteapp-prod-admin-password' : 'noteapp-dev-admin-password'
                    def mysqlCredentialId = isProd ? 'noteapp-prod-mysql-root-password' : 'noteapp-dev-mysql-root-password'

                    withCredentials([
                        string(credentialsId: jwtCredentialId, variable: 'APP_JWT_SECRET'),
                        string(credentialsId: adminCredentialId, variable: 'APP_ADMIN_PASSWORD'),
                        string(credentialsId: mysqlCredentialId, variable: 'MYSQL_ROOT_PASSWORD')
                    ]) {
                        powershell """
                            \$ErrorActionPreference = 'Stop'
                            \$lines = @(
                                "APP_JWT_SECRET=\$env:APP_JWT_SECRET",
                                "MYSQL_ROOT_PASSWORD=\$env:MYSQL_ROOT_PASSWORD",
                                "MYSQL_DATABASE=${mysqlDatabase}",
                                "MYSQL_HOST_PORT=${mysqlHostPort}",
                                "BACKEND_HOST_PORT=${backendHostPort}",
                                "FRONTEND_HOST_PORT=${frontendHostPort}",
                                "APP_CORS_ALLOWED_ORIGINS=${corsOrigins}",
                                "APP_AUTH_COOKIE_NAME=${authCookieName}",
                                "APP_ADMIN_PASSWORD=\$env:APP_ADMIN_PASSWORD"
                            )
                            \$utf8NoBom = New-Object System.Text.UTF8Encoding(\$false)
                            [System.IO.File]::WriteAllText("${envFile}", (\$lines -join "`n") + "`n", \$utf8NoBom)
                            Write-Host "Archivo de entorno Docker generado para ${env.BRANCH_NAME}."
                        """
                    }
                }
            }
        }

        stage('Docker Build DEV') {
            when {
                branch 'dev'
            }
            steps {
                bat 'docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml build'
            }
        }

        stage('Stop Previous Version DEV') {
            when {
                branch 'dev'
            }
            steps {
                // No usa -v, por lo que conserva los datos de MySQL.
                bat(returnStatus: true, script: 'docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml down')
            }
        }

        stage('Deploy DEV') {
            when {
                branch 'dev'
            }
            steps {
                bat 'docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml up --no-build -d'
            }
        }

        stage('Health Check DEV') {
            when {
                branch 'dev'
            }
            steps {
                healthCheck('DEV', 'noteapp-dev', 'backend/.env.dev', '8080', '5173')
            }
        }

        stage('Docker Build PROD') {
            when {
                branch 'main'
            }
            steps {
                bat 'docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml build'
            }
        }

        stage('Stop Previous Version PROD') {
            when {
                branch 'main'
            }
            steps {
                // No usa -v, por lo que conserva los datos de MySQL.
                bat(returnStatus: true, script: 'docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml down')
            }
        }

        stage('Deploy PROD') {
            when {
                branch 'main'
            }
            steps {
                bat 'docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml up --no-build -d'
            }
        }

        stage('Health Check PROD') {
            when {
                branch 'main'
            }
            steps {
                healthCheck('PROD', 'noteapp-prod', 'backend/.env.prod', '8082', '5174')
            }
        }

        stage('GitHub Release PROD') {
            when {
                branch 'main'
            }
            steps {
                // Publica un Release (y su tag) sobre el commit desplegado, subiendo el patch del último Release.
                withCredentials([string(credentialsId: 'github-release-token', variable: 'GH_TOKEN')]) {
                    powershell '''
                        $ErrorActionPreference = 'Stop'
                        $repo = 'sofiagoszko/NoteApp'
                        $headers = @{
                            Authorization          = "Bearer $env:GH_TOKEN"
                            Accept                 = 'application/vnd.github+json'
                            'X-GitHub-Api-Version' = '2022-11-28'
                        }
                        $sha = (git rev-parse HEAD).Trim()

                        $latest = (Invoke-RestMethod -Headers $headers -Uri "https://api.github.com/repos/$repo/releases/latest").tag_name
                        $latestSha = (Invoke-RestMethod -Headers $headers -Uri "https://api.github.com/repos/$repo/commits/$latest").sha
                        if ($latestSha -eq $sha) {
                            Write-Host "El commit $sha ya está publicado como $latest. No se crea un Release nuevo."
                            return
                        }

                        if ($latest -notmatch '^v(\\d+)\\.(\\d+)\\.(\\d+)$') { throw "El último Release ($latest) no tiene formato vX.Y.Z." }
                        $next = "v$($Matches[1]).$($Matches[2]).$([int]$Matches[3] + 1)"

                        $body = @{
                            tag_name               = $next
                            target_commitish       = $sha
                            name                   = "NoteApp $next"
                            generate_release_notes = $true
                            make_latest            = 'true'
                        } | ConvertTo-Json

                        $release = Invoke-RestMethod -Method Post -Headers $headers -ContentType 'application/json' -Body $body -Uri "https://api.github.com/repos/$repo/releases"
                        Write-Host "Release $next publicado: $($release.html_url)"
                    '''
                }
            }
        }
    }

    post {
        success {
            script {
                if (env.BRANCH_NAME == 'dev') {
                    echo 'NoteApp fue validada y desplegada correctamente en DEV.'
                } else if (env.BRANCH_NAME == 'main') {
                    echo 'NoteApp fue validada y desplegada correctamente en PROD.'
                } else {
                    echo 'Rama validada correctamente. No se realizó deploy.'
                }
            }
        }
        failure {
            echo 'El pipeline de NoteApp falló durante una etapa de validación, construcción, despliegue o health check.'
        }
        always {
            script {
                if (env.BRANCH_NAME == 'dev') {
                    bat(returnStatus: true, script: 'docker compose --env-file backend/.env.dev -p noteapp-dev -f backend/docker-compose.yaml -f frontend/docker-compose.yml ps')
                } else if (env.BRANCH_NAME == 'main') {
                    bat(returnStatus: true, script: 'docker compose --env-file backend/.env.prod -p noteapp-prod -f backend/docker-compose.yaml -f frontend/docker-compose.yml ps')
                } else {
                    bat(returnStatus: true, script: 'docker ps')
                }
                bat(returnStatus: true, script: 'del /q backend\\.env.dev backend\\.env.prod 2>nul')
            }
        }
    }
}
