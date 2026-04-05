@echo off
echo =============================================
echo  Starting Infrastructure Services
echo =============================================
echo.

echo [1/2] Starting PostgreSQL...
set "PG_SERVICE=postgresql-x64-18"
sc.exe query "%PG_SERVICE%" >nul 2>&1
if %errorlevel% neq 0 (
    set "PG_SERVICE=postgresql-x64-17"
    sc.exe query "%PG_SERVICE%" >nul 2>&1
    if %errorlevel% neq 0 (
        set "PG_SERVICE=postgresql-x64-16"
        sc.exe query "%PG_SERVICE%" >nul 2>&1
        if %errorlevel% neq 0 (
            echo [!!]  PostgreSQL service not found
            goto redis_step
        )
    )
)

sc.exe query "%PG_SERVICE%" | findstr /i "RUNNING" >nul
if %errorlevel%==0 (
    echo [OK]  PostgreSQL already running (%PG_SERVICE%)
) else (
    net start "%PG_SERVICE%" >nul 2>&1
    if %errorlevel%==0 (
        echo [OK]  PostgreSQL started (%PG_SERVICE%)
    ) else (
        echo [!!]  Could not start %PG_SERVICE%
    )
)

:redis_step
echo [2/2] Starting Redis (Memurai)...
net start Memurai >nul 2>&1
if %errorlevel%==0 (
    echo [OK]  Redis started
) else (
    echo [OK]  Redis already running or check Memurai installation
)

echo.
echo [!!] Start Kafka SEPARATELY by running: start-kafka.bat
echo      Keep that window open while developing.
echo [OK] App DB default is PostgreSQL 18 on localhost:5433
echo.
pause
