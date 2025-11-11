# 🔥 IMPORTANT: Publish Firebase Rules to Fix Delivery Fee

## Problem
The app is getting "Permission denied" when trying to read `delivery_area_settings` from Firebase. This is because the Firebase rules haven't been published yet.

## Solution: Publish Rules to Firebase Console

### Step 1: Open Firebase Console
1. Go to: https://console.firebase.google.com/
2. Select your project: **fos-restaurant-system**

### Step 2: Navigate to Realtime Database Rules
1. Click on **Realtime Database** in the left sidebar
2. Click on the **Rules** tab at the top

### Step 3: Copy and Paste Rules
1. Open the file: `firebase-database-rules.json` in this project
2. Copy **ALL** the content (Ctrl+A, Ctrl+C)
3. Paste it into the Firebase Console Rules editor (replace everything)
4. Click **Publish** button

### Step 4: Verify Rules
After publishing, the rules should include:
```json
"delivery_area_settings": {
  ".read": true,
  ".write": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'"
}
```

### Step 5: Test the App
1. Rebuild the app
2. Open the cart page
3. The delivery fee should now update from Firebase (should show 21 instead of 50)

## What the Rules Do
- **`.read: true`** - Allows anyone (even without login) to read delivery settings
- **`.write: admin only`** - Only admins can edit delivery settings

## If Still Not Working
1. Check Logcat for errors
2. Verify the rules were published successfully
3. Make sure you're connected to the internet
4. Try clearing app data and restarting


