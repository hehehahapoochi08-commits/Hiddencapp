# Update Firebase Rules for Delivery Addresses

## Issue
Getting "Permission denied" error when saving delivery addresses to Firebase Realtime Database at path `/user_delivery_addresses/{uid}`.

## Solution
The Firebase security rules need to allow writes to both the parent node and child nodes (address IDs).

## Steps to Update Rules

### Option 1: Update via Firebase Console (Recommended)

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Select your project
3. Go to **Realtime Database** → **Rules**
4. Update the rules to include the nested structure for `user_delivery_addresses`:

```json
{
  "rules": {
    ...
    "user_delivery_addresses": {
      "$uid": {
        ".read": "auth != null && (auth.uid == $uid || root.child('user').child(auth.uid).child('role').val() == 'admin')",
        ".write": "auth != null && (auth.uid == $uid || root.child('user').child(auth.uid).child('role').val() == 'admin')",
        "$addressId": {
          ".read": "auth != null && (auth.uid == $uid || root.child('user').child(auth.uid).child('role').val() == 'admin')",
          ".write": "auth != null && (auth.uid == $uid || root.child('user').child(auth.uid).child('role').val() == 'admin')"
        }
      }
    }
    ...
  }
}
```

5. Click **Publish**

### Option 2: Update via Firebase CLI

1. Make sure you have Firebase CLI installed:
   ```bash
   npm install -g firebase-tools
   ```

2. Login to Firebase:
   ```bash
   firebase login
   ```

3. Update the rules file (`firebase-database-rules.json`) with the new rules

4. Deploy the rules:
   ```bash
   firebase deploy --only database:rules
   ```

## What Changed

The rules now explicitly allow:
- Reading/writing to `/user_delivery_addresses/{uid}` (parent node)
- Reading/writing to `/user_delivery_addresses/{uid}/{addressId}` (child nodes - individual addresses)

This ensures that when the app saves a map of addresses (where each address has its own ID as a key), the write permission is properly granted.

## Verify Rules

After updating, test by:
1. Logging in to the app
2. Trying to save a delivery address
3. Check Logcat - should see "Successfully saved addresses to Firebase" instead of "Permission denied"

## Current Rules Structure

The updated rules allow:
- ✅ Authenticated users to read/write their own delivery addresses
- ✅ Admins to read/write all users' delivery addresses
- ✅ Nested address objects under each user's UID

## Troubleshooting

If you still get permission errors:
1. Verify the user is authenticated (check `auth.uid` in Logcat)
2. Check that the UID in the path matches `auth.uid`
3. Verify the rules were published successfully
4. Try clearing app data and logging in again


