# Function to update order status in both /order and /user_order paths in Firebase
# Add this function to your Flask backend (ki.py) and call it when updating order status

def update_order_status_in_firebase(order_id, new_status, firebase_db, order=None):
    """
    Update order status in both Firebase paths:
    1. /order/{order_id}/status - Main order path
    2. /user_order/{uid}/{order_id}/status - User-specific order path (for Android app)
    
    Args:
        order_id: Firebase order ID (e.g., "ORD-007-8735") or MySQL order ID (integer)
        new_status: New status value (e.g., "processing", "pending")
        firebase_db: Firebase database reference
        order: MySQL Order object (optional, for getting user info)
    
    Returns:
        tuple: (success: bool, firebase_uid: str or None, error_message: str or None)
    """
    try:
        print(f"\n🔄 Updating order status in Firebase: {order_id} -> {new_status}")
        
        # Convert status to lowercase for consistency
        new_status_lower = new_status.lower()
        
        # Determine Firebase order ID
        firebase_order_id = None
        mysql_order_id = None
        
        # Check if order_id is a Firebase ID (string) or MySQL ID (integer)
        if isinstance(order_id, str) and order_id.startswith('ORD-'):
            firebase_order_id = order_id
            # Try to extract MySQL order ID from Firebase ID (e.g., "ORD-007-8735" -> 7)
            try:
                parts = order_id.split('-')
                if len(parts) >= 2:
                    mysql_order_id = int(parts[1])
            except:
                pass
        elif isinstance(order_id, int) or (isinstance(order_id, str) and order_id.isdigit()):
            mysql_order_id = int(order_id)
            # Generate Firebase order ID from MySQL ID
            firebase_order_id = f"ORD-{str(mysql_order_id).zfill(6)}-{int(time.time())}"
        else:
            firebase_order_id = order_id  # Use as-is
        
        print(f"   Firebase Order ID: {firebase_order_id}")
        if mysql_order_id:
            print(f"   MySQL Order ID: {mysql_order_id}")
        
        # Get Firebase UID from order
        firebase_uid = None
        
        # Method 1: Get from Firebase order data (customerId field)
        if firebase_order_id:
            try:
                firebase_order_ref = firebase_db.reference(f'/order/{firebase_order_id}')
                firebase_order_data = firebase_order_ref.get()
                if firebase_order_data:
                    firebase_uid = firebase_order_data.get('customerId')
                    if firebase_uid:
                        print(f"✅ Found Firebase UID from order data: {firebase_uid}")
            except Exception as e:
                print(f"⚠️ Could not get Firebase UID from order data: {e}")
        
        # Method 2: Get from MySQL user (if order object is provided)
        if not firebase_uid and order and hasattr(order, 'user_id') and order.user_id:
            try:
                from models import User  # Adjust import as needed
                user = User.query.get(order.user_id)
                if user and user.email:
                    print(f"🔍 Looking up Firebase UID for user email: {user.email}")
                    # Look up in Firebase /user path by email
                    try:
                        users_ref = firebase_db.reference('/user')
                        users = users_ref.get()
                        if users:
                            for uid, user_data in users.items():
                                if isinstance(user_data, dict) and user_data.get('email') == user.email:
                                    firebase_uid = uid
                                    print(f"✅ Found Firebase UID from user lookup: {firebase_uid}")
                                    break
                    except Exception as e:
                        print(f"⚠️ Could not lookup Firebase UID from /user path: {e}")
            except Exception as e:
                print(f"⚠️ Could not get Firebase UID from MySQL user: {e}")
        
        # Method 3: Search all orders in Firebase to find matching order
        if not firebase_uid:
            try:
                print(f"🔍 Searching Firebase orders for order ID: {firebase_order_id}")
                all_orders_ref = firebase_db.reference('/order')
                all_orders = all_orders_ref.get()
                if all_orders:
                    for order_key, order_data in all_orders.items():
                        # Check if this is the order we're looking for
                        if order_key == firebase_order_id or (isinstance(order_data, dict) and order_data.get('id') == firebase_order_id):
                            if isinstance(order_data, dict) and 'customerId' in order_data:
                                firebase_uid = order_data['customerId']
                                print(f"✅ Found Firebase UID from order search: {firebase_uid}")
                                break
            except Exception as e:
                print(f"⚠️ Could not search for Firebase UID in orders: {e}")
        
        # Update main order path
        try:
            main_order_ref = firebase_db.reference(f'/order/{firebase_order_id}')
            main_order_ref.update({'status': new_status_lower})
            print(f"✅ Updated main order path: /order/{firebase_order_id} -> {new_status_lower}")
        except Exception as e:
            print(f"⚠️ Could not update main order path: {e}")
            return (False, firebase_uid, f"Failed to update main order path: {str(e)}")
        
        # Update user_order path if Firebase UID is found
        if firebase_uid:
            try:
                user_order_ref = firebase_db.reference(f'/user_order/{firebase_uid}/{firebase_order_id}')
                user_order_ref.update({'status': new_status_lower})
                print(f"✅ Updated user_order path: /user_order/{firebase_uid}/{firebase_order_id} -> {new_status_lower}")
                return (True, firebase_uid, None)
            except Exception as e:
                print(f"❌ Error updating user_order path: {e}")
                import traceback
                traceback.print_exc()
                return (False, firebase_uid, f"Failed to update user_order path: {str(e)}")
        else:
            print(f"⚠️ Firebase UID not found, cannot update user_order path")
            print(f"   Firebase Order ID: {firebase_order_id}")
            if mysql_order_id:
                print(f"   MySQL Order ID: {mysql_order_id}")
            if order and hasattr(order, 'user_id'):
                print(f"   MySQL User ID: {order.user_id}")
            print(f"   Tip: Make sure the order has a customerId field in Firebase")
            return (True, None, "Main order path updated, but user_order path not updated (Firebase UID not found)")
        
    except Exception as e:
        print(f"❌ Error in update_order_status_in_firebase: {e}")
        import traceback
        traceback.print_exc()
        return (False, None, f"Error: {str(e)}")


# ============================================================================
# USAGE EXAMPLE - Add this to your update_order_status endpoint
# ============================================================================

# @app.route('/api/orders/<order_id>/status', methods=['PUT'])
# @token_required
# def update_order_status(current_user, order_id):
#     try:
#         # Get request data
#         data = request.get_json()
#         new_status = data.get('status')
#         
#         # ... existing code to update MySQL order status ...
#         
#         # Get order from MySQL (if needed)
#         # order = Order.query.get(mysql_order_id)
#         
#         # Update Firebase (both paths)
#         success, firebase_uid, error = update_order_status_in_firebase(
#             order_id=order_id,
#             new_status=new_status,
#             firebase_db=firebase_db,  # Your Firebase database reference
#             order=order  # Optional: MySQL order object
#         )
#         
#         if success:
#             if firebase_uid:
#                 print(f"✅ Order status updated in both Firebase paths")
#             else:
#                 print(f"⚠️ Order status updated in main path only (Firebase UID not found)")
#         else:
#             print(f"❌ Failed to update Firebase: {error}")
#             # Don't fail the request if Firebase update fails
#         
#         return jsonify({'success': True, 'message': 'Order status updated successfully'})
#         
#     except Exception as e:
#         return jsonify({'success': False, 'error': str(e)}), 500

