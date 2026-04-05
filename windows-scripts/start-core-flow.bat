@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
for %%I in ("%SCRIPT_DIR%..") do set "ROOT=%%~fI"

call "%SCRIPT_DIR%set-env.bat"

echo =============================================
echo  Starting Core Flow Only
echo  This starts just the services used for:
echo  login ^> create listing ^> upload media ^> enquiry ^> visit ^> purchase journey
echo =============================================
echo.
echo Required infra before this:
echo  - PostgreSQL 18 running on localhost:5433
echo  - Redis running on localhost:6379
echo.

start "user-service :8081" cmd /k "cd /d %ROOT%\backend\user-service && call \"%SCRIPT_DIR%set-env.bat\" && mvn spring-boot:run"
echo [  ] user-service starting...
timeout /t 6 /nobreak >nul

start "property-service :8082" cmd /k "cd /d %ROOT%\backend\property-service && call \"%SCRIPT_DIR%set-env.bat\" && mvn spring-boot:run"
echo [  ] property-service starting...
timeout /t 6 /nobreak >nul

start "media-service :8083" cmd /k "cd /d %ROOT%\backend\media-service && call \"%SCRIPT_DIR%set-env.bat\" && mvn spring-boot:run"
echo [  ] media-service starting...
timeout /t 6 /nobreak >nul

start "enquiry-service :8085" cmd /k "cd /d %ROOT%\backend\enquiry-service && call \"%SCRIPT_DIR%set-env.bat\" && mvn spring-boot:run"
echo [  ] enquiry-service starting...
timeout /t 6 /nobreak >nul

start "visit-service :8087" cmd /k "cd /d %ROOT%\backend\visit-service && call \"%SCRIPT_DIR%set-env.bat\" && mvn spring-boot:run"
echo [  ] visit-service starting...
timeout /t 6 /nobreak >nul

start "React Web :5173" cmd /k "cd /d %ROOT%\frontend\web && if not exist node_modules npm install && npm run dev -- --host"
echo [  ] web app starting...

echo.
echo =============================================
echo  Core flow stack launched
echo  Web app:  http://localhost:5173
echo  Services: 8081, 8082, 8083, 8085, 8087
echo  Optional:
echo   - Add api-gateway/admin only if you need admin UI
echo   - Kafka is no longer required for this core flow
echo =============================================
pause
