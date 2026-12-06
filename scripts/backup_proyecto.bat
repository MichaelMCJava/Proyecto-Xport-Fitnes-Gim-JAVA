@echo off
REM Backup del proyecto Xport Fitness Gym -> C:\Backups\XportFitnessGym\*.zip (sin target\ ni .git\)
REM Uso: scripts\backup_proyecto.bat   (o desde el Programador de Tareas)
setlocal

powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0backup_proyecto.ps1" %*
set RESULTADO=%ERRORLEVEL%

if %RESULTADO% neq 0 (
    echo [ERROR] El backup fallo con codigo %RESULTADO%.
) else (
    echo [OK] Backup finalizado.
)

endlocal & exit /b %RESULTADO%
