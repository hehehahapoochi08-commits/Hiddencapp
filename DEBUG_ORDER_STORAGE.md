# Debug: Orders Not Storing in MySQL

## Problem
Orders from Android app are not being stored in MySQL database (`afos.order` table).

## Changes Made

### 1. Enhanced Logging in Flask API (`ki.py`)
- Added detailed logging for every step of order creation
- Logs request data, user lookup, menu item lookup, and database operations
- Verifies order was saved after commit

### 2. Enhanced Logging in Android App
- Added detailed logging in `MySQLSyncHelper.kt`
- Added detailed logging in `DataManager.kt`
- Logs request data, response codes, and error messages

## How to Debug

### Step 1: Check Flask Server Logs

When you place an order, you should see logs like this:

```
======================================================================
📱 ANDROID ORDER REQUEST RECEIVED
======================================================================
📦 Request method: POST
📦 Content-Type: application/json
📦 Request data received: {...}
📋 Validating order data...
   Customer Name: ...
   Customer Phone: ...
   Customer Email: ...
   Firebase UID: ...
   Delivery Address: ...
   Total Price: ...
   Items Count: ...
🔍 Looking up user by email: ...
✅ User found: ID=X, Email=...
🔍 Processing X menu items...
   Item 1: ... x... = ...
   ✅ Found menu item: ID=X, Name=..., Price=...
💾 Saving order to database...
✅ Order created in database: ID=X
💾 Creating X order items...
   ✅ Added order item: ... x... @ ...
💾 Committing order to database...
✅ Order committed to database successfully!
✅ Order verified in database: ID=X, User ID=X, Status=Pending
======================================================================
✅ ORDER CREATED SUCCESSFULLY!
   Order ID: X
   Order Number: ORD-XXXXXX
   User ID: X
   Total Price: ...
   Items: X
   Status: Pending
======================================================================
```

### Step 2: Check Android Logcat

Filter by "MySQLSyncHelper" or "DataManager" and look for:

```
DataManager: Attempting to send order to MySQL: ORD-XXX
DataManager:   Customer: ... (...)
DataManager:   Total Price: ...
DataManager:   Items: X
MySQLSyncHelper: Preparing to send order to MySQL: ORD-XXX
MySQLSyncHelper: Sending order to: http://192.168.1.14:5000/api/orders/android
MySQLSyncHelper: Executing HTTP request...
MySQLSyncHelper: Response code: 201
MySQLSyncHelper: Response body: {"success":true,"order_id":X,...}
MySQLSyncHelper: ✅ Order sent to MySQL successfully: ORD-XXX (ID: X)
DataManager: ✅ Order sent to MySQL successfully: ORD-XXX
```

### Step 3: Check MySQL Database

```sql
-- Check latest orders
SELECT * FROM afos.order ORDER BY id DESC LIMIT 5;

-- Check order items
SELECT * FROM afos.order_item WHERE order_id = <order_id>;

-- Check if user exists
SELECT * FROM afos.user WHERE email = '<customer_email>';
```

## Common Issues

### Issue 1: Request Not Reaching Flask Server

**Symptoms:**
- No logs in Flask server
- Android logcat shows connection error

**Solution:**
1. Verify Flask server is running: `python ki.py`
2. Verify API URL in `ApiConfig.kt`: `http://192.168.1.14:5000`
3. Verify Android device and Flask server are on same network
4. Test connection: Open browser on Android, go to `http://192.168.1.14:5000`

### Issue 2: User Not Found / User Creation Failed

**Symptoms:**
- Flask logs show: `⚠️ User not found for email: ...`
- Flask logs show: `❌ Error creating user: ...`

**Solution:**
1. Check if email is provided in order data
2. Check database constraints (username/email must be unique)
3. Check Flask server logs for specific error

### Issue 3: Menu Item Not Found

**Symptoms:**
- Flask logs show: `❌ Menu item "XXX" not found in database`
- Error response: `Menu item "XXX" not found in database`

**Solution:**
1. Verify menu item names in Android app match exactly with MySQL database
2. Check `afos.menu_item` table for exact menu item names
3. Case-sensitive matching - names must match exactly

### Issue 4: Database Connection Error

**Symptoms:**
- Flask logs show database connection error
- Error: `OperationalError` or `Database connection failed`

**Solution:**
1. Verify MySQL server is running
2. Check database credentials in `ki.py`:
   ```python
   app.config['SQLALCHEMY_DATABASE_URI'] = 'mysql+pymysql://root:123456789@localhost/afos'
   ```
3. Test database connection manually

### Issue 5: Order Saved But Not Visible

**Symptoms:**
- Flask logs show: `✅ Order committed to database successfully!`
- But order doesn't appear in web orders management

**Solution:**
1. Check if order is in database: `SELECT * FROM afos.order WHERE id = <order_id>;`
2. Check order status - should be "Pending"
3. Check web orders management page filters
4. Verify web orders management is loading from correct database

## Testing Steps

1. **Start Flask Server:**
   ```bash
   cd "C:\Users\JOANNA MARIE\Downloads\system123\AFOSU2025_NEW_COPY 7 medyo kumpleto na may nangyayare na"
   venv\Scripts\activate
   python ki.py
   ```

2. **Place Order in Android App:**
   - Add items to cart
   - Proceed to checkout
   - Fill in delivery details
   - Place order

3. **Check Flask Server Logs:**
   - Look for "ANDROID ORDER REQUEST RECEIVED"
   - Check for any error messages
   - Verify order was saved: "✅ Order committed to database successfully!"

4. **Check Android Logcat:**
   - Filter by "MySQLSyncHelper"
   - Check for "✅ Order sent to MySQL successfully"
   - Check for any error messages

5. **Verify in MySQL:**
   ```sql
   SELECT * FROM afos.order ORDER BY id DESC LIMIT 1;
   SELECT * FROM afos.order_item WHERE order_id = <order_id>;
   ```

6. **Check Web Orders Management:**
   - Open web orders management page
   - Order should appear in "Pending Orders"

## Next Steps

If orders are still not being stored:

1. **Share Flask Server Logs:**
   - Copy the logs from Flask server when placing an order
   - Look for any error messages

2. **Share Android Logcat:**
   - Filter by "MySQLSyncHelper" or "DataManager"
   - Copy the logs when placing an order

3. **Check Database:**
   - Verify MySQL server is running
   - Verify database `afos` exists
   - Verify table `order` exists
   - Check table structure: `DESCRIBE afos.order;`

4. **Verify API URL:**
   - Check `ApiConfig.kt` - should be `http://192.168.1.14:5000`
   - Verify Flask server is running on this address
   - Test connection from Android device browser

## Notes

- Orders are saved to `afos.order` table (not `user_order` table)
- Orders are linked to users via `user_id` foreign key
- If user doesn't exist, it will be created automatically
- Menu items are looked up by name (case-sensitive)
- Order status is set to "Pending" by default

