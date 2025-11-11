# Firebase User Sync to MySQL Setup

## Overview

This service automatically syncs users from Firebase Realtime Database to MySQL database. When a user registers in the Android app and their data is saved to Firebase, it will automatically appear in the MySQL `afos.users` table and be visible in the web dashboard's User Management page.

## How It Works

1. **Android App** user registers → Saves to **Firebase Realtime Database** (`/user/{uid}` path)
2. **Firebase to MySQL Sync Service** polls Firebase every 10 seconds for new users
3. **Sync Service** detects new users and creates/updates them in **MySQL** (`afos.users` table)
4. **Web User Management** shows users from MySQL database

## Setup

### Step 1: Verify Flask Server is Running

The sync service starts automatically when Flask server starts:

```bash
cd "C:\Users\JOANNA MARIE\Downloads\system123\AFOSU2025_NEW_COPY 7 medyo kumpleto na may nangyayare na"
venv\Scripts\activate
python ki.py
```

You should see:
```
🔄 Starting Firebase → MySQL Sync Service...
✅ Firebase initialized
📡 Setting up order polling (checks every 5 seconds)...
✅ Order polling started (checks every 5 seconds)
📡 Setting up user polling (checks every 10 seconds)...
✅ User polling started (checks every 10 seconds)
✅ Firebase → MySQL sync service started in background
```

### Step 2: Verify Firebase Configuration

Make sure Firebase is properly configured:
- Firebase project ID: `fos-restaurant-system`
- Firebase Database URL: `https://fos-restaurant-system-default-rtdb.asia-southeast1.firebasedatabase.app/`
- Service account JSON file: `firebase-service-account.json`

### Step 3: Test the Sync

1. **Register a new user from Android app:**
   - Open the Android app
   - Go to Registration
   - Fill in user details (name, email, phone, etc.)
   - Complete registration

2. **Check Flask server logs:**
   You should see:
   ```
   🔔 Syncing user from Firebase: {user_uid}
      User data keys: ['email', 'username', 'first_name', 'last_name', ...]
   📝 Creating new user in MySQL: Email=user@example.com
   ✅ Created new user in MySQL: ID=X, Email=user@example.com, Username=username
   ✅ Synced user back to Firebase with MySQL ID: X
   ```

3. **Verify in MySQL:**
   ```sql
   SELECT * FROM afos.users WHERE email = 'user@example.com';
   ```

4. **Check Web User Management:**
   - Open web dashboard
   - Go to User Management page
   - The new user should appear in the list

## How Users Are Synced

### User Data Mapping

| Firebase Field | MySQL Field | Notes |
|----------------|-------------|-------|
| `email` | `email` | Required, unique |
| `username` | `username` | Auto-generated from email if not provided |
| `first_name` | `first_name` | User's first name |
| `last_name` | `last_name` | User's last name |
| `phone` | `phone` | Phone number |
| `role` | `role` | Default: 'customer' |
| `vehicle_info` | `vehicle_info` | For riders |
| `avatar` / `profileImageUrl` | `avatar` | Profile image |
| `birthdate` | `birthdate` | Date of birth |
| `gender` | `gender` | Gender |
| `address` | `address` | Street address |
| `city` | `city` | City |
| `province` | `province` | Province |
| `postal_code` | `postal_code` | Postal code |
| `createdAt` / `created_at` | `created_at` | User creation timestamp |

### User Creation Logic

1. **Check if user exists in MySQL:**
   - Search by email (unique identifier)
   - If exists → Update missing fields from Firebase
   - If not exists → Create new user

2. **Username Generation:**
   - If username not provided → Generate from email prefix
   - Ensure username is unique (add counter if needed)

3. **Password Handling:**
   - Firebase-authenticated users have `password_hash = 'firebase_auth'`
   - These users can only login via Firebase (Android app)

4. **Profile Fields:**
   - All profile fields (birthdate, gender, address, etc.) are synced
   - Empty fields in Firebase are skipped (don't overwrite MySQL data)

### User Update Logic

- If user already exists in MySQL:
  - Update only empty/missing fields
  - Don't overwrite existing data (except for profile fields)
  - Update `updated_at` timestamp

## Troubleshooting

### Users Not Appearing in Web Dashboard

1. **Check Flask server logs:**
   - Look for sync errors
   - Check if user sync is running

2. **Check Firebase:**
   - Verify user exists in Firebase: `/user/{uid}`
   - Check if user has `email` field

3. **Check MySQL:**
   ```sql
   SELECT * FROM afos.users ORDER BY created_at DESC LIMIT 10;
   ```

4. **Check Sync Service:**
   - Verify sync service is running (check Flask logs)
   - Check if user UID is in synced_users set

### User Already Exists Error

- If user with same email already exists in MySQL, sync service will update existing user
- Check MySQL for duplicate emails:
  ```sql
  SELECT email, COUNT(*) as count FROM afos.users GROUP BY email HAVING count > 1;
  ```

### Missing User Data

- Check Firebase user data structure
- Verify all required fields are present (email, first_name, last_name)
- Check Flask logs for sync errors

## Manual Sync (If Needed)

If you need to manually sync existing users from Firebase to MySQL:

1. **Stop Flask server**

2. **Run sync script manually:**
   ```bash
   python firebase_to_mysql_sync.py
   ```

3. **Or use Python console:**
   ```python
   from firebase_to_mysql_sync import FirebaseToMySQLSync
   sync = FirebaseToMySQLSync()
   sync.start_listening()
   ```

## Notes

- Users are synced every 10 seconds (less frequent than orders)
- Sync service tracks synced users to avoid duplicates
- Users created in Firebase are automatically synced to MySQL
- User updates in Firebase are also synced to MySQL
- Users can only login via Android app (Firebase auth)
- Web dashboard users can login via MySQL (password auth)

