"""
Test script to verify Android orders endpoint is working
Run this to test if the endpoint can save orders to MySQL
"""

import requests
import json

# Flask server URL
BASE_URL = "http://192.168.1.14:5000"
ENDPOINT = f"{BASE_URL}/api/orders/android"

# Test order data
test_order = {
    "order_number": "TEST-ORD-001",
    "customer_name": "Test Customer",
    "contact_number": "1234567890",
    "customer_email": "test@example.com",
    "firebase_uid": "test_firebase_uid_123",
    "delivery_address": "123 Test Street, Test Barangay, Test Municipality",
    "delivery_area": "Test Barangay, Test Municipality",
    "total_price": 500.0,
    "status": "Pending",
    "payment_method": "cash",
    "special_instructions": "Test order from script",
    "items": [
        {
            "menu_item_name": "Pizza",  # Change this to match an actual menu item in your database
            "quantity": 2,
            "price": 250.0
        }
    ]
}

def test_endpoint():
    print("=" * 70)
    print("Testing Android Orders Endpoint")
    print("=" * 70)
    print(f"URL: {ENDPOINT}")
    print(f"Method: POST")
    print(f"Data: {json.dumps(test_order, indent=2)}")
    print("=" * 70)
    
    try:
        # Test GET request first
        print("\n1. Testing GET request (endpoint health check)...")
        response = requests.get(ENDPOINT, timeout=10)
        print(f"   Status Code: {response.status_code}")
        print(f"   Response: {response.json()}")
        
        if response.status_code == 200:
            print("   ✅ Endpoint is accessible!")
        else:
            print(f"   ❌ Endpoint returned status {response.status_code}")
            return False
        
        # Test POST request
        print("\n2. Testing POST request (create order)...")
        response = requests.post(
            ENDPOINT,
            json=test_order,
            headers={"Content-Type": "application/json"},
            timeout=30
        )
        
        print(f"   Status Code: {response.status_code}")
        print(f"   Response: {response.text}")
        
        if response.status_code == 201:
            result = response.json()
            if result.get('success'):
                print(f"   ✅ Order created successfully!")
                print(f"   Order ID: {result.get('order_id')}")
                print(f"   Order Number: {result.get('order_number')}")
                return True
            else:
                print(f"   ❌ Order creation failed: {result.get('error')}")
                return False
        else:
            print(f"   ❌ Request failed with status {response.status_code}")
            try:
                error_data = response.json()
                print(f"   Error: {error_data.get('error', 'Unknown error')}")
            except:
                print(f"   Error: {response.text}")
            return False
            
    except requests.exceptions.ConnectionError as e:
        print(f"   ❌ Connection Error: Cannot connect to {BASE_URL}")
        print(f"   Make sure Flask server is running on {BASE_URL}")
        return False
    except requests.exceptions.Timeout as e:
        print(f"   ❌ Timeout: Request took too long")
        return False
    except Exception as e:
        print(f"   ❌ Error: {str(e)}")
        import traceback
        traceback.print_exc()
        return False

if __name__ == '__main__':
    print("\n🔧 Testing Android Orders Endpoint\n")
    success = test_endpoint()
    
    if success:
        print("\n" + "=" * 70)
        print("✅ TEST PASSED - Order endpoint is working!")
        print("=" * 70)
        print("\nNext steps:")
        print("1. Check MySQL database: SELECT * FROM afos.order ORDER BY id DESC LIMIT 1;")
        print("2. Place order from Android app")
        print("3. Check Flask server logs for detailed information")
    else:
        print("\n" + "=" * 70)
        print("❌ TEST FAILED - Endpoint is not working!")
        print("=" * 70)
        print("\nTroubleshooting:")
        print("1. Make sure Flask server is running: python ki.py")
        print("2. Check Flask server logs for errors")
        print("3. Verify API URL: http://192.168.1.14:5000")
        print("4. Check network connectivity")
        print("5. Check firewall settings")

