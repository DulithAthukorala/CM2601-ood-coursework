@echo off
REM CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
REM Starts the console application. Run build.bat first.
cd /d "%~dp0"
if not exist out\rescue\Main.class call build.bat || exit /b 1
java -cp out rescue.Main %*
