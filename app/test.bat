@echo off
REM CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
REM Compiles the application and the JUnit 5 tests, then runs every test.
setlocal enabledelayedexpansion
cd /d "%~dp0"
set JUNIT=lib/junit-platform-console-standalone-1.10.2.jar
if exist out-test rmdir /s /q out-test
if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
  set "p=%%f"
  echo "!p:\=/!">> sources.txt
)
for /r test %%f in (*.java) do (
  set "p=%%f"
  echo "!p:\=/!">> sources.txt
)
javac -encoding UTF-8 -cp "%JUNIT%" -d out-test @sources.txt
set RESULT=%ERRORLEVEL%
del sources.txt
if %RESULT% neq 0 (
  echo Test compilation FAILED.
  exit /b %RESULT%
)
java -jar "%JUNIT%" execute --class-path out-test --scan-class-path --disable-banner --details=tree
endlocal
