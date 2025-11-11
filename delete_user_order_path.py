"""
Script to delete user_order path from Firebase Realtime Database
Run this script to remove all user_order data from Firebase
"""
import firebase_admin
from firebase_admin import credentials, db
import os

def initialize_firebase():
    """Initialize Firebase Admin SDK"""
    try:
        # Check if Firebase is already initialized
        if not firebase_admin._apps:
            # Try to find service account file
            service_account_path = os.getenv('GOOGLE_APPLICATION_CREDENTIALS')
            if not service_account_path:
                default_path = os.path.join(os.path.dirname(__file__), 'firebase-service-account.json')
                if os.path.exists(default_path):
                    service_account_path = default_path
            
            if service_account_path and os.path.exists(service_account_path):
                cred = credentials.Certificate(service_account_path)
                firebase_admin.initialize_app(cred, {
                    'databaseURL': os.getenv('FIREBASE_DATABASE_URL', 'https://fos-restaurant-system-default-rtdb.asia-southeast1.firebasedatabase.app/')
                })
            else:
                # Use default credentials
                firebase_admin.initialize_app(options={
                    'databaseURL': os.getenv('FIREBASE_DATABASE_URL', 'https://fos-restaurant-system-default-rtdb.asia-southeast1.firebasedatabase.app/')
                })
            print("✅ Firebase initialized successfully")
        else:
            print("✅ Firebase already initialized")
        return True
    except Exception as e:
        print(f"❌ Error initializing Firebase: {e}")
        return False

def delete_user_order_path():
    """Delete the entire user_order path from Firebase"""
    try:
        print("\n" + "="*70)
        print("🗑️  DELETING user_order PATH FROM FIREBASE")
        print("="*70)
        
        # Get reference to user_order path
        user_order_ref = db.reference('user_order')
        
        # Check if user_order path exists
        user_orders = user_order_ref.get()
        if user_orders:
            user_count = len(user_orders) if isinstance(user_orders, dict) else 0
            print(f"📦 Found {user_count} user(s) with orders in user_order path")
            
            # Count total orders
            total_orders = 0
            if isinstance(user_orders, dict):
                for uid, orders in user_orders.items():
                    if isinstance(orders, dict):
                        total_orders += len(orders)
            
            print(f"📦 Total orders in user_order path: {total_orders}")
            
            # Ask for confirmation
            print("\n⚠️  WARNING: This will delete ALL data in the user_order path!")
            print("   This action cannot be undone.")
            response = input("\nDo you want to continue? (yes/no): ")
            
            if response.lower() != 'yes':
                print("❌ Operation cancelled")
                return False
            
            # Delete the entire user_order path
            print("\n🗑️  Deleting user_order path...")
            user_order_ref.delete()
            print("✅ user_order path deleted successfully!")
            
            # Verify deletion
            verify_ref = db.reference('user_order')
            verify_data = verify_ref.get()
            if verify_data is None:
                print("✅ Verification: user_order path is now empty/removed")
            else:
                print("⚠️  Warning: user_order path still exists (might have rules preventing deletion)")
            
        else:
            print("ℹ️  user_order path is already empty or does not exist")
        
        print("="*70 + "\n")
        return True
        
    except Exception as e:
        print(f"❌ Error deleting user_order path: {e}")
        import traceback
        traceback.print_exc()
        return False

if __name__ == "__main__":
    print("🔥 Firebase user_order Path Deletion Script")
    print("="*70)
    
    if initialize_firebase():
        delete_user_order_path()
    else:
        print("❌ Failed to initialize Firebase. Please check your credentials.")

