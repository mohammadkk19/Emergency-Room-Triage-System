@echo off
cd /d "%~dp0"
if not exist lib mkdir lib
if not exist lib\junit.jar curl -f -L -o lib\junit.jar https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar
if not exist out-test mkdir out-test
javac -encoding UTF-8 -d out-test -cp lib\junit.jar src\*.java test\*.java || (pause & exit /b 1)
java -jar lib\junit.jar execute -cp out-test --scan-classpath
pause
