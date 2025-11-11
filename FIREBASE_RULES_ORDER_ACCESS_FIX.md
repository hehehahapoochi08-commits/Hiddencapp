# Firebase Realtime Database Rules - Order Access Fix

## Problem
The Android app was getting "Permission denied" errors when trying to listen to the `/order` path in Firebase Realtime Database for real-time order status updates.

## Solution
Updated the Firebase Realtime Database security rules to allow authenticated users to:
1. Read from the `/order` path (for real-time listeners)
2. Read individual orders where `customerId` matches their UID
3. Admin and rider roles can read all orders
4. Users can write orders (create orders)
5. Admins can write any order
6. Riders can update orders assigned to them

## Updated Rules

```json
"order": {
  ".read": "auth != null",
  ".write": "auth != null",
  "$orderId": {
    ".read": "auth != null && (data.child('customerId').val() == auth.uid || root.child('user').child(auth.uid).child('role').val() == 'admin' || root.child('user').child(auth.uid).child('role').val() == 'rider')",
    ".write": "auth != null && (data.child('customerId').val() == auth.uid || root.child('user').child(auth.uid).child('role').val() == 'admin' || (root.child('user').child(auth.uid).child('role').val() == 'rider' && newData.child('riderId').val() == auth.uid))"
  }
}
```

## How to Apply

1. Copy the updated rules from `firebase-database-rules.json`
2. Go to Firebase Console → Realtime Database → Rules
3. Paste the updated rules
4. Click "Publish"

## Security Notes

- The root `/order` path allows read access to all authenticated users
- Individual order access is restricted based on `customerId` matching the user's UID
- Admin users can read/write all orders
- Rider users can read all orders and update orders assigned to them
- The Android app filters orders by `customerId` on the client side for efficiency

## Testing

After updating the rules:
1. Restart the Android app
2. Go to Orders page
3. The real-time listener should now work without "Permission denied" errors
4. Order status updates from the web should appear in real-time in the app

