@echo off
setlocal EnableDelayedExpansion
title FraudGuard - Isolated Demo Sandbox (Port 8081)

echo ============================================================
echo   FRAUDGUARD: Isolated Demo Sandbox Launcher
echo   Port 8081 - In-Memory H2 Sandbox (Not Connected to Main DB)
echo ============================================================
echo.

:: 1. Detect JAVA_HOME
if "%JAVA_HOME%"=="" (
    for /f "tokens=*" %%i in ('where java 2^>nul') do (
        set "JAVA_BIN=%%~dpi"
        set "JAVA_HOME=!JAVA_BIN:\bin\=!"
        goto :java_found
    )
)
:java_found
if "%JAVA_HOME%"=="" (
    echo [ERROR] JAVA_HOME is not set and Java JDK was not found.
    pause
    exit /b 1
)
echo [OK] Using JAVA_HOME: %JAVA_HOME%

:: 2. Detect CATALINA_HOME
if "%CATALINA_HOME%"=="" (
    if exist "C:\Servers\Tomcat" (
        set "CATALINA_HOME=C:\Servers\Tomcat"
    ) else if exist "C:\apache-tomcat" (
        set "CATALINA_HOME=C:\apache-tomcat"
    ) else (
        echo [ERROR] CATALINA_HOME is not set and C:\Servers\Tomcat was not found.
        pause
        exit /b 1
    )
)

:: 3. Configure isolated CATALINA_BASE for Demo Sandbox on port 8081
set "APP_DIR=%~dp0"
set "CATALINA_BASE=%CATALINA_HOME%Demo"

if not exist "%CATALINA_BASE%\conf\server.xml" (
    echo [INFO] Creating isolated Tomcat Demo Base at %CATALINA_BASE%...
    mkdir "%CATALINA_BASE%" >nul 2>&1
    mkdir "%CATALINA_BASE%\conf" >nul 2>&1
    mkdir "%CATALINA_BASE%\logs" >nul 2>&1
    mkdir "%CATALINA_BASE%\temp" >nul 2>&1
    mkdir "%CATALINA_BASE%\webapps" >nul 2>&1
    mkdir "%CATALINA_BASE%\work" >nul 2>&1
    xcopy /s /e /y /q "%CATALINA_HOME%\conf\*" "%CATALINA_BASE%\conf\" >nul
    powershell -NoProfile -Command "$s = Get-Content '%CATALINA_BASE%\conf\server.xml' -Raw; $s = $s -replace 'port=\"8080\"', 'port=\"8081\"' -replace 'port=\"8005\"', 'port=\"8006\"'; Set-Content '%CATALINA_BASE%\conf\server.xml' $s -Encoding UTF8"
)

:: 4. Build if needed and deploy fresh exploded webapp
if not exist "%APP_DIR%target\fraudguard\WEB-INF\web.xml" (
    echo [INFO] Building FraudGuard with Maven...
    cd /d "%APP_DIR%"
    call mvn compile war:exploded -DskipTests
)
if exist "%CATALINA_BASE%\webapps\fraudguard" rmdir /s /q "%CATALINA_BASE%\webapps\fraudguard"
xcopy /s /e /y /q "%APP_DIR%target\fraudguard\*" "%CATALINA_BASE%\webapps\fraudguard\" >nul
echo [OK] Deployed isolated demo build to %CATALINA_BASE%\webapps\fraudguard

:: 5. Configure Isolated Demo Mode environment variables (process-local only)
set "APP_ENV=demo"
set "DEMO_MODE=true"
set "DB_ALLOW_FALLBACK=true"
set "SECURE_COOKIES=false"
set "MAIN_SITE_URL=http://localhost:8080/fraudguard/"
set "DEMO_SITE_URL=http://localhost:8081/fraudguard/"

:: 6. Check if already running on 8081
curl.exe -s -o NUL http://localhost:8081/fraudguard/ >nul 2>&1
if %ERRORLEVEL% equ 0 (
    echo [INFO] Demo Sandbox is ALREADY RUNNING on http://localhost:8081/fraudguard/
    start http://localhost:8081/fraudguard/
    goto :done
)

echo [INFO] Launching Tomcat Demo Sandbox on port 8081...
cd /d "%CATALINA_HOME%\bin"
start "Tomcat - FraudGuard DEMO SANDBOX (8081)" cmd /k "title Tomcat - FraudGuard DEMO SANDBOX (8081) && catalina.bat run"

set /a attempts=0
:wait_loop
ping 127.0.0.1 -n 3 >nul
curl.exe -s -o NUL http://localhost:8081/fraudguard/ >nul 2>&1
if %ERRORLEVEL% equ 0 goto :started
set /a attempts+=1
if %attempts% lss 12 goto :wait_loop

:started
echo.
echo ============================================================
echo   [SUCCESS] FRAUDGUARD DEMO SANDBOX IS RUNNING
echo ============================================================
echo.
echo   Demo URL:      http://localhost:8081/fraudguard/
echo   Demo Login:    http://localhost:8081/fraudguard/login
echo   Main App URL:  http://localhost:8080/fraudguard/
echo.
echo   Isolated H2 in-memory data only - not connected to MySQL.
echo   To stop the demo server, run: stop-demo.bat
echo ============================================================
start http://localhost:8081/fraudguard/

:done
echo.
pause
