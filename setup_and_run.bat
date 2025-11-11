@echo off
echo ========================================
echo    Hidden Cuisine App Setup & Run
echo ========================================
echo.

REM Set environment variables
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
set ANDROID_HOME=C:\Users\JOANNA MARIE\AppData\Local\Android\Sdk
set PATH=%JAVA_HOME%\bin;%PATH%

echo Setting up environment variables...
echo JAVA_HOME: %JAVA_HOME%
echo ANDROID_HOME: %ANDROID_HOME%
echo.

echo Checking Java installation...
java -version
echo.

echo ========================================
echo IMPORTANT: SDK Setup Required
echo ========================================
echo.
echo The app needs Android SDK components to build.
echo Please follow these steps:
echo.
echo 1. Open Android Studio
echo 2. Go to File ^> Settings ^> Android SDK
echo 3. Install Android 14.0 (API 36)
echo 4. Install Android SDK Build-Tools 35.0.0
echo 5. Accept all licenses
echo.
echo After setup, press any key to continue...
pause
echo.

echo Attempting to build the app...
call gradlew.bat assembleDebug

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo    Build Successful!
    echo ========================================
    echo.
    echo Now connecting to your phone...
    echo Make sure your phone is connected via USB
    echo and USB Debugging is enabled.
    echo.
    pause
    
    echo Installing app on your phone...
    call gradlew.bat installDebug
    
    if %ERRORLEVEL% EQU 0 (
        echo.
        echo ========================================
        echo    SUCCESS! App installed on phone!
        echo ========================================
        echo.
        echo Look for "Hiddencapp" in your app drawer
        echo and tap to open the beautiful login screen!
        echo.
    ) else (
        echo.
        echo ========================================
        echo    Installation Failed
        echo ========================================
        echo.
        echo Please check:
        echo - Phone is connected via USB
        echo - USB Debugging is enabled
        echo - Phone drivers are installed
        echo.
    )
) else (
    echo.
    echo ========================================
    echo    Build Failed
    echo ========================================
    echo.
    echo Please make sure:
    echo - Android SDK is properly installed
    echo - All licenses are accepted
    echo - Required components are downloaded
    echo.
    echo Try opening Android Studio and installing
    echo the required SDK components first.
    echo.
)

echo.
echo Press any key to exit...
pause











