# Code to add to Flask backend (ki.py) - update_order_status function
# This code should be added AFTER updating the main order path in Firebase

# ============================================================================
# ADD THIS CODE AFTER UPDATING /order/{order_id}/status
# ============================================================================

# After updating /order/{order_id}/status, also update /user_order/{uid}/{order_id}/status
try:
    print(f"\n🔄 Updating user_order path for order status change...")
    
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
    
    # Method 2: Get from MySQL user (if order has user_id)
    if not firebase_uid and order and hasattr(order, 'user_id') and order.user_id:
        try:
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
    
    # Update user_order path if Firebase UID is found
    if firebase_uid:
        try:
            user_order_ref = firebase_db.reference(f'/user_order/{firebase_uid}/{firebase_order_id}')
            
            # Update status in user_order path
            user_order_ref.update({'status': new_status.lower()})  # Use lowercase for consistency
            
            print(f"✅ Updated order status in user_order path:")
            print(f"   Path: /user_order/{firebase_uid}/{firebase_order_id}")
            print(f"   Status: {new_status.lower()}")
            
            # Also update the main order path status (if not already updated)
            # This ensures both paths are in sync
            try:
                main_order_ref = firebase_db.reference(f'/order/{firebase_order_id}')
                main_order_ref.update({'status': new_status.lower()})
                print(f"✅ Also updated main order path: /order/{firebase_order_id} -> {new_status.lower()}")
            except Exception as e:
                print(f"⚠️ Could not update main order path (may already be updated): {e}")
                
        except Exception as e:
            print(f"❌ Error updating user_order path: {e}")
            import traceback
            traceback.print_exc()
    else:
        print(f"⚠️ Firebase UID not found, cannot update user_order path")
        print(f"   Firebase Order ID: {firebase_order_id}")
        if 'mysql_order_id' in locals():
            print(f"   MySQL Order ID: {mysql_order_id}")
        if order and hasattr(order, 'user_id'):
            print(f"   MySQL User ID: {order.user_id}")
        print(f"   Tip: Make sure the order has a customerId field in Firebase")
        
except Exception as e:
    print(f"⚠️ Error in user_order update process: {e}")
    import traceback
    traceback.print_exc()
    # Don't fail the request if user_order update fails
    # The main order path update should still succeed

print(f"✅ Order status update completed\n")

# ============================================================================
# END OF CODE TO ADD
# ============================================================================

# Notes:
# 1. Replace `firebase_order_id` with the actual variable name used in your code
# 2. Replace `new_status` with the actual variable name for the new status
# 3. Replace `order` with the actual MySQL order object
# 4. Replace `firebase_db` with your Firebase database reference
# 5. Make sure `User` model is imported
# 6. The status is converted to lowercase for consistency with Android app

# Example integration:
# 
# @app.route('/api/orders/<order_id>/status', methods=['PUT'])
# @token_required
# def update_order_status(current_user, order_id):
#     # ... existing code to update MySQL order status ...
#     
#     # ... existing code to update Firebase /order/{order_id}/status ...
#     
#     # ADD THE CODE ABOVE HERE to also update /user_order/{uid}/{order_id}/status
#     
#     return jsonify({'success': True, 'message': 'Order status updated'})

