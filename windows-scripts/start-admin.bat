@echo off
set ROOT=%CD%\..
echo Starting Admin panel on port 3001...
start "Admin Panel :3001" cmd /k "cd /d %ROOT%\frontend\admin && set PORT=3001 && npm install --legacy-peer-deps && npm start"
echo [OK] Admin panel opening at http://localhost:3001
