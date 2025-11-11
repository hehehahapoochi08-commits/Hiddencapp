# Update Order Status to user_order Path

## Problem
When the web dashboard updates an order status from "pending" to "processing", it only updates the `/order/{order_id}/status` path in Firebase. However, the Android app is listening to `/user_order/{uid}/{order_id}/status` path, so it doesn't see the status change.

## Solution
Update the Flask backend's `update_order_status` endpoint to also update the `user_order` path when the status changes.

## Changes Needed in Flask Backend (ki.py)

### 1. Find the update_order_status endpoint
Look for: `@app.route('/api/orders/<order_id>/status', methods=['PUT'])`

### 2. After updating Firebase at `/order/{order_id}/status`, also update `/user_order/{uid}/{order_id}/status`

### 3. Get Firebase UID from the order
- From MySQL order: Get `user_id` from order, then get user's email
- From Firebase order: Get `customerId` field
- Look up Firebase UID from user table or Firebase user collection

### 4. Update both paths:
```python
# Update main order path (existing)
order_ref = firebase_db.reference(f'/order/{firebase_order_id}')
order_ref.update({'status': new_status})

# ALSO update user_order path (NEW)
if firebase_uid:
    user_order_ref = firebase_db.reference(f'/user_order/{firebase_uid}/{firebase_order_id}')
    user_order_ref.update({'status': new_status})
    print(f"✅ Updated order status in user_order path: /user_order/{firebase_uid}/{firebase_order_id} -> {new_status}")
```

## Implementation Steps

1. **Find the update_order_status function in ki.py**
2. **Get Firebase UID from order:**
   - If order has `user_id`, get user from MySQL
   - Get user's email
   - Find Firebase UID from Firebase Auth or user table
   - OR get `customerId` from Firebase order data
3. **Update both Firebase paths:**
   - `/order/{order_id}/status` (existing)
   - `/user_order/{uid}/{order_id}/status` (new)
4. **Add logging for debugging**

## Expected Result

When an admin accepts an order from the web dashboard:
1. Order status is updated in MySQL
2. Order status is updated in `/order/{order_id}/status` in Firebase
3. Order status is also updated in `/user_order/{uid}/{order_id}/status` in Firebase
4. Android app's real-time listener detects the change
5. Order status in Android app updates from "Pending" to "Processing"

## Testing

1. Accept an order from web dashboard
2. Check Firebase Console:
   - `/order/{order_id}/status` should be "processing"
   - `/user_order/{uid}/{order_id}/status` should also be "processing"
3. Check Android app:
   - Order status should update automatically from "Pending" to "Processing"

## Files to Modify

- `C:\Users\JOANNA MARIE\Downloads\system123\AFOSU2025_NEW_COPY 7 medyo kumpleto na may nangyayare na\ki.py`
  - Function: `update_order_status` (around line 2464)
  - Add code to update `user_order` path

