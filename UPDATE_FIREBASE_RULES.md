# 🔥 How to Update Firebase Realtime Database Rules

## ⚠️ IMPORTANT: You MUST update the rules in Firebase Console!

The `firebase-database-rules.json` file in your project is just a local copy. You need to copy it to Firebase Console for it to take effect.

## 📋 Step-by-Step Instructions:

### 1. Open Firebase Console
- Go to: https://console.firebase.google.com/
- Select your project: **fos-restaurant-system**

### 2. Navigate to Realtime Database Rules
- Click on **"Realtime Database"** in the left sidebar
- Click on the **"Rules"** tab at the top

### 3. Copy the Rules
- Open the file: `firebase-database-rules.json` in your project
- Select **ALL** the content (Ctrl+A)
- Copy it (Ctrl+C)

### 4. Paste in Firebase Console
- In Firebase Console Rules editor, **DELETE** all existing rules
- Paste the copied rules (Ctrl+V)

### 5. Publish
- Click the **"Publish"** button
- Wait for confirmation message: "Rules published successfully"

### 6. Verify
- The rules should now include:
  ```json
  "promo": {
    ".read": true,
    ".write": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'",
    ...
  },
  "discount": {
    ".read": true,
    ".write": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'",
    ...
  }
  ```

## ✅ After Publishing:

1. **Wait 1-2 minutes** for rules to propagate
2. **Restart your app** or wait for it to reconnect
3. **Check Logcat** - you should see:
   - "Loaded X promos from Firebase" (instead of "Permission denied")
   - "Loaded X discounts from Firebase"

## 🎯 What the Rules Do:

- **Promos**: Public read access (anyone can view), Admin write only
- **Discounts**: Public read access (anyone can view), Admin write only

This allows your app to fetch promos and discounts without authentication, which is perfect for displaying them on the homepage!

## ⚠️ If Still Getting "Permission denied":

1. Double-check you copied ALL the rules (including promo and discount)
2. Make sure you clicked "Publish"
3. Wait a few minutes for propagation
4. Restart the app completely
5. Check Firebase Console → Rules tab to verify the rules are saved



















