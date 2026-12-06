@echo off
echo Compiling...
javac -d out *.java
if errorlevel 1 (
    echo.
    echo Compile failed. Please install JDK 17+ and try again.
    pause
    exit /b 1
)
echo Starting Nepal 2083 Voting System...
java -cp out Main
pause
