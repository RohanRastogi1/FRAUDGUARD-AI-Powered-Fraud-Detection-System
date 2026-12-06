@echo off
title FraudGuard - Stop Demo Sandbox (8081)

echo ============================================================
echo   FRAUDGUARD: Stopping Isolated Demo Sandbox (Port 8081)
echo ============================================================

powershell -NoProfile -Command "$p = (Get-NetTCPConnection -LocalPort 8081 -ErrorAction SilentlyContinue).OwningProcess; if ($p) { Stop-Process -Id $p -Force -ErrorAction SilentlyContinue }" >nul 2>&1
ping 127.0.0.1 -n 2 >nul

curl.exe -s -o NUL http://localhost:8081/fraudguard/ >nul 2>&1
if %ERRORLEVEL% equ 0 (
    echo [WARNING] Port 8081 is still responding. Check open Tomcat windows.
) else (
    echo [SUCCESS] Demo Sandbox on port 8081 has been stopped.
)
echo.
pause
