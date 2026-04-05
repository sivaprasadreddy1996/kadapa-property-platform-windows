@echo off
echo =============================================
echo  Database Setup for Kadapa Property Platform
echo =============================================
echo.

set DB_HOST=localhost
set DB_PORT=5433
set PGPASSWORD=postgres
set ROOT=%CD%\..
set "PSQL_EXE=psql"

where psql >nul 2>&1
if %errorlevel% neq 0 (
    if exist "C:\Program Files\PostgreSQL\18\bin\psql.exe" (
        set "PSQL_EXE=C:\Program Files\PostgreSQL\18\bin\psql.exe"
    ) else if exist "C:\Program Files\PostgreSQL\17\bin\psql.exe" (
        set "PSQL_EXE=C:\Program Files\PostgreSQL\17\bin\psql.exe"
    ) else if exist "C:\Program Files\PostgreSQL\16\bin\psql.exe" (
        set "PSQL_EXE=C:\Program Files\PostgreSQL\16\bin\psql.exe"
    )
)

if not exist "%PSQL_EXE%" if not "%PSQL_EXE%"=="psql" (
    echo ERROR: psql.exe not found
    pause
    exit /b 1
)

echo [1] Creating database...
"%PSQL_EXE%" -U postgres -h %DB_HOST% -p %DB_PORT% -c "DROP DATABASE IF EXISTS kadapa_property;" 2>nul
"%PSQL_EXE%" -U postgres -h %DB_HOST% -p %DB_PORT% -c "CREATE DATABASE kadapa_property;"
if %errorlevel% neq 0 (
    echo ERROR: Could not connect to PostgreSQL
    echo Make sure PostgreSQL 18 is running on %DB_HOST%:%DB_PORT%
    pause
    exit /b 1
)
echo [OK] Database created.

echo.
echo [2] Running schema and seed data...
"%PSQL_EXE%" -U postgres -h %DB_HOST% -p %DB_PORT% -d kadapa_property -f "%ROOT%\infrastructure\scripts\init.sql"
if %errorlevel% neq 0 (
    echo ERROR: Schema file not found or SQL error
    echo Path tried: %ROOT%\infrastructure\scripts\init.sql
    pause
    exit /b 1
)
echo [OK] Schema created.

echo.
echo [3] Verifying tables...
"%PSQL_EXE%" -U postgres -h %DB_HOST% -p %DB_PORT% -d kadapa_property -c "\dt"

echo.
echo =============================================
echo  Database ready!
echo =============================================
pause
