@echo off
echo ==============================================================
echo        AeroLux Premium Flight Booking Web Application
echo ==============================================================
echo [1/2] Compiling Java backend classes...

if not exist "out" mkdir out

javac -encoding UTF-8 -d out backend\src\main\java\com\aerolux\model\*.java backend\src\main\java\com\aerolux\service\*.java backend\src\main\java\com\aerolux\server\*.java

if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Compilation failed. Please ensure JDK 21+ is installed.
    pause
    exit /b %ERRORLEVEL%
)

echo [2/2] Starting AeroLux Web and REST Server...
echo --------------------------------------------------------------
echo Web UI URL: http://localhost:8080
echo REST API:   http://localhost:8080/api/flights
echo --------------------------------------------------------------
echo Press Ctrl+C anytime to stop the server.
echo.

java -cp out com.aerolux.server.AeroLuxHttpServer 8080
pause
