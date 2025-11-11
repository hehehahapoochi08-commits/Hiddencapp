# Order Sync to Web Orders Management Setup

## Overview
Orders placed in the Android app are now automatically sent to the Flask API (MySQL database) so they appear in the web orders management page.

## How It Works

### Android App Flow
1. User places an order in the Android app
2. Order is saved to Firebase Realtime Database (primary storage)
3. Order is also sent to Flask API (`POST /api/orders`) to save in MySQL
4. Order appears in web orders management page

### Data Flow
```
Android App → Firebase Realtime Database (primary)
           → Flask API → MySQL Database → Web Orders Management
```

## Implementation Details

### 1. MySQLSyncHelper.kt
- Added `sendOrderToMySQL()` function
- Sends order data to Flask API endpoint: `POST /api/orders`
- Handles order items, customer info, delivery address, etc.

### 2. DataManager.kt
- Updated `saveOrderToFirebase()` to also call `MySQLSyncHelper.sendOrderToMySQL()`
- Orders are saved to both Firebase and MySQL
- If MySQL sync fails, order creation still succeeds (Firebase is primary)

### 3. Order Data Format
The Android app sends orders with the following format:

```json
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

## Flask API Implementation

### Endpoint: `POST /api/orders/android`

✅ **IMPLEMENTED** - A new endpoint has been added to `ki.py` that handles Android app orders without requiring authentication.

### How It Works:

The endpoint (`/api/orders/android`) handles:

1. ✅ **Accepts order data** from Android app (no authentication required)
2. ✅ **Maps Firebase UID to MySQL user_id**:
   - Finds user in MySQL by `customer_email`
   - If user doesn't exist, creates a new user record automatically
   - Uses MySQL `user_id` for the order
3. ✅ **Looks up menu items**:
   - Finds menu items by `menu_item_name` (not ID)
   - Gets `menu_item_id` from MySQL database
   - Returns error if menu item not found
4. ✅ **Generates order ID**:
   - MySQL automatically generates integer ID (auto-increment)
   - Order is saved to `afos.order` table
5. ✅ **Saves order to MySQL**:
   - Inserts into `orders` table in `afos` database
   - Inserts order items into `order_items` table
   - Sets status to "Pending"
   - Deducts inventory based on recipes
   - Syncs to Firebase (optional)
6. ✅ **Returns response**:
   ```json
   {
     "success": true,
     "message": "Order created successfully",
     "order_id": 123,
     "order_number": "ORD-000123"
   }
   ```

## Flask API Implementation Example

```python
@app.route('/api/orders', methods=['POST'])
def create_order():
    try:
        data = request.get_json()
        
        # Map Firebase UID to MySQL user_id
        firebase_uid = data.get('firebase_uid')
        customer_email = data.get('customer_email')
        user = User.query.filter_by(email=customer_email).first()
        
        if not user:
            # Create new user from Firebase data
            user = User(
                email=customer_email,
                username=customer_email.split('@')[0],
                first_name=data.get('customer_name', '').split()[0] if data.get('customer_name') else '',
                last_name=' '.join(data.get('customer_name', '').split()[1:]) if len(data.get('customer_name', '').split()) > 1 else '',
                phone=data.get('contact_number', ''),
                role='customer'
            )
            db.session.add(user)
            db.session.commit()
        
        # Generate order ID (next available integer)
        last_order = Order.query.order_by(Order.id.desc()).first()
        order_id = (last_order.id + 1) if last_order else 1
        
        # Create order
        order = Order(
            id=order_id,
            user_id=user.id,
            customer_name=data.get('customer_name', ''),
            contact_number=data.get('contact_number', ''),
            delivery_address=data.get('delivery_address', ''),
            delivery_area=data.get('delivery_area', ''),
            total_price=float(data.get('total_price', 0)),
            status=data.get('status', 'Pending'),
            payment_method=data.get('payment_method', 'cash'),
            special_instructions=data.get('special_instructions', ''),
            created_at=datetime.now()
        )
        db.session.add(order)
        db.session.commit()
        
        # Create order items
        items = data.get('items', [])
        for item_data in items:
            menu_item_name = item_data.get('menu_item_name')
            menu_item = MenuItem.query.filter_by(name=menu_item_name).first()
            
            if menu_item:
                order_item = OrderItem(
                    order_id=order_id,
                    menu_item_id=menu_item.id,
                    quantity=int(item_data.get('quantity', 1)),
                    price=float(item_data.get('price', 0))
                )
                db.session.add(order_item)
        
        db.session.commit()
        
        return jsonify({
            'success': True,
            'message': 'Order created successfully',
            'order_id': order_id
        }), 200
        
    except Exception as e:
        db.session.rollback()
        return jsonify({
            'success': False,
            'message': f'Error creating order: {str(e)}'
        }), 500
```

## Testing

### Test Order Creation
1. Place an order in the Android app
2. Check Android logcat for:
   - `"Order saved to Firebase: ORD-XXX"`
   - `"Order sent to MySQL successfully: ORD-XXX"`
3. Check Flask server logs for order creation
4. Verify order appears in web orders management page

### Troubleshooting

#### Order not appearing in web
1. **Check Flask API endpoint**: Ensure `POST /api/orders` is implemented
2. **Check API URL**: Verify `ApiConfig.BASE_URL` in Android app matches Flask server
3. **Check logs**: Look for errors in Android logcat and Flask server logs
4. **Check MySQL**: Verify order was inserted into `orders` table
5. **Check user mapping**: Ensure Firebase UID is mapped to MySQL user_id correctly

#### MySQL sync fails
- Order is still saved to Firebase (primary storage)
- Check network connectivity between Android app and Flask server
- Check Flask server is running and accessible
- Check API endpoint URL and format

## Notes

- **Firebase is primary**: Orders are always saved to Firebase first
- **MySQL is secondary**: Orders are sent to MySQL for web orders management
- **Error handling**: If MySQL sync fails, order creation still succeeds
- **User mapping**: Flask API needs to map Firebase UID to MySQL user_id
- **Menu item lookup**: Flask API needs to look up menu items by name to get ID

## Next Steps

1. **Implement Flask API endpoint** (`POST /api/orders`) if not already implemented
2. **Test order creation** from Android app
3. **Verify orders appear** in web orders management page
4. **Handle edge cases** (user not found, menu item not found, etc.)

