@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

set MAVEN_HOME=%~dp0tools\apache-maven-3.9.16
set MVN=%MAVEN_HOME%\bin\mvn.cmd

echo [Fire Sentry v2.0] Building...
call "%MVN%" clean package -q -DskipTests -f "%~dp0pom.xml"

if !errorlevel! neq 0 (
    echo.
    echo [ERROR] Build gagal! Periksa output di atas.
    pause
    goto :end
)

echo [Fire Sentry v2.0] Starting...
java -jar "%~dp0target\fire-sentry.jar"

:end
endlocal
