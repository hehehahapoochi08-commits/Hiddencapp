# Check Real-Time Listener Status

## What to Look For in Logcat

### 1. Listener Setup (When OrdersActivity Opens)

Filter by: `OrdersActivity` or `FirebaseDatabaseHelper`

You should see:
```
OrdersActivity: Setting up real-time order listener for user: {uid}
FirebaseDatabaseHelper: Setting up real-time listener for user orders: {uid}
FirebaseDatabaseHelper: ✅ Real-time listener attached to: user_order/{uid}
OrdersActivity: ✅ Real-time order listener set up successfully
```

### 2. Real-Time Updates (When Order Status Changes)

Filter by: `OrdersActivity` or `FirebaseDatabaseHelper`

You should see:
```
FirebaseDatabaseHelper: 📡 Real-time update detected for user orders: {uid}
FirebaseDatabaseHelper: Found X orders for user: {uid}
FirebaseDatabaseHelper: Order {orderId}: status=processing, totalAmount=...
OrdersActivity: 📡 Real-time order update received: X orders
OrdersActivity: Parsed order: {orderNumber}, status=Processing
OrdersActivity: ✅ UI updated with X orders (real-time)
```

### 3. If You Don't See These Logs

**Problem:** Listener not set up

**Check:**
1. User is logged in (check if `uid` is not null)
2. OrdersActivity is open
3. Firebase is initialized
4. Check for errors in logcat

## Test Real-Time Updates

### Step 1: Place an Order
1. Open Android app
2. Add items to cart
3. Place an order
4. Go to Orders page

**Expected Logs:**
```
OrdersActivity: Setting up real-time order listener for user: {uid}
FirebaseDatabaseHelper: ✅ Real-time listener attached to: user_order/{uid}
```

### Step 2: Change Order Status in Firebase/Web
1. Open Firebase Console or web dashboard
2. Find the order
3. Change status from "pending" to "processing"

**Expected Logs (in Android app):**
```
FirebaseDatabaseHelper: 📡 Real-time update detected for user orders: {uid}
OrdersActivity: 📡 Real-time order update received: X orders
OrdersActivity: Parsed order: ORD-XXX, status=Processing
OrdersActivity: ✅ UI updated with X orders (real-time)
```

**Expected Behavior:**
- Order status changes from "Pending" to "Processing" in the app
- Status badge/color updates automatically
- No manual refresh needed

## Common Issues

### Issue 1: No Listener Setup Logs

**Cause:** User not logged in or OrdersActivity not opening

**Solution:**
1. Check if user is logged in
2. Verify OrdersActivity opens correctly
3. Check for errors in logcat

### Issue 2: Listener Set Up But No Updates

**Cause:** Order status not changing in Firebase

**Solution:**
1. Check Firebase Console - verify order exists
2. Check order status in Firebase
3. Verify status field is being updated
4. Check if order is in `user_order/{uid}` path

### Issue 3: Updates Received But UI Not Updating

**Cause:** UI update on wrong thread or adapter not updating

**Solution:**
1. Check logcat for "✅ UI updated" message
2. Verify adapter.submitList() is called
3. Check for errors in order parsing

## Debug Commands

### Filter Logcat for Real-Time Updates

```bash
# Android Studio Logcat filters:
OrdersActivity
FirebaseDatabaseHelper
```

### Check Firebase Data

1. Open Firebase Console
2. Go to Realtime Database
3. Navigate to: `user_order/{uid}/{orderId}`
4. Check `status` field
5. Change status and watch Android logcat

### Verify Listener is Active

1. Open OrdersActivity in app
2. Check logcat for listener setup
3. Change order status in Firebase
4. Watch for real-time update logs

## Success Indicators

✅ Listener setup logs appear when OrdersActivity opens
✅ Real-time update logs appear when status changes
✅ UI updates automatically without refresh
✅ Status badges/colors update correctly
✅ No errors in logcat

## Next Steps

1. Test with real order from app
2. Change status in Firebase/Web
3. Verify UI updates automatically
4. Check logcat for any errors
5. Report any issues found

