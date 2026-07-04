@echo off
echo ========================================
echo   URL Shortener - System Startup
echo ========================================
echo.

echo [1/4] Starting Redis and Cassandra...
cd infrastructure
docker-compose up -d redis cassandra
cd ..

echo.
echo [2/4] Waiting for Cassandra to initialize (60 seconds)...
echo This is normal - Cassandra needs time to start its CQL interface.
timeout /t 60 /nobreak

echo.
echo [3/4] Checking service health...
cd infrastructure
docker-compose ps
cd ..

echo.
echo [4/4] Starting backend application...
echo.
echo The backend will start in a new window.
echo Check the logs to see when it says "Started UrlShortenerApplication"
echo.

start "URL Shortener Backend" cmd /k "cd backend && java -jar target\backend-0.0.1-SNAPSHOT.jar"

echo.
echo ========================================
echo   System Started!
echo ========================================
echo.
echo Services:
echo   - Redis: Running on port 6379
echo   - Cassandra: Running on port 9042
echo   - Backend: Starting on port 8081
echo.
echo Next Steps:
echo   1. Wait for backend to fully start (check the new window)
echo   2. Test the API: curl http://localhost:8081/actuator/health
echo   3. See TEST_API.md for more examples
echo.
echo Press any key to exit this window...
pause >nul
