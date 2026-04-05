@REM ============================================================
@REM  Kadapa Property Platform — Windows Setup Scripts
@REM  Save each section as the filename shown above it
@REM ============================================================


@REM ============================================================
@REM  FILE 1: set-env.bat
@REM  Run this FIRST in every terminal before starting services
@REM  Usage: set-env.bat
@REM ============================================================

@echo off
set DB_HOST=localhost
set DB_PORT=5433
set DB_URL=jdbc:postgresql://%DB_HOST%:%DB_PORT%/kadapa_property
set DB_USER=postgres
set DB_PASS=postgres
set REDIS_HOST=localhost
set REDIS_PORT=6379
set KAFKA_BROKERS=localhost:9092
set ELASTICSEARCH_URL=http://localhost:9200
set JWT_SECRET=kadapa-property-super-secret-key-min-32-chars-long
set MSG91_AUTH_KEY=DEMO
set MSG91_TEMPLATE_ID=DEMO
set MSG91_SENDER_ID=KADPRO
set R2_ACCESS_KEY=demo
set R2_SECRET_KEY=demo
set R2_ENDPOINT=https://demo.r2.cloudflarestorage.com
set R2_BUCKET=kadapa-media
set R2_PUBLIC_URL=http://localhost:8083/media
set RAZORPAY_KEY_ID=rzp_test_DEMO
set RAZORPAY_SECRET=DEMO
echo Environment variables set successfully.


@REM ============================================================
@REM  FILE 2: start-infra.bat
@REM  Starts PostgreSQL, Redis, Kafka
@REM  Run this ONCE before starting services
@REM  Usage: start-infra.bat
@REM ============================================================

@echo off
echo Starting infrastructure...

echo [1/3] Starting PostgreSQL...
net start postgresql-x64-18
if %errorlevel% neq 0 (
    echo PostgreSQL may already be running or service name differs.
    echo Try: net start postgresql-x64-18 OR check Services app
)

echo [2/3] Starting Redis (Memurai)...
net start Memurai
if %errorlevel% neq 0 (
    echo Memurai may already be running.
)

echo [3/3] Starting Kafka...
echo Kafka must be started manually - see start-kafka.bat
echo.
echo Infrastructure started. Check for any errors above.
pause


@REM ============================================================
@REM  FILE 3: start-kafka.bat
@REM  Run in its OWN terminal window - keep it open
@REM  IMPORTANT: Edit KAFKA_HOME path to match your install
@REM  Usage: start-kafka.bat
@REM ============================================================

@echo off
set KAFKA_HOME=C:\kafka\kafka_2.13-3.7.0
if not exist "%KAFKA_HOME%" (
    echo ERROR: Kafka not found at %KAFKA_HOME%
    echo Please edit this file and set KAFKA_HOME to your Kafka folder
    pause
    exit /b 1
)
echo Starting Kafka from %KAFKA_HOME%...
cd /d %KAFKA_HOME%
bin\windows\kafka-server-start.bat config\kraft\server.properties


@REM ============================================================
@REM  FILE 4: setup-kafka.bat
@REM  Run ONCE to format Kafka storage (KRaft mode - no Zookeeper)
@REM  Run BEFORE start-kafka.bat for the very first time
@REM  Usage: setup-kafka.bat
@REM ============================================================

@echo off
set KAFKA_HOME=C:\kafka\kafka_2.13-3.7.0
if not exist "%KAFKA_HOME%" (
    echo ERROR: Kafka not found at %KAFKA_HOME%
    pause
    exit /b 1
)
cd /d %KAFKA_HOME%
echo Generating Kafka cluster ID...
for /f %%i in ('bin\windows\kafka-storage.bat random-uuid') do set CLUSTER_ID=%%i
echo Cluster ID: %CLUSTER_ID%
echo Formatting Kafka storage...
bin\windows\kafka-storage.bat format -t %CLUSTER_ID% -c config\kraft\server.properties
echo Done! Now run start-kafka.bat
pause


@REM ============================================================
@REM  FILE 5: start-all-services.bat
@REM  Starts all 13 Spring Boot microservices
@REM  Each opens in its own CMD window
@REM  Run set-env.bat FIRST then run this
@REM  Usage: start-all-services.bat
@REM ============================================================

@echo off
call set-env.bat
set ROOT=%CD%

echo Starting all microservices...
echo Each service opens in its own window.
echo Close a window to stop that service.
echo.

start "user-service :8081"        cmd /k "cd /d %ROOT%\backend\user-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "property-service :8082"    cmd /k "cd /d %ROOT%\backend\property-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "media-service :8083"       cmd /k "cd /d %ROOT%\backend\media-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "enquiry-service :8085"     cmd /k "cd /d %ROOT%\backend\enquiry-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "notification-service :8086" cmd /k "cd /d %ROOT%\backend\notification-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "visit-service :8087"       cmd /k "cd /d %ROOT%\backend\visit-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "payment-service :8088"     cmd /k "cd /d %ROOT%\backend\payment-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "alert-service :8089"       cmd /k "cd /d %ROOT%\backend\alert-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "analytics-service :8090"   cmd /k "cd /d %ROOT%\backend\analytics-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "review-service :8091"      cmd /k "cd /d %ROOT%\backend\review-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "audit-service :8092"       cmd /k "cd /d %ROOT%\backend\audit-service && mvn spring-boot:run"
timeout /t 5 /nobreak >nul

start "search-service :8084"      cmd /k "cd /d %ROOT%\backend\search-service && mvn spring-boot:run"
timeout /t 8 /nobreak >nul

echo Waiting 30 seconds before starting API Gateway...
timeout /t 30 /nobreak

start "api-gateway :8080"         cmd /k "cd /d %ROOT%\backend\api-gateway && mvn spring-boot:run"

echo.
echo All services launched in separate windows.
echo Wait ~60 seconds for all to fully start.
echo Then open: http://localhost:3000
pause


@REM ============================================================
@REM  FILE 6: stop-all-services.bat
@REM  Kills all running Spring Boot processes
@REM  Usage: stop-all-services.bat
@REM ============================================================

@echo off
echo Stopping all Spring Boot services...
taskkill /F /IM java.exe /T
echo All Java processes stopped.
pause


@REM ============================================================
@REM  FILE 7: start-web.bat
@REM  Starts the React buyer/agent web app on port 3000
@REM  Usage: start-web.bat
@REM ============================================================

@echo off
set ROOT=%CD%
echo Starting React web app on port 3000...
start "React Web :3000" cmd /k "cd /d %ROOT%\frontend\web && npm install --legacy-peer-deps && npm start"


@REM ============================================================
@REM  FILE 8: start-admin.bat
@REM  Starts the Admin panel on port 3001
@REM  Usage: start-admin.bat
@REM ============================================================

@echo off
set ROOT=%CD%
set PORT=3001
echo Starting Admin panel on port 3001...
start "Admin Panel :3001" cmd /k "cd /d %ROOT%\frontend\admin && set PORT=3001 && npm install --legacy-peer-deps && npm start"


@REM ============================================================
@REM  FILE 9: check-health.bat
@REM  Tests all services are running and healthy
@REM  Usage: check-health.bat
@REM ============================================================

@echo off
echo Checking all service health endpoints...
echo.

curl -s http://localhost:8080/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  api-gateway      :8080) else (echo [DOWN] api-gateway      :8080)

curl -s http://localhost:8081/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  user-service     :8081) else (echo [DOWN] user-service     :8081)

curl -s http://localhost:8082/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  property-service :8082) else (echo [DOWN] property-service :8082)

curl -s http://localhost:8083/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  media-service    :8083) else (echo [DOWN] media-service    :8083)

curl -s http://localhost:8084/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  search-service   :8084) else (echo [DOWN] search-service   :8084)

curl -s http://localhost:8085/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  enquiry-service  :8085) else (echo [DOWN] enquiry-service  :8085)

curl -s http://localhost:8086/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  notification-svc :8086) else (echo [DOWN] notification-svc :8086)

curl -s http://localhost:8087/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  visit-service    :8087) else (echo [DOWN] visit-service    :8087)

curl -s http://localhost:8088/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  payment-service  :8088) else (echo [DOWN] payment-service  :8088)

curl -s http://localhost:8089/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  alert-service    :8089) else (echo [DOWN] alert-service    :8089)

curl -s http://localhost:8090/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  analytics-svc    :8090) else (echo [DOWN] analytics-svc    :8090)

curl -s http://localhost:8091/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  review-service   :8091) else (echo [DOWN] review-service   :8091)

curl -s http://localhost:8092/actuator/health >nul 2>&1
if %errorlevel%==0 (echo [OK]  audit-service    :8092) else (echo [DOWN] audit-service    :8092)

echo.
curl -s http://localhost:9200 >nul 2>&1
if %errorlevel%==0 (echo [OK]  elasticsearch    :9200) else (echo [SKIP] elasticsearch    :9200 ^(optional^))

redis-cli ping >nul 2>&1
if %errorlevel%==0 (echo [OK]  redis            :6379) else (echo [DOWN] redis            :6379)

echo.
echo Done. Open http://localhost:3000 for the web app.
pause


@REM ============================================================
@REM  FILE 10: test-api.bat
@REM  Runs a complete API test: OTP send, verify, create property
@REM  Prints results to screen
@REM  Usage: test-api.bat
@REM ============================================================

@echo off
echo ============================================
echo  Kadapa Property Platform - API Quick Test
echo ============================================
echo.

echo [1] Testing API Gateway health...
curl -s http://localhost:8080/actuator/health
echo.
echo.

echo [2] Sending OTP to test mobile 9876543210...
curl -s -X POST http://localhost:8080/api/v1/auth/otp/send ^
  -H "Content-Type: application/json" ^
  -d "{\"mobile\":\"9876543210\"}"
echo.
echo.
echo >> NOW check the user-service window for: [DEV MODE] OTP for ...3210: XXXXXX
echo >> Copy the 6-digit OTP and paste below when prompted
echo.

set /p OTP="Enter the OTP from the user-service window: "

echo.
echo [3] Verifying OTP and registering as AGENT...
curl -s -X POST http://localhost:8080/api/v1/auth/otp/verify ^
  -H "Content-Type: application/json" ^
  -d "{\"mobile\":\"9876543210\",\"otp\":\"%OTP%\",\"role\":\"AGENT\",\"name\":\"Siva Prasad\"}"
echo.
echo.
echo >> Copy the accessToken from above response
set /p TOKEN="Paste your accessToken here: "

echo.
echo [4] Creating a test property listing...
curl -s -X POST http://localhost:8080/api/v1/properties ^
  -H "Authorization: Bearer %TOKEN%" ^
  -H "Content-Type: application/json" ^
  -d "{\"title\":\"200 sqyd Plot Gandhinagar Kadapa\",\"type\":\"PLOT\",\"price\":2500000,\"areaSqyd\":200,\"latitude\":14.4674,\"longitude\":79.3218,\"address\":\"Plot 12 Gandhinagar\",\"area\":\"Gandhinagar\",\"mandal\":\"Kadapa\",\"district\":\"YSR Kadapa\"}"
echo.
echo.

echo [5] Searching properties near Kadapa...
curl -s "http://localhost:8080/api/v1/properties/search?mandal=Kadapa&type=PLOT"
echo.
echo.

echo [6] Featured properties...
curl -s http://localhost:8080/api/v1/properties/featured
echo.
echo.

echo ============================================
echo  Test complete! Open http://localhost:3000
echo ============================================
pause
