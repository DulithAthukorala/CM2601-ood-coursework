@echo off
REM CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
REM Compiles all main source files into the "out" folder. Requires JDK 17 or newer.
setlocal enabledelayedexpansion
cd /d "%~dp0"
if exist out rmdir /s /q out
if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
  set "p=%%f"
  echo "!p:\=/!">> sources.txt
)
javac -encoding UTF-8 -d out @sources.txt
set RESULT=%ERRORLEVEL%
del sources.txt
if %RESULT% neq 0 (
  echo Build FAILED.
  exit /b %RESULT%
)
echo Build successful. Run the application with run.bat
endlocal
