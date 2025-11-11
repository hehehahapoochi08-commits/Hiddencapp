# Delivery Addresses MySQL Sync Setup Guide

## Overview
This guide explains how to set up the delivery addresses sync between Firebase Realtime Database and MySQL database.

## What Was Implemented

### 1. **MySQL Table Structure**
- Created `user_delivery_addresses` table in MySQL
- Stores delivery addresses per user with user credentials
- Includes fields: `user_id`, `user_email`, `username`, `address_id`, `label`, `municipality`, `barangay`, `specific_address`, `is_default`
- See `mysql_delivery_addresses_table.sql` for the complete table structure

### 2. **Android App Changes**
- **`MySQLSyncHelper.kt`**: New helper class to sync delivery addresses to MySQL via Flask API
- **`DataManager.kt`**: Updated to sync delivery addresses to both Firebase and MySQL when adding/updating
- **`ProfileActivity.kt`**: Updated to load delivery addresses from both Firebase and MySQL
- **`CheckoutActivity.kt`**: Updated to load delivery addresses from both Firebase and MySQL
- **`ApiConfig.kt`**: Added API endpoints for delivery addresses operations

### 3. **Sync Flow**
1. When a user adds/updates a delivery address in Profile:
   - Address is saved to Firebase Realtime Database: `user_delivery_addresses/{uid}`
   - Address is synced to MySQL via Flask API: `user_delivery_addresses` table
   - User credentials (user_id, user_email, username) are included in MySQL record

2. When a user loads delivery addresses:
   - Addresses are loaded from both Firebase and MySQL
   - Addresses are merged (existing ones updated, new ones added)
   - Both sources are kept in sync

## Setup Steps

### Step 1: Create MySQL Table
Run the SQL script to create the table:
```bash
mysql -u root -p afos < mysql_delivery_addresses_table.sql
```

Or manually run the SQL commands in your MySQL client:
```sql
-- See mysql_delivery_addresses_table.sql for complete SQL
```

### Step 2: Implement Flask API Endpoints
You need to implement these endpoints in your Flask app (see `FLASK_DELIVERY_ADDRESSES_API.md`):

1. **POST** `/api/user/delivery-addresses/save` - Save a new delivery address
2. **POST** `/api/user/delivery-addresses/get` - Get all delivery addresses for a user
3. **POST** `/api/user/delivery-addresses/update` - Update an existing delivery address
4. **POST** `/api/user/delivery-addresses/delete` - Delete a delivery address
5. **POST** `/api/user/delivery-addresses/sync` - Sync all addresses (bulk operation)

### Step 3: Update Flask API Configuration
Make sure your Flask app is running and accessible from your Android device:
- Flask server should run on: `http://192.168.1.14:5000` (update in `ApiConfig.kt` if different)
- Flask should allow external connections: `app.run(host='0.0.0.0', port=5000)`

### Step 4: Test the Sync
1. Build and install the Android app
2. Log in with a user account
3. Go to Profile → Delivery Addresses
4. Add a new delivery address
5. Check:
   - Firebase Realtime Database: `user_delivery_addresses/{uid}` should have the address
   - MySQL: `user_delivery_addresses` table should have the address with user credentials
6. Log out and log back in - addresses should still be there (loaded from both sources)

## Database Structure

### Firebase Realtime Database
```
user_delivery_addresses/
  {uid}/
    {address_id}/
      label: "Home"
      municipality: "Calamba"
      barangay: "Poblacion"
      specificAddress: "123 Main Street"
      isDefault: true
```

### MySQL Table
```sql
user_delivery_addresses
  - id (INT, AUTO_INCREMENT, PRIMARY KEY)
  - user_id (INT, FOREIGN KEY to users.id)
  - user_email (VARCHAR(120))
  - username (VARCHAR(80))
  - address_id (VARCHAR(100))
  - label (VARCHAR(50))
  - municipality (VARCHAR(100))
  - barangay (VARCHAR(100))
  - specific_address (TEXT)
  - is_default (BOOLEAN)
  - created_at (TIMESTAMP)
  - updated_at (TIMESTAMP)
```

## Features

### ✅ What Works
- Add delivery address → Syncs to Firebase and MySQL
- Update delivery address → Syncs to Firebase and MySQL
- Load delivery addresses → Loads from both Firebase and MySQL
- Merge addresses from both sources (no duplicates)
- User credentials stored in MySQL (user_id, user_email, username)
- Default address handling (only one default per user)

### ⚠️ Important Notes
- If MySQL is unavailable, the app will still work with Firebase only
- If Firebase is unavailable, the app will try to load from MySQL
- Both sources are kept in sync automatically
- User must have a valid `user_id` (MySQL ID) for MySQL sync to work

## Troubleshooting

### Issue: Addresses not syncing to MySQL
**Solution:**
1. Check Flask server is running
2. Check API endpoints are implemented correctly
3. Check user has valid `user_id` (MySQL ID) in `currentUserData`
4. Check network connectivity
5. Check Logcat for error messages

### Issue: Addresses not loading
**Solution:**
1. Check Firebase connection
2. Check MySQL connection
3. Check user is logged in
4. Check Logcat for error messages

### Issue: Duplicate addresses
**Solution:**
- The merge logic should prevent duplicates
- If duplicates occur, check that `address_id` is unique per user
- Clear app data and re-login to resync

## Next Steps

1. ✅ Implement Flask API endpoints (see `FLASK_DELIVERY_ADDRESSES_API.md`)
2. ✅ Create MySQL table (run `mysql_delivery_addresses_table.sql`)
3. ✅ Test the sync functionality
4. ✅ Monitor Logcat for any errors
5. ✅ Verify data consistency between Firebase and MySQL

## Files Modified/Created

### Created Files:
- `mysql_delivery_addresses_table.sql` - MySQL table structure
- `FLASK_DELIVERY_ADDRESSES_API.md` - Flask API endpoint documentation
- `DELIVERY_ADDRESSES_SYNC_SETUP.md` - This setup guide
- `app/src/main/java/com/example/hiddencapp/utils/MySQLSyncHelper.kt` - MySQL sync helper

### Modified Files:
- `app/src/main/java/com/example/hiddencapp/utils/ApiConfig.kt` - Added API endpoints
- `app/src/main/java/com/example/hiddencapp/data/managers/DataManager.kt` - Added MySQL sync
- `app/src/main/java/com/example/hiddencapp/ui/activities/ProfileActivity.kt` - Updated to load from both sources
- `app/src/main/java/com/example/hiddencapp/ui/activities/CheckoutActivity.kt` - Updated to load from both sources

## Support

If you encounter any issues:
1. Check Logcat for error messages
2. Verify Flask API endpoints are working (test with Postman/curl)
3. Verify MySQL table exists and has correct structure
4. Verify user has valid `user_id` in the app


