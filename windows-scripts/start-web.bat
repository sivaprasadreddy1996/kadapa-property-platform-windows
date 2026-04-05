@echo off
set ROOT=%CD%\..
echo Starting React web app on port 3000...
start "React Web :3000" cmd /k "cd /d %ROOT%\frontend\web && npm install --legacy-peer-deps && npm start"
echo [OK] Web app opening at http://localhost:3000
