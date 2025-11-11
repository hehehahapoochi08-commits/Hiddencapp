# Firebase to MySQL Auto-Sync Setup

## Overview

This service automatically syncs orders from Firebase Realtime Database to MySQL database. When an order is placed in the Android app and saved to Firebase, it will automatically appear in the MySQL `afos.order` table.

## How It Works

1. **Android App** places order → Saves to **Firebase Realtime Database** (`/order` path)
2. **Firebase to MySQL Sync Service** polls Firebase every 5 seconds for new orders
3. **Sync Service** detects new orders and creates them in **MySQL** (`afos.order` table)
4. **Web Orders Management** shows orders from MySQL database

## Setup

### Step 1: Verify Flask Server is Running

The sync service starts automatically when Flask server starts:

```bash
cd "C:\Users\JOANNA MARIE\Downloads\system123\AFOSU2025_NEW_COPY 7 medyo kumpleto na may nangyayare na"
venv\Scripts\activate
python ki.py
```

You should see:
```
🔄 Starting Firebase → MySQL Sync Service...
✅ Firebase initialized
📡 Setting up order polling (checks every 5 seconds)...
✅ Order polling started (checks every 5 seconds)
✅ Firebase → MySQL sync service started in background
```

### Step 2: Verify Firebase Configuration

Make sure Firebase is properly configured:
- Firebase project ID: `fos-restaurant-system`
- Firebase Database URL: `https://fos-restaurant-system-default-rtdb.asia-southeast1.firebasedatabase.app/`
- Service account JSON file: `firebase-service-account.json`

### Step 3: Test the Sync

1. **Place an order from Android app:**
   - Add items to cart
   - Proceed to checkout
   - Place order

2. **Check Flask server logs:**
   You should see:
   ```
   🔔 Syncing order from Firebase: ORD-001-1234
      Order data keys: ['customerName', 'customerId', 'items', ...]
   ✅ Created guest user for order: ID=X, Email=...
   ✅ Created X order items
   ✅ Created new order in MySQL: ID=X, Firebase Order ID=ORD-001-1234
   ```

3. **Verify in MySQL:**
   ```sql
   SELECT * FROM afos.order ORDER BY id DESC LIMIT 1;
   ```

## How Orders Are Synced

### Order Data Mapping

| Firebase Field | MySQL Field | Notes |
|----------------|-------------|-------|
| `customerName` | `customer_name` | Customer name |
| `customerId` | `user_id` | Maps to MySQL user by email |
| `totalAmount` | `total_price` | Order total |
| `status` | `status` | Converted to MySQL format |
| `deliveryAddress` | `delivery_address` | Delivery address |
| `paymentMethod` | `payment_method` | Payment method |
| `notes` | `special_instructions` | Special instructions |
| `items[]` | `order_item` table | Order items |
| `createdAt` | `created_at` | Order creation timestamp |

### User Mapping

- If user exists in MySQL (by email) → Use existing user
- If user doesn't exist → Create guest user with:
  - Username: `guest_{firebase_uid}`
  - Email: From notes or `{firebase_uid}@firebase.local`
  - Role: `customer`

### Menu Item Mapping

- Menu items are matched by name
- If menu item not found → Order item is skipped (warning logged)

### Order Status Conversion

| Firebase Status | MySQL Status |
|-----------------|--------------|
| `pending` | `Pending` |
| `confirmed` | `Processing` |
| `preparing` | `Processing` |
| `ready` | `Ready for Pickup` |
| `out_for_delivery` | `Out for Delivery` |
| `delivered` | `Delivered` |
| `cancelled` | `Cancelled` |

## Polling Frequency

- **Polling Interval:** 5 seconds
- **Order Window:** Only orders from last 24 hours are synced
- **Duplicate Prevention:** Synced orders are tracked to avoid duplicates

## Troubleshooting

### Issue: Orders Not Syncing

**Symptoms:**
- Orders in Firebase but not in MySQL
- No logs in Flask server

**Solutions:**
1. **Check Flask server is running:**
   ```bash
   python ki.py
   ```

2. **Check Firebase initialization:**
   - Look for: `✅ Firebase initialized`
   - If error, check Firebase credentials

3. **Check order polling:**
   - Look for: `✅ Order polling started`
   - Check logs for: `🔔 Syncing order from Firebase`

4. **Check Firebase orders:**
   - Verify orders exist in Firebase: `/order` path
   - Check order structure matches expected format

### Issue: Orders Syncing But Items Missing

**Symptoms:**
- Order created but no order items
- Warning: `⚠️ Menu item not found`

**Solutions:**
1. **Check menu item names:**
   - Verify menu item names in Firebase match MySQL
   - Case-sensitive matching

2. **Check MySQL menu items:**
   ```sql
   SELECT id, name FROM afos.menu_item;
   ```

3. **Update menu item names:**
   - Either update Firebase order items
   - Or update MySQL menu item names

### Issue: User Creation Failing

**Symptoms:**
- Error creating guest user
- Order not synced

**Solutions:**
1. **Check database permissions:**
   - Verify MySQL user has INSERT permissions

2. **Check user table structure:**
   ```sql
   DESCRIBE afos.user;
   ```

3. **Check for duplicate emails:**
   - Verify email uniqueness constraint

## Monitoring

### Flask Server Logs

Watch for these log messages:
- `🔔 Syncing order from Firebase: {order_id}` - Order being synced
- `✅ Created new order in MySQL: ID={id}` - Order successfully created
- `❌ Error syncing order: {error}` - Error syncing order

### MySQL Database

Check orders:
```sql
SELECT * FROM afos.order ORDER BY id DESC LIMIT 10;
```

Check order items:
```sql
SELECT * FROM afos.order_item WHERE order_id IN (
    SELECT id FROM afos.order ORDER BY id DESC LIMIT 10
);
```

## Performance

- **Polling Interval:** 5 seconds (configurable)
- **Order Window:** 24 hours (configurable)
- **Duplicate Prevention:** In-memory set (persists during service run)
- **Thread Safety:** Uses Flask app context for database operations

## Configuration

### Change Polling Interval

Edit `firebase_to_mysql_sync.py`:
```python
# Poll every 5 seconds
time.sleep(5)  # Change this value
```

### Change Order Window

Edit `firebase_to_mysql_sync.py`:
```python
if (current_time - order_time).total_seconds() > 86400:  # 24 hours
    # Change 86400 to desired seconds
```

## Success Criteria

✅ Orders from Android app appear in Firebase
✅ Orders from Firebase appear in MySQL within 5-10 seconds
✅ Orders appear in web orders management
✅ Order items are correctly mapped
✅ Users are created or matched correctly

## Next Steps

1. **Start Flask server** - Sync service starts automatically
2. **Place test order** - From Android app
3. **Verify sync** - Check Flask logs and MySQL database
4. **Monitor** - Watch for errors and sync issues

## Support

If orders are not syncing:
1. Check Flask server logs
2. Check Firebase orders exist
3. Check MySQL database
4. Verify Firebase configuration
5. Check network connectivity

