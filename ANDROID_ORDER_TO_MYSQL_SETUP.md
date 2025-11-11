# Android App Orders to MySQL Database Setup

## ✅ Implementation Complete

Orders from the Android app are now automatically saved to the MySQL database (`afos.order` table).

## How It Works

### 1. Android App
- User places an order in the Android app
- Order is saved to Firebase Realtime Database (primary storage)
- Order is also sent to Flask API endpoint: `POST /api/orders/android`

### 2. Flask API Endpoint
- **Endpoint**: `/api/orders/android`
- **Method**: `POST`
- **Authentication**: None required (Android app specific)
- **Location**: `ki.py` (lines 2558-2803)

### 3. MySQL Database
- Order is saved to `afos.order` table
- Order items are saved to `order_items` table
- User is automatically created if not exists (based on email)
- Inventory is deducted based on menu item recipes

## Data Flow

```
Android App
    ↓
Firebase Realtime Database (primary)
    ↓
Flask API: POST /api/orders/android
    ↓
MySQL Database: afos.order table
    ↓
Web Orders Management Page
```

## Testing

### 1. Start Flask Server
```bash
cd "C:\Users\JOANNA MARIE\Downloads\system123\AFOSU2025_NEW_COPY 7 medyo kumpleto na may nangyayare na"
venv\Scripts\activate
python ki.py
```

### 2. Place Order in Android App
1. Open Android app
2. Add items to cart
3. Proceed to checkout
4. Place order

### 3. Check Android Logcat
Look for these log messages:
```
DataManager: Order saved to Firebase: ORD-XXX
MySQLSyncHelper: Order sent to MySQL successfully: ORD-XXX
```

### 4. Check Flask Server Logs
Look for these messages:
```
✅ Order created successfully from Android app: Order ID X, User: Y
✅ Order X synced to Firebase successfully
```

### 5. Verify in MySQL Database
```sql
-- Check if order was saved
SELECT * FROM afos.order ORDER BY id DESC LIMIT 1;

-- Check order items
SELECT * FROM afos.order_item WHERE order_id = <order_id>;

-- Check if user was created
SELECT * FROM afos.user WHERE email = '<customer_email>';
```

### 6. Check Web Orders Management
- Open web orders management page
- Order should appear in "Pending Orders"
- Order ID should match the one in MySQL database

## Troubleshooting

### Order Not Appearing in MySQL

1. **Check Flask Server is Running**
   - Flask server must be running on `http://192.168.1.14:5000`
   - Check Flask server logs for errors

2. **Check API URL in Android App**
   - Open `app/src/main/java/com/example/hiddencapp/utils/ApiConfig.kt`
   - Verify `BASE_URL` matches Flask server IP address
   - Current: `http://192.168.1.14:5000`

3. **Check Network Connectivity**
   - Android device and Flask server must be on same network
   - Test connection: Open browser on Android device, go to `http://192.168.1.14:5000`

4. **Check Flask Server Logs**
   - Look for error messages in Flask server console
   - Common errors:
     - Database connection error
     - Menu item not found
     - User creation failed

5. **Check Android Logcat**
   - Filter by "MySQLSyncHelper" or "DataManager"
   - Look for error messages:
     - `Failed to send order to MySQL`
     - `HTTP error sending order to MySQL`

### Menu Item Not Found

**Error**: `Menu item "XXX" not found in database`

**Solution**:
- Menu item names in Android app must match exactly with MySQL database
- Check `afos.menu_item` table for exact menu item names
- Case-sensitive matching

### User Not Found / User Creation Failed

**Error**: `Failed to create user account`

**Solution**:
- Check if email already exists in `afos.user` table
- Check database constraints (username must be unique, email must be unique)
- Check Flask server logs for specific error

### Database Connection Error

**Error**: Database connection failed

**Solution**:
- Verify MySQL server is running
- Check database credentials in `ki.py`:
  ```python
  app.config['SQLALCHEMY_DATABASE_URI'] = 'mysql+pymysql://root:123456789@localhost/afos'
  ```
- Test database connection manually

## API Request Format

### Request
```json
POST /api/orders/android
Content-Type: application/json

{
  "order_number": "ORD-001-1234",
  "customer_name": "John Doe",
  "contact_number": "+1234567890",
  "customer_email": "john@example.com",
  "firebase_uid": "firebase-user-id-123",
  "delivery_address": "123 Main St, Barangay, Municipality",
  "delivery_area": "Barangay, Municipality",
  "total_price": 500.00,
  "status": "Pending",
  "payment_method": "cash",
  "special_instructions": "Municipality: ..., Barangay: ..., Phone: ..., Email: ...",
  "items": [
    {
      "menu_item_name": "Pizza",
      "quantity": 2,
      "price": 250.00
    }
  ]
}
```

### Response (Success)
```json
{
  "success": true,
  "order_id": 123,
  "message": "Order created successfully",
  "order_number": "ORD-000123"
}
```

### Response (Error)
```json
{
  "success": false,
  "error": "Error message here"
}
```

## Database Schema

### Orders Table
```sql
CREATE TABLE orders (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT,
    rider_id INT,
    total_price FLOAT,
    status VARCHAR(50) DEFAULT 'Pending',
    created_at DATETIME,
    customer_name VARCHAR(100),
    contact_number VARCHAR(20),
    delivery_address TEXT,
    delivery_area VARCHAR(100),
    delivery_province VARCHAR(100),
    delivery_barangay VARCHAR(100),
    free_shipping BOOLEAN,
    discount INT,
    special_instructions TEXT,
    payment_method VARCHAR(50),
    ...
);
```

### Order Items Table
```sql
CREATE TABLE order_item (
    id INT PRIMARY KEY AUTO_INCREMENT,
    order_id INT,
    menu_item_id INT,
    quantity INT,
    price FLOAT,
    ...
);
```

## Notes

- **Firebase is Primary**: Orders are always saved to Firebase first
- **MySQL is Secondary**: Orders are sent to MySQL for web orders management
- **Error Handling**: If MySQL sync fails, order creation still succeeds (Firebase is primary)
- **User Creation**: Users are automatically created if they don't exist (based on email)
- **Menu Item Lookup**: Menu items are looked up by name (not ID) from Android app
- **Inventory Deduction**: Inventory is automatically deducted based on menu item recipes
- **Status**: Orders are saved with status "Pending" (capital P) to match database default

## Next Steps

1. ✅ Flask API endpoint created
2. ✅ Android app updated to send orders to MySQL
3. ⏳ Test order creation from Android app
4. ⏳ Verify orders appear in web orders management
5. ⏳ Verify orders appear in MySQL database

## Support

If you encounter any issues:
1. Check Flask server logs
2. Check Android logcat
3. Check MySQL database directly
4. Verify network connectivity
5. Verify API URL configuration

