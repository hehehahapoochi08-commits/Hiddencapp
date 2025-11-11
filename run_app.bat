@echo off
echo ========================================
echo   Hidden Cuisine App - Run Script
echo ========================================
echo.

echo Checking project structure...
if exist "app\google-services.json" (
    echo [OK] google-services.json found
) else (
    echo [ERROR] google-services.json NOT found!
    pause
    exit /b 1
)

if exist "app\build.gradle" (
    echo [OK] build.gradle found
) else (
    echo [ERROR] build.gradle NOT found!
    pause
    exit /b 1
)

echo.
echo ========================================
echo   Opening Android Studio...
echo ========================================
echo.

REM Try to find Android Studio in common locations
set STUDIO_PATH=
if exist "C:\Program Files\Android\Android Studio\bin\studio64.exe" (
    set STUDIO_PATH=C:\Program Files\Android\Android Studio\bin\studio64.exe
)
if exist "C:\Program Files (x86)\Android\Android Studio\bin\studio64.exe" (
    set STUDIO_PATH=C:\Program Files (x86)\Android\Android Studio\bin\studio64.exe
)
if exist "%LOCALAPPDATA%\Programs\Android\Android Studio\bin\studio64.exe" (
    set STUDIO_PATH=%LOCALAPPDATA%\Programs\Android\Android Studio\bin\studio64.exe
)

if defined STUDIO_PATH (
    echo Opening Android Studio at: %STUDIO_PATH%
    start "" "%STUDIO_PATH%" "%CD%"
    echo.
    echo Android Studio is opening...
    echo.
    echo INSTRUCTIONS:
    echo 1. Wait for Android Studio to load
    echo 2. Wait for Gradle sync to complete
    echo 3. Connect your Android device or start an emulator
    echo 4. Click the Run button (green play icon) or press Shift+F10
    echo.
) else (
    echo [WARNING] Android Studio not found in common locations.
    echo.
    echo Please open Android Studio manually:
    echo 1. Open Android Studio
    echo 2. File ^> Open
    echo 3. Select this folder: %CD%
    echo 4. Wait for Gradle sync
    echo 5. Click Run button
    echo.
)

pause


