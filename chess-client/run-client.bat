@echo off
setlocal enabledelayedexpansion

REM --- Get script directory ---
set "SCRIPT_DIR=%~dp0"
set "JAR_PATH=%SCRIPT_DIR%target\chess-client-1.0.jar"
set "LIB_DIR=%SCRIPT_DIR%target\lib"

REM --- Check JAR exists ---
if not exist "%JAR_PATH%" (
    echo Error: JAR file not found at %JAR_PATH%
    echo Please run "mvn clean package" first
    exit /b 1
)

REM --- Check lib directory exists ---
if not exist "%LIB_DIR%" (
    echo Error: Libraries directory not found at %LIB_DIR%
    echo Please run "mvn clean package" first
    exit /b 1
)

REM --- Build classpath (semicolon on Windows) ---
set "CLASSPATH=%JAR_PATH%"
for %%f in ("%LIB_DIR%\*.jar") do (
    set "CLASSPATH=!CLASSPATH!;%%f"
)

REM --- Build JavaFX module path ---
set "MODULE_PATH="
for %%f in ("%LIB_DIR%\javafx-*.jar") do (
    if "!MODULE_PATH!"=="" (
        set "MODULE_PATH=%%f"
    ) else (
        set "MODULE_PATH=!MODULE_PATH!;%%f"
    )
)

echo Starting Chess Client...

REM --- Run application ---
if not "%MODULE_PATH%"=="" (
    java --module-path "%MODULE_PATH%" ^
         --add-modules javafx.controls,javafx.fxml,javafx.media ^
         -cp "%CLASSPATH%" ^
         com.chess.client.ChessClientApp
) else (
    java -cp "%CLASSPATH%" com.chess.client.ChessClientApp
)

endlocal
