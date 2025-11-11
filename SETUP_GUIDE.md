# Hiddencapp Android Project Setup Guide

This guide will help you set up the Hiddencapp Android project with all necessary requirements and extensions.

## Prerequisites

✅ **Java 21** - Already available through Android Studio's JBR
✅ **Android Studio** - Already installed
✅ **Gradle Wrapper** - Already configured in the project

## Setup Steps

### 1. Environment Variables Setup

The following environment variables need to be set:

```batch
JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
ANDROID_HOME=C:\Users\JOANNA MARIE\AppData\Local\Android\Sdk
```

**To set permanently:**
1. Open System Properties (Win + R → sysdm.cpl)
2. Click "Environment Variables"
3. Add the above variables to your User variables

### 2. Android SDK Setup

**Option A: Using Android Studio (Recommended)**
1. Open Android Studio
2. Go to File → Settings (or Android Studio → Preferences on Mac)
3. Navigate to Appearance & Behavior → System Settings → Android SDK
4. In the SDK Platforms tab, check "Android 14.0 (API 36)"
5. In the SDK Tools tab, check "Android SDK Build-Tools 35.0.0"
6. Click "Apply" to download and install the components
7. Accept all license agreements when prompted

**Option B: Using Command Line**
Run the provided `setup_android_sdk.bat` script for guided setup.

### 3. VS Code Extensions Setup

Run the PowerShell script to install recommended extensions:

```powershell
.\setup_vscode_extensions.ps1
```

**Manual Installation:**
If the script doesn't work, install these extensions manually in VS Code:
- Extension Pack for Java
- Gradle for Java
- XML Language Support
- JSON Language Features
- Git
- Docker
- YAML Language Support

### 4. Project Configuration

The project is already configured with:
- **Target SDK:** 36 (Android 14)
- **Min SDK:** 24 (Android 7.0)
- **Compile SDK:** 36
- **Java Version:** 11 (compatible with Java 21)

### 5. Build and Test

After completing the setup:

```batch
# Navigate to project directory
cd "C:\Users\JOANNA MARIE\AndroidStudioProjects\Hiddencapp"

# Set environment variables for this session
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
set ANDROID_HOME=C:\Users\JOANNA MARIE\AppData\Local\Android\Sdk
set PATH=%JAVA_HOME%\bin;%PATH%

# Build the project
.\gradlew.bat assembleDebug

# Run tests
.\gradlew.bat test
```

## Project Structure

```
Hiddencapp/
├── app/
│   ├── build.gradle          # App-level build configuration
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── java/com/example/hiddencapp/
│   │   │   │   └── MainActivity.java
│   │   │   └── res/          # Resources (layouts, drawables, etc.)
│   │   ├── test/             # Unit tests
│   │   └── androidTest/      # Instrumented tests
│   └── proguard-rules.pro
├── build.gradle              # Project-level build configuration
├── settings.gradle           # Project settings
├── gradle.properties         # Gradle properties
└── gradle/libs.versions.toml # Version catalog
```

## Dependencies

The project uses the following main dependencies:
- **AppCompat:** 1.6.1 - Backward compatibility
- **Material Design:** 1.10.0 - Material Design components
- **Activity:** 1.11.0 - Activity framework
- **ConstraintLayout:** 2.1.4 - Layout system
- **JUnit:** 4.13.2 - Unit testing
- **Espresso:** 3.7.0 - UI testing

## Troubleshooting

### Common Issues:

1. **"JAVA_HOME is not set"**
   - Ensure JAVA_HOME points to Android Studio's JBR directory
   - Restart your terminal/command prompt

2. **"SDK license not accepted"**
   - Run Android Studio SDK Manager and accept all licenses
   - Or use: `sdkmanager --licenses`

3. **"Build tools not found"**
   - Install Android SDK Build-Tools 35.0.0 through Android Studio
   - Ensure ANDROID_HOME is set correctly

4. **Gradle build fails**
   - Clean and rebuild: `.\gradlew.bat clean build`
   - Check internet connection for dependency downloads

## Next Steps

After successful setup:
1. Open the project in Android Studio or VS Code
2. Connect an Android device or start an emulator
3. Run the app using `.\gradlew.bat installDebug`
4. Start developing your Hiddencapp features!

## Support

If you encounter issues:
1. Check the troubleshooting section above
2. Ensure all prerequisites are met
3. Verify environment variables are set correctly
4. Try cleaning and rebuilding the project











