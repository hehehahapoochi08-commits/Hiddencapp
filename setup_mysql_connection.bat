@echo off
echo ========================================
echo    MySQL Database Connection Setup
echo ========================================
echo.

echo Step 1: Finding your computer's IP address...
ipconfig | findstr "IPv4"
echo.

echo Step 2: Please update the IP address in the Android app:
echo - Open: app\src\main\java\com\example\hiddencapp\config\ApiConfig.kt
echo - Change BASE_URL to your IP address (shown above)
echo - Example: const val BASE_URL = "http://192.168.1.100:5000/"
echo.

echo Step 3: Start your Flask server:
echo - Navigate to: C:\Hidden Cuisine App Based\AFOSU2025_NEW_COPY 7 medyo kumpleto na may nangyayare na
echo - Run: venv\Scripts\activate
echo - Run: python ki.py
echo.

echo Step 4: Build and install the Android app:
echo - Make sure your phone is connected
echo - Run: .\gradlew.bat assembleDebug
echo - Run: .\gradlew.bat installDebug
echo.

echo ========================================
echo    Database Connection Info
echo ========================================
echo.
echo Database Name: afos
echo Database Host: localhost
echo Database User: root
echo Flask Server: http://localhost:5000
echo.
echo Your Android app will connect to your Flask API,
echo which then connects to your MySQL database.
echo.
echo This ensures both your website and mobile app
echo use the same data from the same database!
echo.

pause










