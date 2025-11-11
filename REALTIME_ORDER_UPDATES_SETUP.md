# Real-Time Order Updates Setup

## Overview

The Android app now automatically updates order status in real-time when changes occur in Firebase Realtime Database. When an order status changes from "Pending" to "Processing" (or any other status) in Firebase, the Android app will automatically reflect this change without requiring manual refresh.

## How It Works

1. **Firebase Realtime Database Listener**: The app sets up a real-time listener on the `user_order/{uid}` path in Firebase
2. **Automatic Updates**: When any order data changes in Firebase (including status), the listener automatically triggers
3. **UI Update**: The app converts the Firebase orders to UI orders and updates the RecyclerView automatically
4. **Status Conversion**: Firebase status values are automatically converted to UI display format:
   - `pending` → `Pending`
   - `processing`/`preparing` → `Processing`
   - `ready` → `Ready for Pickup`
   - `out_for_delivery` → `Out for Delivery`
   - `delivered` → `Delivered`
   - `cancelled` → `Cancelled`

## Implementation

### 1. FirebaseDatabaseHelper.kt

Added `listenToUserOrders()` function that sets up a real-time listener:

```kotlin
fun listenToUserOrders(customerId: String, callback: (List<Order>) -> Unit): ValueEventListener
```

- Listens to `user_order/{customerId}` path
- Automatically triggers callback when data changes
- Returns `ValueEventListener` for cleanup

### 2. OrdersActivity.kt

Added real-time listener setup in `setupRealtimeOrderListener()`:

- Sets up listener when activity is created
- Parses orders from `user_order/{uid}` path (includes cartItems)
- Converts Firebase orders to UI orders
- Updates DataManager and RecyclerView automatically
- Removes listener when activity is destroyed

### 3. DataManager.kt

Added helper functions:

- `updateOrders(newOrders: List<Order>)` - Updates the orders list
- `convertFirebaseOrderToUIOrder()` - Converts Firebase Order to UI Order (now public)

## Features

### Real-Time Status Updates

When order status changes in Firebase:
1. ✅ Listener detects the change automatically
2. ✅ Orders are re-parsed from Firebase
3. ✅ UI is updated automatically
4. ✅ No manual refresh needed
5. ✅ Status badges and colors update automatically

### Status Change Flow

**Example: Order accepted (Pending → Processing)**

1. Admin accepts order in web dashboard
2. Web updates Firebase: `status: "processing"`
3. Firebase syncs to `user_order/{uid}/{orderId}`
4. Android listener detects change
5. App updates order status to "Processing"
6. UI automatically shows new status with correct color/badge

## Testing

### Test Real-Time Updates

1. **Place an order from Android app:**
   - Order appears with "Pending" status

2. **Accept order in web dashboard:**
   - Change status to "Processing" in Firebase/MySQL
   - Firebase auto-syncs the change

3. **Check Android app:**
   - Status should automatically change to "Processing"
   - No manual refresh needed
   - Status badge/color updates automatically

### Verify Listener is Active

Check Android logcat for:
```
OrdersActivity: Setting up real-time order listener for user: {uid}
FirebaseDatabaseHelper: ✅ Real-time listener attached to: user_order/{uid}
```

When status changes:
```
FirebaseDatabaseHelper: 📡 Real-time update detected for user orders: {uid}
OrdersActivity: 📡 Real-time order update received: X orders
OrdersActivity: ✅ UI updated with X orders (real-time)
```

## Firebase Data Structure

Orders are stored in Firebase at:
```
user_order/
  {customerId}/
    {orderId}/
      orderNumber: "ORD-001-1234"
      status: "pending" | "processing" | "ready" | "out_for_delivery" | "delivered" | "cancelled"
      totalAmount: "₱500.00"
      cartItems: [...]
      customerName: "..."
      deliveryAddress: "..."
      ...
```

## Status Mapping

| Firebase Status | UI Status | Display Name |
|----------------|-----------|--------------|
| `pending` | `Pending` | Pending |
| `processing` | `Processing` | Processing |
| `preparing` | `Processing` | Processing |
| `ready` | `Ready for Pickup` | Ready for Pickup |
| `out_for_delivery` | `Out for Delivery` | Out for Delivery |
| `delivered` | `Delivered` | Delivered |
| `cancelled` | `Cancelled` | Cancelled |

## Important Notes

1. **Listener Lifecycle**:
   - Listener is set up in `onCreate()`
   - Listener remains active in `onPause()` (to get updates when app is in background)
   - Listener is removed in `onDestroy()` (to prevent memory leaks)

2. **Performance**:
   - Listener only listens to user-specific orders (`user_order/{uid}`)
   - Updates are processed on background thread
   - UI updates happen on main thread
   - No performance impact on other users

3. **Error Handling**:
   - If listener fails, app falls back to manual refresh
   - Errors are logged but don't crash the app
   - Swipe-to-refresh still works as fallback

4. **Data Consistency**:
   - Always uses `user_order/{uid}` path (same as order creation)
   - Includes full order data (cartItems, customer info, etc.)
   - Status is always synced from Firebase

## Troubleshooting

### Issue: Status not updating automatically

**Check:**
1. Listener is set up: Check logcat for "Real-time listener attached"
2. Firebase data is updating: Check Firebase console
3. Status value matches: Check Firebase status field
4. User ID matches: Check if correct `user_order/{uid}` path

### Issue: Multiple updates triggered

**Solution:**
- This is normal - listener triggers on any data change
- App handles this gracefully by updating UI once per change

### Issue: Status not converting correctly

**Check:**
- Firebase status value (lowercase: "pending", "processing", etc.)
- Status mapping in `setupRealtimeOrderListener()`
- Logcat for parsed status values

## Success Criteria

✅ Orders update automatically when status changes in Firebase
✅ No manual refresh needed
✅ Status badges and colors update correctly
✅ UI remains responsive during updates
✅ Listener is properly cleaned up on activity destroy
✅ Error handling works correctly

## Next Steps

1. Test with real orders from web dashboard
2. Verify status changes appear immediately in app
3. Check logcat for any errors
4. Test with different status transitions
5. Verify UI updates are smooth and responsive

