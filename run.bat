@echo off
cd /d "%~dp0"
where javac >nul 2>nul || (echo Java JDK not found. Install JDK 17 or newer. & pause & exit /b 1)
if not exist out mkdir out
javac -encoding UTF-8 -d out src\*.java || (pause & exit /b 1)
java -cp out TriageServer
pause
