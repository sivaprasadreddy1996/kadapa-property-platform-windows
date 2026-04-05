@echo off
echo =============================================
echo  Kadapa Property Platform - Windows API Test
echo =============================================
echo.

echo [1] Gateway health check...
curl -s http://localhost:8080/actuator/health
echo.
echo.

echo [2] Sending OTP to 9876543210...
curl -s -X POST http://localhost:8080/api/v1/auth/otp/send -H "Content-Type: application/json" -d "{\"mobile\":\"9876543210\"}"
echo.
echo.
echo >> Look at the "user-service :8081" window for:
echo >> [DEV MODE] OTP for ...3210: XXXXXX
echo.
set /p OTP="Type the 6-digit OTP from that window: "

echo.
echo [3] Verifying OTP - registering as AGENT...
curl -s -X POST http://localhost:8080/api/v1/auth/otp/verify -H "Content-Type: application/json" -d "{\"mobile\":\"9876543210\",\"otp\":\"%OTP%\",\"role\":\"AGENT\",\"name\":\"Siva Prasad\"}"
echo.
echo.
echo >> Copy the accessToken value from above (everything between the quotes after "accessToken":)
set /p TOKEN="Paste accessToken here: "

echo.
echo [4] Creating a property listing...
curl -s -X POST http://localhost:8080/api/v1/properties -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"title\":\"200 sqyd Plot Gandhinagar\",\"type\":\"PLOT\",\"price\":2500000,\"areaSqyd\":200,\"latitude\":14.4674,\"longitude\":79.3218,\"address\":\"Plot No 12 Gandhinagar\",\"area\":\"Gandhinagar\",\"mandal\":\"Kadapa\",\"district\":\"YSR Kadapa\"}"
echo.
echo.

echo [5] Searching for properties in Kadapa...
curl -s "http://localhost:8080/api/v1/properties/search?mandal=Kadapa&type=PLOT"
echo.
echo.

echo [6] Featured properties...
curl -s http://localhost:8080/api/v1/properties/featured
echo.
echo.

echo [7] Agent dashboard - my listings...
curl -s http://localhost:8080/api/v1/properties/agent/my-listings -H "Authorization: Bearer %TOKEN%"
echo.
echo.

echo =============================================
echo  All tests done! Open http://localhost:3000
echo =============================================
pause
