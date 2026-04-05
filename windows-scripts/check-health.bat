@echo off
echo =============================================
echo  Health Check - All Services
echo =============================================
echo.

set PASS=0
set FAIL=0

for %%P in (8080 8081 8082 8083 8084 8085 8086 8087 8088 8089 8090 8091 8092) do (
    curl -s --max-time 3 http://localhost:%%P/actuator/health | findstr /i "UP" >nul 2>&1
    if !errorlevel!==0 (
        echo [UP]   Port %%P
        set /a PASS+=1
    ) else (
        echo [DOWN] Port %%P - still starting or crashed
        set /a FAIL+=1
    )
)

echo.
redis-cli ping 2>nul | findstr "PONG" >nul
if %errorlevel%==0 (echo [UP]   Redis :6379) else (echo [DOWN] Redis :6379)

curl -s --max-time 3 http://localhost:9200 >nul 2>&1
if %errorlevel%==0 (echo [UP]   Elasticsearch :9200) else (echo [SKIP] Elasticsearch :9200 - optional)

echo.
echo =============================================
echo  Open http://localhost:3000 (web app)
echo  Open http://localhost:3001 (admin panel)
echo =============================================
pause
