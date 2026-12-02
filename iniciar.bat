@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul
title Athenaeum - Iniciar Sistema de Biblioteca

echo.
echo ===============================================================================
echo                  ATHENAEUM - SISTEMA DE GESTION DE BIBLIOTECA
echo ===============================================================================
echo.

:: Ubicarse en la carpeta raiz del proyecto
cd /d "%~dp0"

:: -------------------------------------------------------------------------------
:: [1/5] VERIFICAR CONFIGURACION .env Y POSTGRESQL
:: -------------------------------------------------------------------------------
echo [1/5] Verificando configuracion y base de datos PostgreSQL...

if not exist "biblioteca-backend\.env" (
    echo       [ERROR] No se encontro el archivo "biblioteca-backend\.env".
    echo       Crea ese archivo con DB_URL, DB_USER, DB_PASSWORD y JWT_SECRET.
    echo.
    pause
    exit /b 1
)

set "DB_TARGET="
for /f "usebackq tokens=1,* delims==" %%A in ("biblioteca-backend\.env") do (
    if /i "%%A"=="DB_URL" set "DB_TARGET=%%B"
)
echo       [OK] Archivo .env detectado.
if defined DB_TARGET echo       [OK] Base de datos configurada: !DB_TARGET!

powershell -NoProfile -Command "$c = New-Object System.Net.Sockets.TcpClient; try { $c.Connect('127.0.0.1', 5432); $c.Close(); exit 0 } catch { exit 1 }"
if !errorlevel! equ 0 goto :pg_ok

echo       [*] Puerto 5432 inactivo. Intentando iniciar servicio de PostgreSQL...
powershell -NoProfile -Command "Start-Service *postgres* -ErrorAction SilentlyContinue" >nul 2>&1
ping -n 3 127.0.0.1 >nul
powershell -NoProfile -Command "$c = New-Object System.Net.Sockets.TcpClient; try { $c.Connect('127.0.0.1', 5432); $c.Close(); exit 0 } catch { exit 1 }"
if !errorlevel! equ 0 goto :pg_started

echo       [ERROR] PostgreSQL no esta respondiendo en localhost:5432.
echo       Abre Servicios de Windows o pgAdmin e inicia el servicio de PostgreSQL.
echo.
pause
exit /b 1

:pg_started
echo       [OK] Servicio de PostgreSQL iniciado correctamente.
goto :step_java

:pg_ok
echo       [OK] PostgreSQL activo y respondiendo en el puerto 5432.

:step_java
echo.
:: -------------------------------------------------------------------------------
:: [2/5] VERIFICAR JAVA JDK 17+
:: -------------------------------------------------------------------------------
echo [2/5] Verificando entorno Java JDK 17 o superior...

set "DETECTED_JAVA_HOME="
set "TMP_JAVA=%TEMP%\athenaeum_java_home.tmp"
del /f /q "%TMP_JAVA%" >nul 2>&1

powershell -NoProfile -ExecutionPolicy Bypass -Command "$candidates = @(); $roots = @('C:\Program Files\Microsoft', 'C:\Program Files\Eclipse Adoptium', 'C:\Program Files\Java', 'C:\Program Files\AdoptOpenJDK', 'C:\Program Files\Zulu'); foreach ($r in $roots) { if (Test-Path $r) { Get-ChildItem $r -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -match 'jdk-?(17|21)' } | Sort-Object Name -Descending | ForEach-Object { $candidates += $_.FullName } } }; if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }; $w = (Get-Command java -ErrorAction SilentlyContinue).Source; if ($w) { $candidates += (Split-Path (Split-Path $w -Parent) -Parent) }; foreach ($c in ($candidates | Select-Object -Unique)) { $exe = Join-Path $c 'bin\java.exe'; if (Test-Path $exe) { $out = (& $exe -version 2>&1) -join ' '; if ($out -match 'version .(\d+)') { if ([int]$Matches[1] -ge 17) { $c; break } } } }" > "%TMP_JAVA%" 2>nul

if exist "%TMP_JAVA%" (
    set /p DETECTED_JAVA_HOME=<"%TMP_JAVA%"
    del /f /q "%TMP_JAVA%" >nul 2>&1
)

if not defined DETECTED_JAVA_HOME (
    echo       [ERROR] No se encontro Java JDK 17 o superior instalado.
    echo       Instala Microsoft OpenJDK 17+ o Eclipse Temurin 17+ e intenta de nuevo.
    echo.
    pause
    exit /b 1
)

set "JAVA_HOME=!DETECTED_JAVA_HOME!"
set "PATH=!JAVA_HOME!\bin;!PATH!"
echo       [OK] JDK compatible detectado: !JAVA_HOME!
echo.

:: -------------------------------------------------------------------------------
:: [3/5] VERIFICAR NODE.JS Y DEPENDENCIAS DEL FRONTEND
:: -------------------------------------------------------------------------------
echo [3/5] Verificando Node.js y dependencias del Frontend...

where npm >nul 2>&1
if !errorlevel! neq 0 (
    echo       [ERROR] No se encontro Node.js o npm en el sistema.
    echo       Instala Node.js LTS desde https://nodejs.org
    echo.
    pause
    exit /b 1
)

if not exist "biblioteca-frontend\node_modules\" (
    echo       [*] Instalando paquetes del Frontend por primera vez...
    pushd "biblioteca-frontend"
    call npm install
    if !errorlevel! neq 0 (
        popd
        echo       [ERROR] Fallo la instalacion de dependencias de Node.js.
        echo.
        pause
        exit /b 1
    )
    popd
)
echo       [OK] Dependencias del Frontend listas.
echo.

:: -------------------------------------------------------------------------------
:: [4/5] LEVANTAR BACKEND :8080 Y FRONTEND :4200
:: -------------------------------------------------------------------------------
echo [4/5] Iniciando servidores...

call :check_http "http://localhost:8080/api/v1/salud"
if !HTTP_OK! equ 1 goto :backend_ya_activo
start "Athenaeum - Backend" /D "%~dp0biblioteca-backend" cmd /k "title Athenaeum - Backend :8080 && mvnw.cmd spring-boot:run"
echo       [*] Backend Spring Boot iniciado en ventana independiente :8080.
goto :check_frontend_start

:backend_ya_activo
echo       [OK] Backend ya estaba activo en http://localhost:8080

:check_frontend_start
call :check_http "http://localhost:4200"
if !HTTP_OK! equ 1 goto :frontend_ya_activo
start "Athenaeum - Frontend" /D "%~dp0biblioteca-frontend" cmd /k "title Athenaeum - Frontend :4200 && npm start"
echo       [*] Frontend Angular iniciado en ventana independiente :4200.
goto :esperar_servidores

:frontend_ya_activo
echo       [OK] Frontend ya estaba activo en http://localhost:4200

:: -------------------------------------------------------------------------------
:: [5/5] ESPERAR VERIFICACION REAL DE AMBOS SERVICIOS
:: -------------------------------------------------------------------------------
:esperar_servidores
echo.
echo [5/5] Comprobando estado de los servicios. Puede tardar entre 10 y 35 segundos...
set "BACKEND_OK=0"
set "FRONTEND_OK=0"
set /a INTENTOS=0

:esperar_loop
set /a INTENTOS+=1

if "!BACKEND_OK!"=="0" (
    call :check_http "http://localhost:8080/api/v1/salud"
    if !HTTP_OK! equ 1 set "BACKEND_OK=1"
)

if "!FRONTEND_OK!"=="0" (
    call :check_http "http://localhost:4200"
    if !HTTP_OK! equ 1 set "FRONTEND_OK=1"
)

if "!BACKEND_OK!"=="1" if "!FRONTEND_OK!"=="1" goto :servidores_listos
if !INTENTOS! geq 45 goto :inicio_incompleto

<nul set /p="."
ping -n 3 127.0.0.1 >nul
goto :esperar_loop

:inicio_incompleto
echo.
echo.
echo ===============================================================================
echo                        ATENCION: INICIO INCOMPLETO
echo ===============================================================================
if "!BACKEND_OK!"=="1" (
    echo   [OK]    Backend  : http://localhost:8080
) else (
    echo   [ERROR] Backend  : No respondio en el puerto 8080. Revisa la ventana Backend.
)
if "!FRONTEND_OK!"=="1" (
    echo   [OK]    Frontend : http://localhost:4200
) else (
    echo   [ERROR] Frontend : No respondio en el puerto 4200. Revisa la ventana Frontend.
)
echo ===============================================================================
echo.
pause
exit /b 1

:servidores_listos
echo.
echo.
echo [*] Ambos servicios estan en linea. Abriendo Athenaeum en el navegador...
start "" "http://localhost:4200"

echo.
echo ===============================================================================
echo                         ATHENAEUM LISTO Y OPERATIVO
echo ===============================================================================
echo.
echo   Aplicacion Web : http://localhost:4200
echo   API Backend    : http://localhost:8080/api/v1/salud
if defined DB_TARGET echo   Base de Datos  : !DB_TARGET!
echo.
echo   Acceso:
echo     - Lector demo    : Usa el boton "Probar como lector" en la pantalla de login.
echo     - Administrador  : Usa el correo y clave configurados en biblioteca-backend\.env
echo.
echo   Para apagar los servidores limpiamente, ejecuta "detener.bat".
echo ===============================================================================
echo.
pause
endlocal
exit /b 0

:: Subrutina segura para comprobar HTTP 200 sin pipelines en bloques if
:check_http
set "HTTP_OK=0"
set "HTTP_CODE=000"
for /f "delims=" %%C in ('curl.exe -s --max-time 2 -o nul -w "%%{http_code}" "%~1" 2^>nul') do set "HTTP_CODE=%%C"
if "!HTTP_CODE!"=="200" set "HTTP_OK=1"
exit /b 0