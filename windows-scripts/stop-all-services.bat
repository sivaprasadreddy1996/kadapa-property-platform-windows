@echo off
echo Stopping all Spring Boot (Java) processes...
taskkill /F /IM java.exe /T >nul 2>&1
echo [OK] All Java services stopped.
pause
