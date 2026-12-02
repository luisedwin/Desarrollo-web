@echo off
setlocal
chcp 65001 >nul
title Athenaeum - Detener Sistema de Biblioteca

echo.
echo ===============================================================================
echo                ATHENAEUM - DETENER SERVIDORES DE BIBLIOTECA
echo ===============================================================================
echo.
echo [*] Deteniendo servidores en los puertos 8080 y 4200...
echo.

powershell -NoProfile -ExecutionPolicy Bypass -Command "$ports = @(8080, 4200); $pids = Get-NetTCPConnection -LocalPort $ports -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique; if ($pids) { foreach ($p in $pids) { $proc = Get-Process -Id $p -ErrorAction SilentlyContinue; $name = if ($proc) { $proc.ProcessName } else { 'proceso' }; Write-Host ('  - Deteniendo ' + $name + ' PID ' + $p); Stop-Process -Id $p -Force -ErrorAction SilentlyContinue } } else { Write-Host '  - No se detectaron servidores activos en los puertos 8080 o 4200.' }; Get-Process cmd -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -like 'Athenaeum - Backend*' -or $_.MainWindowTitle -like 'Athenaeum - Frontend*' } | ForEach-Object { Write-Host ('  - Cerrando consola: ' + $_.MainWindowTitle); Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue }"

echo.
echo [OK] Sistema detenido correctamente.
echo.
pause
endlocal
exit /b 0