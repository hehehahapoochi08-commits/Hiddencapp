# Test Flask Endpoint - Android Orders

## Quick Test

### 1. Test if Flask Server is Running

Open browser or use curl:
```
http://192.168.1.14:5000/api/orders/android
```

Should return:
```json
{"message": "Android orders endpoint is active", "status": "ok"}
```

### 2. Test from Android Device Browser

On your Android device, open browser and go to:
```
http://192.168.1.14:5000/api/orders/android
```

Should show the same message.

### 3. Check Flask Server Logs

When you place an order from Android app, you should see in Flask server console:

```
======================================================================
📱 ANDROID ORDER REQUEST RECEIVED
======================================================================
📦 Request method: POST
📦 Content-Type: application/json
📦 Remote Address: 192.168.x.x
...
```

If you DON'T see this, it means:
- Request is not reaching Flask server
- Check API URL in Android app
- Check network connectivity
- Check Flask server is running

### 4. Common Issues

#### Issue: No logs in Flask server
**Cause**: Request not reaching Flask server
**Solution**: 
- Verify Flask server is running
- Verify API URL: `http://192.168.1.14:5000`
- Check firewall settings
- Test from Android device browser

#### Issue: Connection refused
**Cause**: Flask server not running or wrong port
**Solution**:
- Start Flask server: `python ki.py`
- Verify server is listening on port 5000
- Check if another process is using port 5000

#### Issue: Timeout
**Cause**: Network connectivity issue
**Solution**:
- Verify Android device and Flask server are on same network
- Check IP address is correct
- Try ping from Android device to Flask server IP

#### Issue: 404 Not Found
**Cause**: Wrong endpoint URL
**Solution**:
- Verify endpoint: `/api/orders/android`
- Check Flask routes
- Test endpoint with browser first

### 5. Debug Steps

1. **Verify Flask Server is Running:**
   ```bash
   python ki.py
   ```
   Should see: `* Running on http://127.0.0.1:5000`

2. **Test Endpoint with Browser:**
   Open browser and go to: `http://192.168.1.14:5000/api/orders/android`
   Should see: `{"message": "Android orders endpoint is active", "status": "ok"}`

3. **Check Android App Logs:**
   Filter by "MySQLSyncHelper" in logcat
   Look for:
   - "Sending order to MySQL via Flask API"
   - "Response code: XXX"
   - Any error messages

4. **Check Flask Server Logs:**
   When placing order, should see:
   - "📱 ANDROID ORDER REQUEST RECEIVED"
   - Request data
   - Any error messages

5. **Verify Network:**
   - Android device and Flask server on same WiFi network
   - Flask server IP: `192.168.1.14`
   - Port: `5000`
   - Test from Android browser: `http://192.168.1.14:5000/api/orders/android`

### 6. Manual Test with curl (if available)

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

This should create a test order in MySQL database.

