@echo off
echo Testing Telegram Callback Handler...
echo.
echo Send POST request to http://localhost:8081/api/telegram/callback
echo.
curl -X POST http://localhost:8081/api/telegram/callback ^
  -H "Content-Type: application/json" ^
  -d "{\"callback_query\":{\"id\":\"test123\",\"from\":{\"id\":\"123456789\"},\"data\":\"verify_1\"}}"
echo.
pause
