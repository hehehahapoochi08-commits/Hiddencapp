# 📱 How to Run Hidden Cuisine App on Your Phone

## 🎯 **Step-by-Step Guide**

### **Step 1: Install Android SDK Components** ⚙️

The build failed because we need to install Android SDK components. Here's how to fix it:

#### **Option A: Using Android Studio (Recommended)**
1. **Open Android Studio**
2. **Go to File → Settings** (or Android Studio → Preferences on Mac)
3. **Navigate to:** Appearance & Behavior → System Settings → Android SDK
4. **In the SDK Platforms tab:**
   - Check "Android 14.0 (API 36)"
   - Click "Apply" to download
5. **In the SDK Tools tab:**
   - Check "Android SDK Build-Tools 35.0.0"
   - Click "Apply" to download
6. **Accept all license agreements** when prompted

#### **Option B: Using Command Line**
```bash
# Navigate to your project directory
cd "C:\Users\JOANNA MARIE\AndroidStudioProjects\Hiddencapp"

# Accept licenses
sdkmanager --licenses

# Install required components
sdkmanager "platforms;android-36" "build-tools;35.0.0"
```

### **Step 2: Enable USB Debugging on Your Phone** 📲

1. **Go to Settings** on your Android phone
2. **Find "About Phone"** (usually at the bottom)
3. **Tap "Build Number" 7 times** to enable Developer Options
4. **Go back to Settings** → **Developer Options**
5. **Enable "USB Debugging"**
6. **Connect your phone** to your computer via USB cable
7. **Allow USB Debugging** when prompted on your phone

### **Step 3: Build and Install the App** 🚀

Once the SDK is set up, run these commands:

```bash
# Navigate to project directory
cd "C:\Users\JOANNA MARIE\AndroidStudioProjects\Hiddencapp"

# Set environment variables
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# Build the app
.\gradlew.bat assembleDebug

# Install on your phone (make sure it's connected)
.\gradlew.bat installDebug
```

### **Step 4: Run the App** 🎉

1. **The app will automatically install** on your phone
2. **Look for "Hiddencapp"** in your app drawer
3. **Tap to open** and you'll see the beautiful login screen!

## 🔧 **Alternative: Using Android Studio**

If you prefer using Android Studio:

1. **Open Android Studio**
2. **Open the project:** File → Open → Select the Hiddencapp folder
3. **Wait for Gradle sync** to complete
4. **Connect your phone** via USB
5. **Click the "Run" button** (green play icon)
6. **Select your phone** from the device list
7. **The app will build and install** automatically

## 📱 **What You'll See**

When the app runs on your phone, you'll see:

1. **Beautiful login screen** with Hidden Cuisine branding
2. **Orange color scheme** matching your brand
3. **Professional login form** with username/password fields
4. **Links to signup, admin, and rider login**
5. **Smooth animations** and loading states

## 🚨 **Troubleshooting**

### **If build fails:**
- Make sure Android SDK is properly installed
- Check that licenses are accepted
- Verify Java is set up correctly

### **If phone not detected:**
- Enable USB Debugging
- Install phone drivers
- Try different USB cable/port

### **If app crashes:**
- Check Android version (needs Android 7.0+)
- Clear app data and reinstall
- Check logcat for error messages

## 🎯 **Quick Commands**

Copy and paste these commands in PowerShell:

```powershell
# Set up environment
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$env:ANDROID_HOME = "C:\Users\JOANNA MARIE\AppData\Local\Android\Sdk"

# Navigate to project
cd "C:\Users\JOANNA MARIE\AndroidStudioProjects\Hiddencapp"

# Build and install
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

## 🎉 **Success!**

Once everything is set up, you'll have your Hidden Cuisine Android app running on your phone with the beautiful login screen as the first thing users see!

**The app is ready to test and demonstrate to others!** 🚀











