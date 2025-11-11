# Firebase Storage Setup Guide

## Problem
You're getting a 404 error when trying to upload receipt images:
```
StorageException: Object does not exist at location.
Code: -13010 HttpResult: 404
```

This means **Firebase Storage is not enabled** in your Firebase project.

## Solution: Enable Firebase Storage

### Step 1: Go to Firebase Console
1. Open [Firebase Console](https://console.firebase.google.com/)
2. Select your project: **fos-restaurant-system**

### Step 2: Enable Firebase Storage
1. In the left sidebar, click on **"Storage"**
2. If you see "Get started" button, click it
3. If Storage is already listed but not initialized, you'll see a setup wizard

### Step 3: Configure Storage
1. **Storage location**: Choose a location close to your users (e.g., `asia-southeast1` for Philippines)
2. **Security rules**: Start with the rules below (you can change them later)

### Step 4: Set Storage Security Rules
Go to **Storage > Rules** and paste these rules:

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    // Payment receipts - users can upload their own receipts
    match /payment_receipts/{userId}/{allPaths=**} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Delivery photos - riders can upload
    match /delivery_photos/{orderId}/{allPaths=**} {
      allow read: if request.auth != null;
      allow write: if request.auth != null;
    }
    
    // Profile images - users can upload their own
    match /profile_images/{userId}/{allPaths=**} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Menu items - admin only
    match /menu_items/{allPaths=**} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && 
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'admin';
    }
  }
}
```

### Step 5: Verify Storage is Enabled
1. After setup, you should see the Storage dashboard
2. Your storage bucket URL should be: `gs://fos-restaurant-system.firebasestorage.app`
3. This matches what's in your `google-services.json` file

## After Setup
Once Firebase Storage is enabled:
1. Receipt image uploads will work
2. Images will be stored in `payment_receipts/{userId}/{orderId}/`
3. Receipt URLs will be automatically saved to the order node in Realtime Database
  
## Troubleshooting
- **Still getting 404?** Make sure Storage is fully initialized (wait a few minutes after setup)
- **Permission denied?** Check the Security Rules match the rules above
- **Upload works but URL not saved?** Check Realtime Database rules allow writes to `user_order` path

## Note
Even if Storage upload fails, the app will still:
- Save the order successfully
- Save the reference number (if provided)
- Continue with order processing

The receipt image is optional - users can provide just a reference number if upload fails.


