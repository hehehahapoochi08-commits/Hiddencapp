# Flask API Endpoints for Delivery Addresses

## Overview
This document describes the Flask API endpoints needed to sync delivery addresses between the Android app and MySQL database.

## Required Endpoints

### 1. Save Delivery Address
**Endpoint:** `POST /api/user/delivery-addresses/save`

**Request Body:**
```json
{
    "user_id": 1,
    "user_email": "user@example.com",
    "username": "john_doe",
    "address_id": "addr_123456789",
    "label": "Home",
    "municipality": "Calamba",
    "barangay": "Poblacion",
    "specific_address": "123 Main Street, Building A",
    "is_default": true
}
```

**Response:**
```json
{
    "success": true,
    "message": "Delivery address saved successfully",
    "address_id": "addr_123456789"
}
```

### 2. Get Delivery Addresses
**Endpoint:** `POST /api/user/delivery-addresses/get`

**Request Body:**
```json
{
    "user_id": 1
}
```

**Response:**
```json
{
    "success": true,
    "addresses": [
        {
            "address_id": "addr_123456789",
            "label": "Home",
            "municipality": "Calamba",
            "barangay": "Poblacion",
            "specific_address": "123 Main Street, Building A",
            "is_default": true,
            "created_at": "2025-01-09 10:00:00",
            "updated_at": "2025-01-09 10:00:00"
        }
    ]
}
```

### 3. Update Delivery Address
**Endpoint:** `POST /api/user/delivery-addresses/update`

**Request Body:**
```json
{
    "user_id": 1,
    "user_email": "user@example.com",
    "username": "john_doe",
    "address_id": "addr_123456789",
    "label": "Home",
    "municipality": "Calamba",
    "barangay": "Poblacion",
    "specific_address": "123 Main Street, Building A, Unit 5",
    "is_default": true
}
```

**Response:**
```json
{
    "success": true,
    "message": "Delivery address updated successfully"
}
```

### 4. Delete Delivery Address
**Endpoint:** `POST /api/user/delivery-addresses/delete`

**Request Body:**
```json
{
    "user_id": 1,
    "address_id": "addr_123456789"
}
```

**Response:**
```json
{
    "success": true,
    "message": "Delivery address deleted successfully"
}
```

### 5. Sync Delivery Addresses (Bulk)
**Endpoint:** `POST /api/user/delivery-addresses/sync`

**Request Body:**
```json
{
    "user_id": 1,
    "user_email": "user@example.com",
    "username": "john_doe",
    "addresses": [
        {
            "address_id": "addr_123456789",
            "label": "Home",
            "municipality": "Calamba",
            "barangay": "Poblacion",
            "specific_address": "123 Main Street",
            "is_default": true
        },
        {
            "address_id": "addr_987654321",
            "label": "Office",
            "municipality": "Biñan",
            "barangay": "De La Paz",
            "specific_address": "456 Office Building",
            "is_default": false
        }
    ]
}
```

**Response:**
```json
{
    "success": true,
    "message": "Delivery addresses synced successfully",
    "synced_count": 2
}
```

## Implementation Notes

1. **Database Table:** Use the `user_delivery_addresses` table created by `mysql_delivery_addresses_table.sql`
2. **User Validation:** Verify that the `user_id` exists in the `users` table
3. **Default Address:** When setting an address as default, update all other addresses for that user to `is_default = FALSE`
4. **Error Handling:** Return appropriate error messages if:
   - User not found
   - Invalid address data
   - Database connection error
5. **Security:** Validate user_id matches the authenticated user (if using authentication)

## Example Flask Route Implementation

```python
from flask import request, jsonify
from your_database import db
from your_models import UserDeliveryAddress

@app.route('/api/user/delivery-addresses/save', methods=['POST'])
def save_delivery_address():
    try:
        data = request.get_json()
        user_id = data.get('user_id')
        address_id = data.get('address_id')
        label = data.get('label')
        municipality = data.get('municipality')
        barangay = data.get('barangay')
        specific_address = data.get('specific_address')
        is_default = data.get('is_default', False)
        
        # If setting as default, unset other defaults
        if is_default:
            UserDeliveryAddress.query.filter_by(
                user_id=user_id,
                is_default=True
            ).update({'is_default': False})
            db.session.commit()
        
        # Check if address exists
        existing = UserDeliveryAddress.query.filter_by(
            user_id=user_id,
            address_id=address_id
        ).first()
        
        if existing:
            # Update existing
            existing.label = label
            existing.municipality = municipality
            existing.barangay = barangay
            existing.specific_address = specific_address
            existing.is_default = is_default
        else:
            # Create new
            address = UserDeliveryAddress(
                user_id=user_id,
                user_email=data.get('user_email'),
                username=data.get('username'),
                address_id=address_id,
                label=label,
                municipality=municipality,
                barangay=barangay,
                specific_address=specific_address,
                is_default=is_default
            )
            db.session.add(address)
        
        db.session.commit()
        return jsonify({
            'success': True,
            'message': 'Delivery address saved successfully',
            'address_id': address_id
        })
    except Exception as e:
        db.session.rollback()
        return jsonify({
            'success': False,
            'message': str(e)
        }), 500
```


