# 🚀 Quick Setup - Run Hidden Cuisine App on Your Phone

## ⚡ **Fastest Way to Get Started**

### **Step 1: Set Up Android SDK (5 minutes)**

1. **Open Android Studio**
   - Click Start Menu → Search "Android Studio" → Open

2. **Install Required Components**
   - Go to **File → Settings** (or **Android Studio → Preferences** on Mac)
   - Click **Appearance & Behavior → System Settings → Android SDK**
   - In **SDK Platforms** tab: Check **"Android 14.0 (API 36)"**
   - In **SDK Tools** tab: Check **"Android SDK Build-Tools 35.0.0"**
   - Click **"Apply"** and wait for download
   - **Accept all license agreements**

### **Step 2: Enable USB Debugging on Your Phone (2 minutes)**

1. **Go to Settings** on your Android phone
2. **Find "About Phone"** (scroll down)
3. **Tap "Build Number" 7 times** (you'll see "Developer mode enabled")
4. **Go back to Settings** → **Developer Options**
5. **Turn ON "USB Debugging"**
6. **Connect phone to computer** with USB cable

### **Step 3: Run the App (1 minute)**

**Option A: Use the Setup Script**
```bash
# Double-click this file in your project folder:
setup_and_run.bat
```

**Option B: Manual Commands**
```bash
# Open PowerShell in your project folder and run:
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

## 🎉 **That's It!**

The app will install on your phone and you'll see the beautiful Hidden Cuisine login screen!

## 📱 **What You'll See**

- **Hidden Cuisine logo** and branding
- **Professional login form** with orange theme
- **Username/password fields** with validation
- **Links to signup, admin, and rider login**
- **Smooth animations** and loading states

## 🚨 **If Something Goes Wrong**

### **Build Fails?**
- Make sure Android SDK components are installed
- Check that licenses are accepted
- Try: `sdkmanager --licenses` in command line

### **Phone Not Detected?**
- Enable USB Debugging (see Step 2)
- Install phone drivers
- Try different USB cable

### **App Crashes?**
- Your phone needs Android 7.0+ (API 24+)
- Clear app data and reinstall
- Check phone storage space

## 🎯 **Success!**

Once running, you'll have a professional Android app that matches your web application's functionality with a native mobile experience!

**Your Hidden Cuisine app is ready to impress!** 🚀











