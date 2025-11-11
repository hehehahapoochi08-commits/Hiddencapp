# Fix: Orders Not Storing in MySQL Database

## Problem
Orders are being stored in Firebase but NOT in MySQL database (`afos.order` table is empty).

## Root Cause Analysis

### Possible Issues:
1. **Flask API not receiving request** - Request not reaching Flask server
2. **Flask API receiving but failing** - Request received but error in processing
3. **Database connection issue** - Flask can't connect to MySQL
4. **Data validation failing** - Required fields missing or incorrect format
5. **Network connectivity** - Android app can't reach Flask server

## Debugging Steps

### Step 1: Verify Flask Server is Running

1. **Start Flask Server:**
   ```bash
   cd "C:\Users\JOANNA MARIE\Downloads\system123\AFOSU2025_NEW_COPY 7 medyo kumpleto na may nangyayare na"
   venv\Scripts\activate
   python ki.py
   ```

2. **Test Endpoint in Browser:**
   Open browser and go to:
   ```
   http://192.168.1.14:5000/api/orders/android
   ```
   
   Should return:
   ```json
   {"message": "Android orders endpoint is active", "status": "ok"}
   ```

3. **Test from Android Device Browser:**
   On your Android device, open browser and go to:
   ```
   http://192.168.1.14:5000/api/orders/android
   ```
   
   Should show the same message.

### Step 2: Check Flask Server Logs

When you place an order from Android app, **watch the Flask server console**. You should see:

```
======================================================================
📱 ANDROID ORDER REQUEST RECEIVED
======================================================================
📦 Request method: POST
📦 Content-Type: application/json
📦 Remote Address: 192.168.x.x
📦 Request data received: {...}
```

**If you DON'T see this:**
- Request is NOT reaching Flask server
- Check API URL in Android app
- Check network connectivity
- Check firewall settings

### Step 3: Check Android Logcat

1. **Open Android Studio Logcat**
2. **Filter by:** `MySQLSyncHelper` or `DataManager`
3. **Look for:**
   ```
   MySQLSyncHelper: Sending order to MySQL via Flask API
   MySQLSyncHelper: URL: http://192.168.1.14:5000/api/orders/android
   MySQLSyncHelper: Response code: XXX
   MySQLSyncHelper: Response body: {...}
   ```

**If you see error:**
- Connection refused → Flask server not running
- Timeout → Network connectivity issue
- 404 Not Found → Wrong endpoint URL
- 400 Bad Request → Invalid data format

### Step 4: Verify Database Connection

1. **Check MySQL is Running:**
   ```bash
   # Windows
   net start MySQL
   # or check Services
   ```

2. **Test Database Connection:**
   ```sql
   -- Connect to MySQL
   mysql -u root -p
   
   -- Use database
   USE afos;
   
   -- Check if table exists
   SHOW TABLES;
   
   -- Check table structure
   DESCRIBE `order`;
   ```

3. **Check Flask Database Config:**
   In `ki.py`, verify:
   ```python
   app.config['SQLALCHEMY_DATABASE_URI'] = 'mysql+pymysql://root:123456789@localhost/afos'
   ```

## Common Issues and Solutions

### Issue 1: Request Not Reaching Flask Server

**Symptoms:**
- No logs in Flask server
- Android logcat shows connection error
- Error: "Connection refused" or "Timeout"

**Solutions:**
1. **Verify Flask server is running:**
   ```bash
   python ki.py
   ```
   Should see: `* Running on http://127.0.0.1:5000`

2. **Verify API URL in Android app:**
   Check `ApiConfig.kt`:
   ```kotlin
   const val BASE_URL = "http://192.168.1.14:5000"
   const val CREATE_ORDER = "$BASE_URL/api/orders/android"
   ```

3. **Verify network connectivity:**
   - Android device and Flask server on same WiFi network
   - Test from Android browser: `http://192.168.1.14:5000/api/orders/android`
   - Check firewall settings (allow Python/Flask)

4. **Check Flask server is listening on all interfaces:**
   In `ki.py`, change:
   ```python
   if __name__ == '__main__':
       app.run(host='0.0.0.0', port=5000, debug=True)
   ```

### Issue 2: Flask Receiving Request But Failing

**Symptoms:**
- Flask logs show: "📱 ANDROID ORDER REQUEST RECEIVED"
- But order not saved in database
- Error in Flask logs

**Solutions:**
1. **Check Flask server logs for errors:**
   - Look for: `❌ ERROR CREATING ORDER`
   - Check error message
   - Check stack trace

2. **Common errors:**
   - **User not found:** Create user first or check email
   - **Menu item not found:** Check menu item names match exactly
   - **Database connection error:** Check MySQL is running
   - **Missing required fields:** Check data format

### Issue 3: Database Connection Error

**Symptoms:**
- Flask logs show: `OperationalError` or database connection error
- Error: "Can't connect to MySQL server"

**Solutions:**
1. **Verify MySQL is running:**
   ```bash
   # Windows
   net start MySQL
   ```

2. **Check database credentials:**
   In `ki.py`:
   ```python
   app.config['SQLALCHEMY_DATABASE_URI'] = 'mysql+pymysql://root:123456789@localhost/afos'
   ```
   - Verify username: `root`
   - Verify password: `123456789`
   - Verify database: `afos`

3. **Test database connection:**
   ```python
   from ki import db
   try:
       db.engine.connect()
       print("✅ Database connection successful")
   except Exception as e:
       print(f"❌ Database connection failed: {e}")
   ```

### Issue 4: Data Validation Failing

**Symptoms:**
- Flask logs show: `❌ Missing required order information`
- Error: 400 Bad Request

**Solutions:**
1. **Check Android app is sending all required fields:**
   - `customer_name`
   - `contact_number` (or `customer_phone`)
   - `delivery_address`
   - `total_price`
   - `items` (array)

2. **Check data format:**
   - `total_price` should be a number (float)
   - `items` should be an array of objects
   - Each item should have `menu_item_name`, `quantity`, `price`

3. **Check Flask logs for missing fields:**
   - Flask will log which fields are missing
   - Update Android app to send missing fields

### Issue 5: Menu Item Not Found

**Symptoms:**
- Flask logs show: `❌ Menu item "XXX" not found in database`
- Error: 404 Not Found

**Solutions:**
1. **Verify menu item names match exactly:**
   - Check `afos.menu_item` table
   - Menu item names are case-sensitive
   - Must match exactly (including spaces, capitalization)

2. **Check available menu items:**
   ```sql
   SELECT id, name FROM afos.menu_item;
   ```

3. **Update Android app:**
   - Use exact menu item names from database
   - Or update database to match Android app names

## Testing Checklist

- [ ] Flask server is running
- [ ] Flask server is accessible from Android device
- [ ] MySQL database is running
- [ ] Database `afos` exists
- [ ] Table `order` exists
- [ ] API URL in Android app is correct
- [ ] Network connectivity between Android and Flask server
- [ ] Firewall allows connections
- [ ] Flask server logs show request received
- [ ] Android logcat shows request sent
- [ ] No errors in Flask server logs
- [ ] No errors in Android logcat
- [ ] Order appears in MySQL database

## Quick Test

### Test 1: Test Flask Endpoint
```bash
# From browser or curl
curl http://192.168.1.14:5000/api/orders/android
```
Should return: `{"message": "Android orders endpoint is active", "status": "ok"}`

### Test 2: Test Order Creation (Manual)
```bash
curl -X POST http://192.168.1.14:5000/api/orders/android \
  -H "Content-Type: application/json" \
  -d '{
    "customer_name": "Test User",
    "contact_number": "1234567890",
    "customer_email": "test@example.com",
    "firebase_uid": "test123",
    "delivery_address": "Test Address",
    "delivery_area": "Test Area",
    "total_price": 100.0,
    "payment_method": "cash",
    "items": [
      {
        "menu_item_name": "Test Item",
        "quantity": 1,
        "price": 100.0
      }
    ]
  }'
```

### Test 3: Verify in Database
```sql
SELECT * FROM afos.order ORDER BY id DESC LIMIT 1;
```

## Next Steps

1. **Place an order from Android app**
2. **Check Flask server logs** - Look for "📱 ANDROID ORDER REQUEST RECEIVED"
3. **Check Android logcat** - Look for "MySQLSyncHelper" logs
4. **Check MySQL database** - Verify order was saved
5. **Share logs** - If still not working, share Flask server logs and Android logcat

## Expected Behavior

When order is placed:
1. ✅ Order saved to Firebase (already working)
2. ✅ Request sent to Flask API
3. ✅ Flask API receives request
4. ✅ Flask API saves to MySQL
5. ✅ Order appears in `afos.order` table
6. ✅ Order appears in web orders management

## If Still Not Working

Share the following:
1. **Flask server logs** when placing order
2. **Android logcat** (filter by "MySQLSyncHelper")
3. **MySQL database** - Check if order exists
4. **Network test** - Can Android device reach Flask server?

