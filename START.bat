@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Please install JDK 17 and restart this script.
  pause
  exit /b 1
)
if exist "Pulse.jar" goto run
echo Building Pulse for the first time. Requires JDK 17 and internet.
call gradlew.bat bootJar -Pvaadin.productionMode=true
if errorlevel 1 goto failed
copy /Y "build\libs\pulse-1.0.jar" "Pulse.jar" >nul
if errorlevel 1 goto failed
:run
echo Open http://localhost:8080 after startup. Stop with Ctrl+C.
echo Administrator: admin / admin    Coach: coach / coach
java -jar Pulse.jar %*
if errorlevel 1 goto failed
exit /b 0
:failed
echo Please check the message above.
pause
exit /b 1
