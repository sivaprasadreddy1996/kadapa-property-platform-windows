@echo off
call set-env.bat
set ROOT=%CD%\..

echo =============================================
echo  Starting 13 Spring Boot Microservices
echo  Each opens in its own window
echo =============================================
echo.

start "user-service :8081" cmd /k "cd /d %ROOT%\backend\user-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] user-service starting...
timeout /t 8 /nobreak >nul

start "property-service :8082" cmd /k "cd /d %ROOT%\backend\property-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] property-service starting...
timeout /t 6 /nobreak >nul

start "media-service :8083" cmd /k "cd /d %ROOT%\backend\media-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] media-service starting...
timeout /t 6 /nobreak >nul

start "enquiry-service :8085" cmd /k "cd /d %ROOT%\backend\enquiry-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] enquiry-service starting...
timeout /t 6 /nobreak >nul

start "notification-service :8086" cmd /k "cd /d %ROOT%\backend\notification-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] notification-service starting...
timeout /t 6 /nobreak >nul

start "visit-service :8087" cmd /k "cd /d %ROOT%\backend\visit-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] visit-service starting...
timeout /t 6 /nobreak >nul

start "payment-service :8088" cmd /k "cd /d %ROOT%\backend\payment-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] payment-service starting...
timeout /t 6 /nobreak >nul

start "alert-service :8089" cmd /k "cd /d %ROOT%\backend\alert-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] alert-service starting...
timeout /t 6 /nobreak >nul

start "analytics-service :8090" cmd /k "cd /d %ROOT%\backend\analytics-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] analytics-service starting...
timeout /t 6 /nobreak >nul

start "review-service :8091" cmd /k "cd /d %ROOT%\backend\review-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] review-service starting...
timeout /t 6 /nobreak >nul

start "audit-service :8092" cmd /k "cd /d %ROOT%\backend\audit-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] audit-service starting...
timeout /t 6 /nobreak >nul

start "search-service :8084" cmd /k "cd /d %ROOT%\backend\search-service && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] search-service starting...
timeout /t 10 /nobreak >nul

echo.
echo Waiting 30 seconds for services to initialize before starting gateway...
timeout /t 30 /nobreak

start "api-gateway :8080" cmd /k "cd /d %ROOT%\backend\api-gateway && call %CD%\set-env.bat && mvn spring-boot:run"
echo [  ] api-gateway starting...

echo.
echo =============================================
echo  All services launched!
echo  Wait ~60 seconds for startup to complete.
echo  Then run: check-health.bat
echo =============================================
pause
