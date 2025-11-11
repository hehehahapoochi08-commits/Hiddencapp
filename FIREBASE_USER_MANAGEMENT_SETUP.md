# Firebase User Management Setup

## Overview

The User Management system in the web dashboard now uses **Firebase Realtime Database** as the primary data source instead of MySQL. All user operations (create, read, update, delete) are performed directly on Firebase.

## Changes Made

### 1. Flask Backend Endpoints Updated

All user management endpoints now use Firebase Realtime Database:

- **GET `/api/users`** - Fetches all users from Firebase `/user` path
- **POST `/api/users`** - Creates new user in Firebase Auth and Realtime Database
- **GET `/api/users/<user_id>`** - Gets single user from Firebase by UID
- **PUT `/api/users/<user_id>`** - Updates user in Firebase Realtime Database
- **PUT `/api/users/<user_id>/status`** - Updates user status in Firebase
- **DELETE `/api/users/<user_id>`** - Deletes user from Firebase Realtime Database and Firebase Auth

### 2. User ID Format

- **Before (MySQL)**: Integer IDs (e.g., `1`, `2`, `3`)
- **Now (Firebase)**: Firebase UID strings (e.g., `abc123def456`, `xyz789uvw012`)

### 3. User Data Structure

Users are stored in Firebase Realtime Database at `/user/{uid}` with the following structure:

```json
{
  "uid": "firebase_uid",
  "username": "johndoe",
  "email": "john@example.com",
  "first_name": "John",
  "last_name": "Doe",
  "name": "John Doe",
  "phone": "1234567890",
  "role": "customer",
  "vehicle_info": "",
  "avatar": "",
  "profileImageUrl": "",
  "isActive": true,
  "status": "active",
  "createdAt": 1234567890000,
  "created_at": "2024-01-01T00:00:00Z",
  "updatedAt": 1234567890000,
  "updated_at": "2024-01-01T00:00:00Z"
}
```

## How It Works

### Creating Users

1. **Web Dashboard**: Admin creates user via User Management page
2. **Flask Backend**: Creates user in Firebase Auth (for authentication)
3. **Flask Backend**: Saves user data to Firebase Realtime Database at `/user/{uid}`
4. **User Management**: User appears in the list immediately

### Updating Users

1. **Web Dashboard**: Admin edits user via User Management page
2. **Flask Backend**: Updates user data in Firebase Realtime Database
3. **Flask Backend**: Updates email in Firebase Auth (if email changed)
4. **User Management**: User list updates automatically

### Deleting Users

1. **Web Dashboard**: Admin deletes user via User Management page
2. **Flask Backend**: Deletes user data from Firebase Realtime Database
3. **Flask Backend**: Deletes user from Firebase Auth
4. **User Management**: User is removed from the list

### Viewing Users

1. **Web Dashboard**: User Management page loads
2. **Flask Backend**: Fetches all users from Firebase `/user` path
3. **Web Dashboard**: Displays users in the list

## Firebase Authentication Integration

When creating users from the web dashboard:

1. User is created in **Firebase Auth** with email and password
2. User data is saved to **Firebase Realtime Database** at `/user/{uid}`
3. User can login via Android app using Firebase Auth credentials

## Status Field

- **`isActive`**: Boolean field in Firebase (true/false)
- **`status`**: String field in Firebase ("active", "inactive", "block")
- When updating status, both fields are updated
- Firebase Auth user is also enabled/disabled based on status

## Notes

- **User IDs**: Now use Firebase UID (string) instead of MySQL integer ID
- **No MySQL Dependency**: User management no longer depends on MySQL `users` table
- **Firebase Auth**: Users created from web dashboard can login via Android app
- **Real-time Updates**: Changes in Firebase are reflected immediately
- **Orders**: Orders still reference users by `customerId` (Firebase UID) in Firebase

## Testing

1. **Create User**:
   - Go to User Management page
   - Click "Add New User"
   - Fill in user details
   - Submit form
   - User should appear in the list

2. **Update User**:
   - Click "Edit" on a user
   - Modify user details
   - Save changes
   - User should update in the list

3. **Delete User**:
   - Click "Delete" on a user
   - Confirm deletion
   - User should be removed from the list

4. **View Users**:
   - Open User Management page
   - All users from Firebase should be displayed

## Troubleshooting

### Users Not Appearing

1. Check Firebase Realtime Database: `/user` path should contain user data
2. Check Flask server logs for errors
3. Verify Firebase is initialized correctly
4. Check browser console for JavaScript errors

### User Creation Fails

1. Check Firebase Auth permissions
2. Verify email is unique
3. Check Flask server logs for errors
4. Verify Firebase service account has proper permissions

### User Update Fails

1. Check if user exists in Firebase
2. Verify Firebase UID is correct
3. Check Flask server logs for errors
4. Verify Firebase permissions

### User Deletion Fails

1. Check if user exists in Firebase
2. Verify Firebase UID is correct
3. Check Flask server logs for errors
4. Verify Firebase permissions

## Migration from MySQL

If you have existing users in MySQL that you want to migrate to Firebase:

1. Export users from MySQL
2. Create users in Firebase Auth
3. Save user data to Firebase Realtime Database
4. Update user references in orders (if needed)

Note: The user sync service (`firebase_to_mysql_sync.py`) can sync users from Firebase to MySQL, but the web dashboard now reads directly from Firebase.

