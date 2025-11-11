package com.example.hiddencapp.utils

import com.example.hiddencapp.models.*
import com.google.firebase.database.*
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FirebaseDatabaseHelper {
    private val database: FirebaseDatabase by lazy {
        FirebaseInitializer.getDatabase()
    }
    
    // Users
    fun saveUser(user: User) {
        try {
            android.util.Log.d("FirebaseDatabaseHelper", "Saving user to Firebase: ${user.uid}, email: ${user.email}")
            val userRef = database.getReference("user").child(user.uid)
            
            // Create map excluding password_hash (security - never store password hash in Firebase)
            val userData: HashMap<String, Any?> = hashMapOf<String, Any?>(
                "uid" to user.uid,
                "id" to user.id,
                "username" to user.username,
                "email" to user.email,
                // password_hash excluded for security
                "first_name" to user.first_name,
                "last_name" to user.last_name,
                "phone" to user.phone,
                "role" to user.role,
                "vehicle_info" to user.vehicle_info,
                "avatar" to user.avatar,
                "avatarRes" to user.avatarRes,
                "profileImageUrl" to user.profileImageUrl,
                "birthdate" to user.birthdate,
                "gender" to user.gender,
                "address" to user.address,
                "city" to user.city,
                "province" to user.province,
                "postal_code" to user.postal_code,
                "isActive" to user.isActive,
                "createdAt" to user.createdAt,
                "created_at" to user.created_at,
                "updatedAt" to user.updatedAt,
                "updated_at" to user.updated_at,
                "lastLoginAt" to user.lastLoginAt,
                "name" to user.name
            )
            
            userRef.setValue(userData)
                .addOnSuccessListener {
                    android.util.Log.d("FirebaseDatabaseHelper", "User saved successfully to Firebase: /user/${user.uid}")
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("FirebaseDatabaseHelper", "Failed to save user to Firebase: ${e.message}", e)
                }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error saving user: ${e.message}", e)
        }
    }
    
    suspend fun getUser(uid: String): User? {
        return try {
            val userRef = database.getReference("user").child(uid)
            val snapshot = userRef.get().await()
            
            if (snapshot.exists()) {
                val data = snapshot.value as? Map<*, *>
                data?.let {
                    User(
                        uid = uid,
                        id = (it["id"] as? Number)?.toInt() ?: 0,
                        username = it["username"]?.toString() ?: "",
                        email = it["email"]?.toString() ?: "",
                        first_name = it["first_name"]?.toString() ?: "",
                        last_name = it["last_name"]?.toString() ?: "",
                        phone = it["phone"]?.toString() ?: "",
                        role = it["role"]?.toString() ?: "customer",
                        vehicle_info = it["vehicle_info"]?.toString() ?: "",
                        avatar = it["avatar"]?.toString() ?: "",
                        avatarRes = (it["avatarRes"] as? Number)?.toInt() ?: 0,
                        profileImageUrl = it["profileImageUrl"]?.toString() ?: "",
                        birthdate = it["birthdate"]?.toString() ?: "",
                        gender = it["gender"]?.toString() ?: "",
                        address = it["address"]?.toString() ?: "",
                        city = it["city"]?.toString() ?: "",
                        province = it["province"]?.toString() ?: "",
                        postal_code = it["postal_code"]?.toString() ?: "",
                        isActive = (it["isActive"] as? Boolean) ?: true,
                        createdAt = (it["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        created_at = (it["created_at"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        updatedAt = (it["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        updated_at = (it["updated_at"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        lastLoginAt = (it["lastLoginAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        name = it["name"]?.toString() ?: ""
                    )
                }
            } else {
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error getting user: ${e.message}", e)
            null
        }
    }
    
    /**
     * Check if email already exists in Firebase Realtime Database user collection
     * @param email The email address to check
     * @return true if email exists, false otherwise
     */
    suspend fun checkEmailExists(email: String): Boolean {
        return try {
            android.util.Log.d("FirebaseDatabaseHelper", "Checking if email exists: $email")
            val usersRef = database.getReference("user")
            val snapshot = usersRef.get().await()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    val userData = child.value as? Map<*, *>
                    val userEmail = userData?.get("email")?.toString() ?: ""
                    if (userEmail.equals(email, ignoreCase = true)) {
                        android.util.Log.d("FirebaseDatabaseHelper", "✅ Email found in database: $email")
                        return true
                    }
                }
            }
            android.util.Log.d("FirebaseDatabaseHelper", "Email not found in database: $email")
            false
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error checking email existence: ${e.message}", e)
            // On error, return false to allow submission (fail open)
            false
        }
    }
    
    /**
     * Check if full name already exists in Firebase Realtime Database user collection
     * @param fullName The full name to check
     * @return true if name exists, false otherwise
     */
    suspend fun checkNameExists(fullName: String): Boolean {
        return try {
            android.util.Log.d("FirebaseDatabaseHelper", "Checking if name exists: $fullName")
            val usersRef = database.getReference("user")
            val snapshot = usersRef.get().await()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    val userData = child.value as? Map<*, *>
                    // Check both 'name' field and combination of first_name + last_name
                    val userName = userData?.get("name")?.toString() ?: ""
                    val firstName = userData?.get("first_name")?.toString() ?: ""
                    val lastName = userData?.get("last_name")?.toString() ?: ""
                    val combinedName = "$firstName $lastName".trim()
                    
                    if (userName.equals(fullName, ignoreCase = true) || 
                        combinedName.equals(fullName, ignoreCase = true)) {
                        android.util.Log.d("FirebaseDatabaseHelper", "✅ Name found in database: $fullName")
                        return true
                    }
                }
            }
            android.util.Log.d("FirebaseDatabaseHelper", "Name not found in database: $fullName")
            false
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error checking name existence: ${e.message}", e)
            // On error, return false to allow submission (fail open)
            false
        }
    }
    
    /**
     * Check if phone number already exists in Firebase Realtime Database user collection
     * @param phone The phone number to check
     * @return true if phone exists, false otherwise
     */
    suspend fun checkPhoneExists(phone: String): Boolean {
        return try {
            android.util.Log.d("FirebaseDatabaseHelper", "Checking if phone exists: $phone")
            val usersRef = database.getReference("user")
            val snapshot = usersRef.get().await()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    val userData = child.value as? Map<*, *>
                    val userPhone = userData?.get("phone")?.toString() ?: ""
                    // Normalize phone numbers (remove spaces, dashes, etc.) for comparison
                    val normalizedUserPhone = userPhone.replace(Regex("[\\s\\-\\(\\)]"), "")
                    val normalizedInputPhone = phone.replace(Regex("[\\s\\-\\(\\)]"), "")
                    
                    if (normalizedUserPhone.equals(normalizedInputPhone, ignoreCase = true)) {
                        android.util.Log.d("FirebaseDatabaseHelper", "✅ Phone found in database: $phone")
                        return true
                    }
                }
            }
            android.util.Log.d("FirebaseDatabaseHelper", "Phone not found in database: $phone")
            false
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error checking phone existence: ${e.message}", e)
            // On error, return false to allow submission (fail open)
            false
        }
    }
    
    // Menu Items
    suspend fun getMenuItems(): List<MenuItem> {
        return try {
            val menuRef = database.getReference("menu_item")
            val snapshot = menuRef.get().await()
            
            val menuItems = mutableListOf<MenuItem>()
            
            if (snapshot.exists()) {
                val childCount = snapshot.childrenCount
                android.util.Log.d("FirebaseDatabaseHelper", "Firebase snapshot has $childCount children")
                
                var parsedCount = 0
                var errorCount = 0
                
                for (child in snapshot.children) {
                    try {
                        val data = child.value as? Map<*, *>
                        data?.let {
                            // Handle both 'image' and 'imageUrl' fields
                            val imageUrl = it["imageUrl"]?.toString() 
                                ?: it["image"]?.toString() 
                                ?: ""
                            
                            val menuItem = MenuItem(
                                id = child.key ?: "",
                                name = it["name"]?.toString() ?: "",
                                description = it["description"]?.toString() ?: "",
                                price = (it["price"] as? Number)?.toDouble() ?: 0.0,
                                category = it["category"]?.toString() ?: "",
                                imageUrl = imageUrl,
                                isAvailable = (it["isAvailable"] as? Boolean) ?: (it["status"]?.toString()?.lowercase() == "available"),
                                preparationTime = (it["preparationTime"] as? Number)?.toInt() 
                                    ?: (it["prep_time"] as? Number)?.toInt() 
                                    ?: 15,
                                rating = (it["rating"] as? Number)?.toDouble() ?: 0.0,
                                discount = (it["discount"] as? Number)?.toInt() ?: 0,
                                status = it["status"]?.toString() ?: "available"
                            )
                            menuItems.add(menuItem)
                            parsedCount++
                            // Log first 5 items and then every 10th item for debugging
                            if (parsedCount <= 5 || parsedCount % 10 == 0) {
                                android.util.Log.d("FirebaseDatabaseHelper", "Parsed menu item ${parsedCount}: ${menuItem.name} (id: ${menuItem.id}, category: ${menuItem.category})")
                            }
                        } ?: run {
                            android.util.Log.w("FirebaseDatabaseHelper", "Menu item data is null for key: ${child.key}")
                            errorCount++
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseDatabaseHelper", "Error parsing menu item ${child.key}: ${e.message}", e)
                        errorCount++
                    }
                }
                
                android.util.Log.d("FirebaseDatabaseHelper", "Summary: $childCount children in snapshot, $parsedCount successfully parsed, $errorCount errors")
            } else {
                android.util.Log.w("FirebaseDatabaseHelper", "Firebase snapshot does not exist for menu_item")
            }
            
            android.util.Log.d("FirebaseDatabaseHelper", "Loaded ${menuItems.size} menu items from Firebase")
            menuItems
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading menu items: ${e.message}", e)
            emptyList()
        }
    }
    
    // Promos
    suspend fun getPromos(): List<Promo> {
        return try {
            android.util.Log.d("FirebaseDatabaseHelper", "getPromos() called")

            // Verify database is available
            try {
                val testRef = database.getReference(".info/connected")
                android.util.Log.d("FirebaseDatabaseHelper", "Database reference test successful")
            } catch (e: Exception) {
                android.util.Log.e("FirebaseDatabaseHelper", "Database not available: ${e.message}", e)
                throw e
            }

            val promoRef = database.getReference("promo")
            android.util.Log.d("FirebaseDatabaseHelper", "Fetching promos from Firebase: /promo")

            val snapshot = promoRef.get().await()
            android.util.Log.d("FirebaseDatabaseHelper", "Snapshot received: exists=${snapshot.exists()}, hasChildren=${snapshot.hasChildren()}")

            if (snapshot == null || !snapshot.exists()) {
                android.util.Log.w("FirebaseDatabaseHelper", "No promos found in Firebase - snapshot is null or doesn't exist")
                return emptyList()
            }

            if (!snapshot.hasChildren()) {
                android.util.Log.w("FirebaseDatabaseHelper", "No promos found in Firebase - snapshot has no children")
                return emptyList()
            }

            val promos = mutableListOf<Promo>()

            android.util.Log.d("FirebaseDatabaseHelper", "Found ${snapshot.childrenCount} promo entries in Firebase")

            for (child in snapshot.children) {
                try {
                    android.util.Log.d("FirebaseDatabaseHelper", "Processing promo child: ${child.key}")
                    val promoData = child.value as? Map<*, *>
                    if (promoData != null) {
                        android.util.Log.d("FirebaseDatabaseHelper", "Promo data keys: ${promoData.keys}")

                        // Use child key as ID if id field is missing
                        val promoId = (promoData["id"] as? Number)?.toInt()
                            ?: child.key?.toIntOrNull()
                            ?: 0

                        val promo = Promo(
                            id = promoId,
                            name = promoData["name"]?.toString() ?: "",
                            description = promoData["description"]?.toString() ?: "",
                            promo_type = promoData["promo_type"]?.toString() ?: "",
                            discount_value = (promoData["discount_value"] as? Number)?.toDouble() ?: 0.0,
                            min_purchase = (promoData["min_purchase"] as? Number)?.toDouble() ?: 0.0,
                            start_date = promoData["start_date"]?.toString() ?: "",
                            end_date = promoData["end_date"]?.toString() ?: "",
                            status = promoData["status"]?.toString() ?: "active",
                            applicable_items = (promoData["applicable_items"] as? List<*>)?.map { it.toString() } ?: emptyList(),
                            last_synced = promoData["last_synced"]?.toString() ?: ""
                        )

                        android.util.Log.d("FirebaseDatabaseHelper", "Parsed promo: name=${promo.name}, status=${promo.status}, start_date=${promo.start_date}, end_date=${promo.end_date}")

                        // Check if promo is active
                        val isActive = promo.isActive()
                        android.util.Log.d("FirebaseDatabaseHelper", "Promo '${promo.name}' isActive() = $isActive")

                        // For debugging: Show all promos with status="active" regardless of date check
                        // Remove this later if you want strict date checking
                        val shouldShow = isActive || (promo.status == "active" && promo.name.isNotEmpty())

                        if (shouldShow) {
                            promos.add(promo)
                            android.util.Log.d("FirebaseDatabaseHelper", "Added promo to list: ${promo.name} (isActive=$isActive, status=${promo.status})")
                        } else {
                            android.util.Log.w("FirebaseDatabaseHelper", "Skipped promo '${promo.name}': status=${promo.status}, isActive=$isActive")
                        }
                    } else {
                        android.util.Log.w("FirebaseDatabaseHelper", "Promo data is null for child: ${child.key}")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("FirebaseDatabaseHelper", "Error parsing promo ${child.key}: ${e.message}", e)
                    e.printStackTrace()
                }
            }

            android.util.Log.d("FirebaseDatabaseHelper", "Successfully loaded ${promos.size} active promos from Firebase")
            promos
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading promos: ${e.message}", e)
            e.printStackTrace()
            emptyList()
        }
    }
    
    // Menu Categories
    suspend fun getMenuCategories(): List<MenuCategory> {
        return try {
            val categoryRef = database.getReference("menu_category")
            val snapshot = categoryRef.get().await()
            
            val categories = mutableListOf<MenuCategory>()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    try {
                        val data = child.value as? Map<*, *>
                        data?.let {
                            val category = MenuCategory(
                                id = (it["id"] as? Number)?.toInt() ?: child.key?.toIntOrNull() ?: 0,
                                name = it["name"]?.toString() ?: "",
                                description = it["description"]?.toString() ?: "",
                                icon = it["icon"]?.toString() ?: "",
                                color = it["color"]?.toString() ?: "",
                                createdAt = (it["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                                updatedAt = (it["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                            )
                            categories.add(category)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseDatabaseHelper", "Error parsing category ${child.key}: ${e.message}", e)
                    }
                }
            }
            
            categories
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading categories: ${e.message}", e)
            emptyList()
        }
    }
    
    // Feedback
    suspend fun getFeedbackForMenuItem(menuItemId: String): List<Feedback> {
        return try {
            val feedbackRef = database.getReference("feedback")
            val snapshot = feedbackRef.get().await()
            
            val feedbackList = mutableListOf<Feedback>()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    try {
                        val data = child.value as? Map<*, *>
                        data?.let {
                            val feedbackMenuItemId = it["menuItemId"]?.toString() ?: ""
                            // Filter by menuItemId
                            if (feedbackMenuItemId == menuItemId) {
                                val feedback = Feedback(
                                    id = child.key ?: "",
                                    menuItemId = feedbackMenuItemId,
                                    menuItemName = it["menuItemName"]?.toString() ?: "",
                                    userId = it["userId"]?.toString() ?: "",
                                    userName = it["userName"]?.toString() ?: "",
                                    userEmail = it["userEmail"]?.toString() ?: "",
                                    rating = (it["rating"] as? Number)?.toDouble() ?: 0.0,
                                    comment = it["comment"]?.toString() ?: "",
                                    createdAt = (it["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                                    updatedAt = (it["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                                )
                                feedbackList.add(feedback)
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseDatabaseHelper", "Error parsing feedback ${child.key}: ${e.message}", e)
                    }
                }
            }
            
            // Sort by creation date (newest first) and return
            return feedbackList.sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading feedback: ${e.message}", e)
            return emptyList()
        }
    }
    
    // Orders
    fun saveOrder(order: Order) {
        try {
            val orderData = hashMapOf<String, Any?>(
                "id" to order.id,
                "orderNumber" to order.id, // Add orderNumber field for Flask backend to find orders
                "order_number" to order.id, // Also add order_number for compatibility
                "customerId" to order.customerId,
                "customerName" to order.customerName,
                "items" to order.items.map { item ->
                    hashMapOf(
                        "menuItemId" to item.menuItemId,
                        "menuItemName" to item.menuItemName,
                        "quantity" to item.quantity,
                        "price" to item.price,
                        "specialInstructions" to item.specialInstructions
                    )
                },
                "totalAmount" to order.totalAmount,
                "status" to order.status.lowercase(), // Normalize status to lowercase for consistency
                "orderType" to order.orderType,
                "tableNumber" to order.tableNumber,
                "deliveryAddress" to order.deliveryAddress,
                "riderId" to order.riderId,
                "riderName" to order.riderName,
                "deliveryPhotoUrl" to order.deliveryPhotoUrl,
                "notes" to order.notes,
                "createdAt" to order.createdAt,
                "updatedAt" to order.updatedAt
            )
            
            // Save to main order path (for admin/system use)
            val orderRef = database.getReference("order").child(order.id)
            orderRef.setValue(orderData)
                .addOnSuccessListener {
                    android.util.Log.d("FirebaseDatabaseHelper", "✅ Order saved to Firebase /order path: ${order.id}")
                    android.util.Log.d("FirebaseDatabaseHelper", "   Customer ID: ${order.customerId}")
                    android.util.Log.d("FirebaseDatabaseHelper", "   Status: ${order.status}")
                    android.util.Log.d("FirebaseDatabaseHelper", "   Total Amount: ${order.totalAmount}")
                    // The real-time listener will automatically pick up this new order
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("FirebaseDatabaseHelper", "❌ Failed to save order to Firebase: ${e.message}", e)
                }
            
            // Note: Removed user_order path - orders are now stored only in /order path
            // Orders can be filtered by customerId field in the order data
            // Real-time listener in OrdersActivity listens to /order path and filters by customerId
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error saving order: ${e.message}", e)
        }
    }
    
    suspend fun getOrdersByStatus(status: String): List<Order> {
        return try {
            val ordersRef = database.getReference("order")
            val snapshot = ordersRef.get().await()
            
            val orders = mutableListOf<Order>()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    try {
                        val data = child.value as? Map<*, *>
                        data?.let {
                            val orderStatus = it["status"]?.toString() ?: ""
                            if (orderStatus.lowercase() == status.lowercase()) {
                                val order = parseOrderFromData(child.key ?: "", data)
                                orders.add(order)
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseDatabaseHelper", "Error parsing order ${child.key}: ${e.message}", e)
                    }
                }
            }
            
            orders
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading orders by status: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun getOrdersByCustomer(customerId: String): List<Order> {
        return try {
            val orders = mutableListOf<Order>()
            
            // First, try to load from user_order path (faster, per-user)
            try {
                val userOrderRef = database.getReference("user_order").child(customerId)
                val userOrderSnapshot = userOrderRef.get().await()
                
                if (userOrderSnapshot.exists()) {
                    for (child in userOrderSnapshot.children) {
                        try {
                            val data = child.value as? Map<*, *>
                            data?.let {
                                val order = parseOrderFromData(child.key ?: "", data)
                                orders.add(order)
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("FirebaseDatabaseHelper", "Error parsing order from user_order: ${e.message}", e)
                        }
                    }
                    android.util.Log.d("FirebaseDatabaseHelper", "Loaded ${orders.size} orders from user_order path for customer: $customerId")
                    return orders
                }
            } catch (e: Exception) {
                android.util.Log.w("FirebaseDatabaseHelper", "Error loading from user_order path, falling back to main order path: ${e.message}", e)
            }
            
            // Fallback: Load from main order path and filter by customerId
            val ordersRef = database.getReference("order")
            val snapshot = ordersRef.get().await()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    try {
                        val data = child.value as? Map<*, *>
                        data?.let {
                            val orderCustomerId = it["customerId"]?.toString() ?: ""
                            if (orderCustomerId == customerId) {
                                val order = parseOrderFromData(child.key ?: "", data)
                                orders.add(order)
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseDatabaseHelper", "Error parsing order ${child.key}: ${e.message}", e)
                    }
                }
            }
            
            android.util.Log.d("FirebaseDatabaseHelper", "Loaded ${orders.size} orders from main order path for customer: $customerId")
            orders
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading orders by customer: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun getOrdersByRider(riderId: String): List<Order> {
        return try {
            val ordersRef = database.getReference("order")
            val snapshot = ordersRef.get().await()
            
            val orders = mutableListOf<Order>()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    try {
                        val data = child.value as? Map<*, *>
                        data?.let {
                            val orderRiderId = it["riderId"]?.toString() ?: ""
                            if (orderRiderId == riderId) {
                                val order = parseOrderFromData(child.key ?: "", data)
                                orders.add(order)
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseDatabaseHelper", "Error parsing order ${child.key}: ${e.message}", e)
                    }
                }
            }
            
            orders
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading orders by rider: ${e.message}", e)
            emptyList()
        }
    }
    
    fun updateOrderStatus(orderId: String, status: String) {
        try {
            val updatedAt = System.currentTimeMillis()
            val normalizedStatus = status.lowercase() // Normalize status to lowercase
            
            // Update in main order path
            val orderRef = database.getReference("order").child(orderId)
            orderRef.child("status").setValue(normalizedStatus)
            orderRef.child("updatedAt").setValue(updatedAt)
            
            // Note: Removed user_order path update - status is updated only in /order path
            // Real-time listener will automatically detect this change
            
            android.util.Log.d("FirebaseDatabaseHelper", "✅ Order status updated in Firebase: $orderId -> $normalizedStatus")
            android.util.Log.d("FirebaseDatabaseHelper", "   Real-time listener should detect this change automatically")
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error updating order status: ${e.message}", e)
        }
    }
    
    fun assignRiderToOrder(orderId: String, riderId: String, riderName: String) {
        try {
            val updatedAt = System.currentTimeMillis()
            val updates = hashMapOf<String, Any>(
                "riderId" to riderId,
                "riderName" to riderName,
                "status" to "out_for_delivery",
                "updatedAt" to updatedAt
            )
            
            // Update in main order path
            val orderRef = database.getReference("order").child(orderId)
            orderRef.updateChildren(updates)
            
            // Note: Removed user_order path update - rider assignment is updated only in /order path
            
            android.util.Log.d("FirebaseDatabaseHelper", "Rider assigned to order: $orderId")
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error assigning rider: ${e.message}", e)
        }
    }
    
    // Delivery Addresses
    suspend fun saveDeliveryAddresses(uid: String, addresses: List<com.example.hiddencapp.data.managers.DataManager.DeliveryAddress>) {
        try {
            val addressesRef = database.getReference("user_delivery_addresses").child(uid)
            val addressesMap = addresses.associate { address ->
                address.id to hashMapOf(
                    "id" to address.id,
                    "label" to address.label,
                    "municipality" to address.municipality,
                    "barangay" to address.barangay,
                    "specificAddress" to address.specificAddress,
                    "isDefault" to address.isDefault
                )
            }
            addressesRef.setValue(addressesMap).await()
            android.util.Log.d("FirebaseDatabaseHelper", "Delivery addresses saved for user: $uid (${addresses.size} addresses)")
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error saving delivery addresses: ${e.message}", e)
            throw e
        }
    }
    
    suspend fun getDeliveryAddresses(uid: String): List<com.example.hiddencapp.data.managers.DataManager.DeliveryAddress> {
        return try {
            val addressesRef = database.getReference("user_delivery_addresses").child(uid)
            val snapshot = addressesRef.get().await()
            
            val addresses = mutableListOf<com.example.hiddencapp.data.managers.DataManager.DeliveryAddress>()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    try {
                        val data = child.value as? Map<*, *>
                        data?.let {
                            val address = com.example.hiddencapp.data.managers.DataManager.DeliveryAddress(
                                id = it["id"]?.toString() ?: child.key ?: "",
                                label = it["label"]?.toString() ?: "",
                                municipality = it["municipality"]?.toString() ?: "",
                                barangay = it["barangay"]?.toString() ?: "",
                                specificAddress = it["specificAddress"]?.toString() ?: "",
                                isDefault = (it["isDefault"] as? Boolean) ?: false
                            )
                            addresses.add(address)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseDatabaseHelper", "Error parsing delivery address ${child.key}: ${e.message}", e)
                    }
                }
            }
            
            android.util.Log.d("FirebaseDatabaseHelper", "Loaded ${addresses.size} delivery addresses for user: $uid")
            addresses
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading delivery addresses: ${e.message}", e)
            emptyList()
        }
    }
    
    fun markAsDelivered(orderId: String, photoUrl: String) {
        try {
            val updatedAt = System.currentTimeMillis()
            val updates = hashMapOf<String, Any>(
                "status" to "delivered",
                "deliveryPhotoUrl" to photoUrl,
                "updatedAt" to updatedAt
            )
            
            // Update in main order path
            val orderRef = database.getReference("order").child(orderId)
            orderRef.updateChildren(updates)
            
            // Note: Removed user_order path update - delivery status is updated only in /order path
            
            android.util.Log.d("FirebaseDatabaseHelper", "Order marked as delivered: $orderId")
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error marking as delivered: ${e.message}", e)
        }
    }
    
    /**
     * Listen to all orders (admin/system use)
     */
    fun listenToOrders(callback: (List<Order>) -> Unit): ValueEventListener {
        val ordersRef = database.getReference("order")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val orders = mutableListOf<Order>()
                
                if (snapshot.exists()) {
                    for (child in snapshot.children) {
                        try {
                            val data = child.value as? Map<*, *>
                            data?.let {
                                val order = parseOrderFromData(child.key ?: "", data)
                                orders.add(order)
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("FirebaseDatabaseHelper", "Error parsing order in listener: ${e.message}", e)
                        }
                    }
                }
                
                callback(orders)
            }
            
            override fun onCancelled(error: DatabaseError) {
                android.util.Log.e("FirebaseDatabaseHelper", "Error in order listener: ${error.message}", error.toException())
            }
        }
        ordersRef.addValueEventListener(listener)
        return listener
    }
    
    /**
     * Listen to user-specific orders in real-time
     * This will automatically update when order status changes in Firebase
     * Now listens to /order path and filters by customerId (removed user_order path)
     * @param customerId Firebase UID of the customer
     * @param callback Function to call when orders change - receives Firebase Order models
     * @return ValueEventListener that can be removed when done
     */
    fun listenToUserOrders(customerId: String, callback: (List<Order>) -> Unit): ValueEventListener {
        android.util.Log.d("FirebaseDatabaseHelper", "Setting up real-time listener for user orders: $customerId")
        
        // Listen to /order path and filter by customerId (removed user_order path)
        val ordersRef = database.getReference("order")
        
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                android.util.Log.d("FirebaseDatabaseHelper", "📡📡📡 REAL-TIME UPDATE DETECTED!")
                android.util.Log.d("FirebaseDatabaseHelper", "   Filtering by customerId: $customerId")
                android.util.Log.d("FirebaseDatabaseHelper", "   Snapshot exists: ${snapshot.exists()}, children count: ${snapshot.childrenCount}")
                android.util.Log.d("FirebaseDatabaseHelper", "   Timestamp: ${System.currentTimeMillis()}")
                val orders = mutableListOf<Order>()
                
                if (snapshot.exists()) {
                    var totalOrders = 0
                    var userOrdersCount = 0
                    
                    for (child in snapshot.children) {
                        totalOrders++
                        try {
                            val data = child.value as? Map<*, *>
                            data?.let {
                                // Filter orders by customerId
                                val orderCustomerId = it["customerId"]?.toString() ?: ""
                                
                                // Enhanced logging for debugging (first 5 orders or matching orders)
                                if (totalOrders <= 5 || orderCustomerId == customerId) {
                                    android.util.Log.d("FirebaseDatabaseHelper", "Order ${child.key}: customerId='$orderCustomerId' (looking for: '$customerId')")
                                }
                                
                                // Check if this order belongs to the customer
                                if (orderCustomerId == customerId) {
                                    val order = parseOrderFromData(child.key ?: "", data)
                                    orders.add(order)
                                    userOrdersCount++
                                    
                                    // Log order details for debugging
                                    val status = order.status
                                    val statusRaw = data["status"]?.toString() ?: "unknown"
                                    android.util.Log.d("FirebaseDatabaseHelper", "✅ Matched order ${order.id}")
                                    android.util.Log.d("FirebaseDatabaseHelper", "   Status: '$statusRaw' (normalized: '$status')")
                                    android.util.Log.d("FirebaseDatabaseHelper", "   Total: ${order.totalAmount}, Customer: $orderCustomerId")
                                    android.util.Log.d("FirebaseDatabaseHelper", "   Updated At: ${order.updatedAt}")
                                } else {
                                    // Log mismatches for debugging (only first 10 to avoid spam)
                                            if (totalOrders <= 10) {
                                        when {
                                            orderCustomerId.isNotEmpty() -> {
                                                android.util.Log.d("FirebaseDatabaseHelper", "   Skipped order ${child.key}: customerId mismatch ('$orderCustomerId' != '$customerId')")
                                            }
                                            else -> {
                                                android.util.Log.w("FirebaseDatabaseHelper", "   ⚠️ Order ${child.key} has no customerId field!")
                                            }
                                        }
                                    } else {
                                        // Skip logging for orders beyond the first 10
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("FirebaseDatabaseHelper", "Error parsing order in listener: ${e.message}", e)
                        }
                    }
                    
                    android.util.Log.d("FirebaseDatabaseHelper", "📊 Filtered ${userOrdersCount} user orders from ${totalOrders} total orders")
                } else {
                    android.util.Log.d("FirebaseDatabaseHelper", "⚠️ No orders found in /order path")
                }

                // Log all orders with their statuses
                android.util.Log.d("FirebaseDatabaseHelper", "✅ Real-time update: ${orders.size} orders loaded for user: $customerId")
                orders.forEach { order ->
                    android.util.Log.d("FirebaseDatabaseHelper", "   Order: ${order.id} = status '${order.status}'")
                }
                
                // Call callback with updated orders - this will trigger UI update
                callback(orders)
            }
            
            override fun onCancelled(error: DatabaseError) {
                android.util.Log.e("FirebaseDatabaseHelper", "❌ Error in user order listener: ${error.message}", error.toException())
                callback(emptyList())
            }
        }
        
        ordersRef.addValueEventListener(listener)
        android.util.Log.d("FirebaseDatabaseHelper", "✅ Real-time listener attached to: /order (filtering by customerId: $customerId)")
        
        return listener
    }
    
    /**
     * Remove a Firebase listener
     * @param listener The ValueEventListener to remove
     * @param path The database path where the listener was attached (use "order" for user orders listener)
     */
    fun removeListener(listener: ValueEventListener, path: String) {
        try {
            val ref = database.getReference(path)
            ref.removeEventListener(listener)
            android.util.Log.d("FirebaseDatabaseHelper", "Listener removed from path: $path")
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error removing listener: ${e.message}", e)
        }
    }
    
    private fun parseOrderFromData(orderId: String, data: Map<*, *>): Order {
        val items = (data["items"] as? List<*>)?.mapNotNull { itemData ->
            val itemMap = itemData as? Map<*, *>
            itemMap?.let {
                OrderItem(
                    menuItemId = it["menuItemId"]?.toString() ?: "",
                    menuItemName = it["menuItemName"]?.toString() ?: "",
                    quantity = (it["quantity"] as? Number)?.toInt() ?: 1,
                    price = (it["price"] as? Number)?.toDouble() ?: 0.0,
                    specialInstructions = it["specialInstructions"]?.toString() ?: ""
                )
            }
        } ?: emptyList()
        
        // Get status and normalize to lowercase (Firebase might have it as "Processing" or "processing")
        val statusRaw = data["status"]?.toString() ?: "pending"
        val status = statusRaw.lowercase() // Normalize to lowercase for consistency
        android.util.Log.d("FirebaseDatabaseHelper", "Parsing order $orderId: status from Firebase='$statusRaw' -> normalized='$status'")
        
        return Order(
            id = orderId,
            customerId = data["customerId"]?.toString() ?: "",
            customerName = data["customerName"]?.toString() ?: "",
            items = items,
            totalAmount = (data["totalAmount"] as? Number)?.toDouble() ?: 0.0,
            status = status, // Use normalized lowercase status
            orderType = data["orderType"]?.toString() ?: "dine_in",
            tableNumber = data["tableNumber"]?.toString() ?: "",
            deliveryAddress = data["deliveryAddress"]?.toString() ?: "",
            riderId = data["riderId"]?.toString() ?: "",
            riderName = data["riderName"]?.toString() ?: "",
            deliveryPhotoUrl = data["deliveryPhotoUrl"]?.toString() ?: "",
            notes = data["notes"]?.toString() ?: "",
            createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }
    
    /**
     * Get delivery fee settings from Firebase
     * Returns a Pair<defaultDeliveryFee, freeDeliveryThreshold>
     * If not found, returns default values (50.0, 200.0)
     * 
     * Checks multiple possible paths based on website admin panel structure:
     * - /delivery_area_settings (primary path from website)
     * - /system_settings/delivery/default_delivery_fee
     * - /settings/delivery/default_delivery_fee
     * - /delivery_settings/default_delivery_fee
     */
    suspend fun getDeliverySettings(): Pair<Double, Double> {
        return try {
            android.util.Log.d("FirebaseDatabaseHelper", "Fetching delivery settings from Firebase...")
            
            var defaultFee: Double? = null
            var freeDeliveryThreshold: Double? = null
            
            // Try different possible paths (based on website admin panel structure)
            // Primary path: delivery_area_settings (from website)
            val possiblePaths = listOf(
                "delivery_area_settings",  // Primary path from website
                "system_settings/delivery",
                "settings/delivery",
                "delivery_settings",
                "system_settings",
                "settings"
            )
            
            for (path in possiblePaths) {
                try {
                    val settingsRef = database.getReference(path)
                    val snapshot = settingsRef.get().await()
                    
                    if (snapshot.exists()) {
                        android.util.Log.d("FirebaseDatabaseHelper", "Checking path: $path")
                        android.util.Log.d("FirebaseDatabaseHelper", "Snapshot exists, keys: ${snapshot.children.map { it.key }}")
                        
                        // Log all values for debugging
                        snapshot.children.forEach { child ->
                            android.util.Log.d("FirebaseDatabaseHelper", "  Key: ${child.key}, Value: ${child.value}, Type: ${child.value?.javaClass?.simpleName}")
                        }
                        
                        // Try to get default delivery fee from various field names
                        // Primary field name from website: default_delivery_fee
                        val feeValue = snapshot.child("default_delivery_fee").value 
                            ?: snapshot.child("defaultDeliveryFee").value
                            ?: snapshot.child("delivery_fee").value
                            ?: snapshot.child("deliveryFee").value
                            ?: snapshot.child("default_fee").value
                            ?: snapshot.child("defaultFee").value
                        
                        android.util.Log.d("FirebaseDatabaseHelper", "Fee value found: $feeValue (type: ${feeValue?.javaClass?.simpleName})")
                        
                        // Try to get free delivery threshold
                        // Primary field name from website: free_shipping_threshold
                        val thresholdValue = snapshot.child("free_shipping_threshold").value
                            ?: snapshot.child("freeShippingThreshold").value
                            ?: snapshot.child("free_delivery_threshold").value
                            ?: snapshot.child("freeDeliveryThreshold").value
                            ?: snapshot.child("free_threshold").value
                            ?: snapshot.child("freeThreshold").value
                            ?: snapshot.child("min_order_for_free_delivery").value
                            ?: snapshot.child("minOrderForFreeDelivery").value
                        
                        android.util.Log.d("FirebaseDatabaseHelper", "Threshold value found: $thresholdValue (type: ${thresholdValue?.javaClass?.simpleName})")
                        
                        // Also check if there's a nested "delivery" node
                        val deliverySnapshot = snapshot.child("delivery")
                        if (deliverySnapshot.exists()) {
                            val nestedFeeValue = deliverySnapshot.child("default_delivery_fee").value
                                ?: deliverySnapshot.child("defaultDeliveryFee").value
                                ?: deliverySnapshot.child("delivery_fee").value
                                ?: deliverySnapshot.child("deliveryFee").value
                            
                            val nestedThresholdValue = deliverySnapshot.child("free_delivery_threshold").value
                                ?: deliverySnapshot.child("freeDeliveryThreshold").value
                            
                            if (nestedFeeValue != null && defaultFee == null) {
                                defaultFee = (nestedFeeValue as? Number)?.toDouble()
                                android.util.Log.d("FirebaseDatabaseHelper", "Found default fee in nested delivery node: $defaultFee")
                            }
                            if (nestedThresholdValue != null && freeDeliveryThreshold == null) {
                                freeDeliveryThreshold = (nestedThresholdValue as? Number)?.toDouble()
                                android.util.Log.d("FirebaseDatabaseHelper", "Found threshold in nested delivery node: $freeDeliveryThreshold")
                            }
                        }
                        
                        if (feeValue != null && defaultFee == null) {
                            defaultFee = (feeValue as? Number)?.toDouble()
                            android.util.Log.d("FirebaseDatabaseHelper", "Found default fee: $defaultFee")
                        }
                        if (thresholdValue != null && freeDeliveryThreshold == null) {
                            freeDeliveryThreshold = (thresholdValue as? Number)?.toDouble()
                            android.util.Log.d("FirebaseDatabaseHelper", "Found threshold: $freeDeliveryThreshold")
                        }
                        
                        if (defaultFee != null || freeDeliveryThreshold != null) {
                            android.util.Log.d("FirebaseDatabaseHelper", "Found delivery settings at path: $path")
                            break
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.d("FirebaseDatabaseHelper", "Path $path not found or error: ${e.message}")
                }
            }
            
            val finalFee = defaultFee ?: 50.0
            val finalThreshold = freeDeliveryThreshold ?: 200.0
            
            android.util.Log.d("FirebaseDatabaseHelper", "Final delivery settings: defaultFee=$finalFee, threshold=$finalThreshold")
            Pair(finalFee, finalThreshold)
            
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading delivery settings: ${e.message}", e)
            e.printStackTrace()
            Pair(50.0, 200.0) // Default values on error
        }
    }
    
    // Cart operations - per user
    fun saveCart(uid: String, cartItems: List<com.example.hiddencapp.ui.models.CartItem>) {
        try {
            android.util.Log.d("FirebaseDatabaseHelper", "Saving cart for user: $uid, items: ${cartItems.size}")
            
            // Check if user is authenticated
            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
            val currentUser = auth.currentUser
            if (currentUser == null) {
                android.util.Log.w("FirebaseDatabaseHelper", "User not authenticated, cannot save cart to Firebase")
                return
            }
            
            if (currentUser.uid != uid) {
                android.util.Log.w("FirebaseDatabaseHelper", "UID mismatch: current=${currentUser.uid}, requested=$uid")
                return
            }
            
            val cartRef = database.getReference("user_cart").child(uid)
            
            // Convert cart items to map - use item name as key for easier lookup
            val cartData = cartItems.associate { item ->
                item.name to hashMapOf(
                    "name" to item.name,
                    "description" to item.description,
                    "price" to item.price,
                    "imageUrl" to item.imageUrl,
                    "imageRes" to item.imageRes,
                    "category" to item.category,
                    "quantity" to item.quantity
                )
            }
            
            cartRef.setValue(cartData)
                .addOnSuccessListener {
                    android.util.Log.d("FirebaseDatabaseHelper", "Cart saved successfully for user: $uid with ${cartItems.size} items")
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("FirebaseDatabaseHelper", "Failed to save cart: ${e.message}", e)
                    android.util.Log.e("FirebaseDatabaseHelper", "Error details: ${e.stackTraceToString()}")
                }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error saving cart: ${e.message}", e)
            android.util.Log.e("FirebaseDatabaseHelper", "Exception details: ${e.stackTraceToString()}")
        }
    }
    
    suspend fun getCart(uid: String): List<com.example.hiddencapp.ui.models.CartItem> {
        return try {
            android.util.Log.d("FirebaseDatabaseHelper", "Loading cart for user: $uid")
            
            // Check if user is authenticated
            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
            val currentUser = auth.currentUser
            if (currentUser == null) {
                android.util.Log.w("FirebaseDatabaseHelper", "User not authenticated, cannot load cart from Firebase")
                return emptyList()
            }
            
            if (currentUser.uid != uid) {
                android.util.Log.w("FirebaseDatabaseHelper", "UID mismatch: current=${currentUser.uid}, requested=$uid")
                return emptyList()
            }
            
            val cartRef = database.getReference("user_cart").child(uid)
            val snapshot = cartRef.get().await()
            
            if (snapshot.exists()) {
                val cartItems = mutableListOf<com.example.hiddencapp.ui.models.CartItem>()
                snapshot.children.forEach { child ->
                    val data = child.value as? Map<*, *>
                    data?.let {
                        cartItems.add(
                            com.example.hiddencapp.ui.models.CartItem(
                                name = it["name"]?.toString() ?: "",
                                description = it["description"]?.toString() ?: "",
                                price = it["price"]?.toString() ?: "",
                                imageUrl = it["imageUrl"]?.toString() ?: "",
                                imageRes = (it["imageRes"] as? Number)?.toInt() ?: 0,
                                category = it["category"]?.toString() ?: "",
                                quantity = (it["quantity"] as? Number)?.toInt() ?: 1
                            )
                        )
                    }
                }
                android.util.Log.d("FirebaseDatabaseHelper", "Loaded ${cartItems.size} cart items for user: $uid")
                cartItems
            } else {
                android.util.Log.d("FirebaseDatabaseHelper", "No cart found for user: $uid")
                emptyList()
            }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error loading cart: ${e.message}", e)
            // Return empty list on error - local cart will be used
            emptyList()
        }
    }
    
    fun clearCart(uid: String) {
        try {
            android.util.Log.d("FirebaseDatabaseHelper", "Clearing cart for user: $uid")
            val cartRef = database.getReference("user_cart").child(uid)
            cartRef.removeValue()
                .addOnSuccessListener {
                    android.util.Log.d("FirebaseDatabaseHelper", "Cart cleared successfully for user: $uid")
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("FirebaseDatabaseHelper", "Failed to clear cart: ${e.message}", e)
                }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error clearing cart: ${e.message}", e)
        }
    }
    
    /**
     * Save GCash QR code information
     * @param qrCodeData The QR code data (can be URL, text, etc.)
     * @param qrCodeImageUrl Optional QR code image URL
     */
    suspend fun saveGCashQRCode(qrCodeData: String, qrCodeImageUrl: String? = null) {
        try {
            android.util.Log.d("FirebaseDatabaseHelper", "Saving GCash QR code")
            val qrRef = database.getReference("shop_gcash_qr_code")
            
            val qrData = hashMapOf<String, Any>(
                "qr_code_data" to qrCodeData,
                "updated_at" to System.currentTimeMillis()
            )
            
            if (qrCodeImageUrl != null) {
                qrData["qr_code_image_url"] = qrCodeImageUrl
            }
            
            qrRef.setValue(qrData).await()
            android.util.Log.d("FirebaseDatabaseHelper", "GCash QR code saved successfully")
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error saving GCash QR code: ${e.message}", e)
            throw e
        }
    }
    
    /**
     * Get GCash QR code information
     * @return Pair of (qrCodeData, qrCodeImageUrl) or null if not found
     */
    suspend fun getGCashQRCode(): Pair<String, String?>? {
        return try {
            android.util.Log.d("FirebaseDatabaseHelper", "Getting GCash QR code")
            val qrRef = database.getReference("shop_gcash_qr_code")
            val snapshot = qrRef.get().await()
            
            if (snapshot.exists()) {
                val qrCodeData = snapshot.child("qr_code_data").getValue(String::class.java) ?: ""
                val qrCodeImageUrl = snapshot.child("qr_code_image_url").getValue(String::class.java)
                android.util.Log.d("FirebaseDatabaseHelper", "GCash QR code retrieved successfully")
                Pair(qrCodeData, qrCodeImageUrl)
            } else {
                android.util.Log.w("FirebaseDatabaseHelper", "GCash QR code not found")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error getting GCash QR code: ${e.message}", e)
            null
        }
    }
    
    /**
     * Save payment receipt verification information
     * @param uid User ID
     * @param orderId Order ID
     * @param referenceNumber Payment reference number (optional)
     * @param receiptImageUrl Receipt image URL
     * @param qrCodeScanned QR code data if scanned (optional)
     */
    suspend fun savePaymentReceiptVerification(
        uid: String,
        orderId: String,
        referenceNumber: String? = null,
        receiptImageUrl: String? = null,
        qrCodeScanned: String? = null
    ) {
        try {
            android.util.Log.d("FirebaseDatabaseHelper", "Saving payment receipt verification for user: $uid, order: $orderId")
            val receiptRef = database.getReference("user_verification_payment_receipt")
                .child(uid)
                .child(orderId)
            
            val receiptData = hashMapOf<String, Any>(
                "order_id" to orderId,
                "created_at" to System.currentTimeMillis(),
                "status" to "pending" // pending, verified, rejected
            )
            
            // Add receipt image URL if provided
            if (receiptImageUrl != null && receiptImageUrl.isNotEmpty()) {
                receiptData["receipt_image_url"] = receiptImageUrl
            }
            
            // Add reference number if provided
            if (referenceNumber != null && referenceNumber.isNotEmpty()) {
                receiptData["reference_number"] = referenceNumber
            }
            
            // Add QR code scanned if provided
            if (qrCodeScanned != null && qrCodeScanned.isNotEmpty()) {
                receiptData["qr_code_scanned"] = qrCodeScanned
            }
            
            receiptRef.setValue(receiptData).await()
            android.util.Log.d("FirebaseDatabaseHelper", "Payment receipt verification saved successfully to Firebase")
            
            // ALSO UPDATE THE ORDER NODE WITH RECEIPT IMAGE URL AND REFERENCE NUMBER
            // This ensures the receipt info is visible directly in the order node
            updateOrderWithPaymentReceipt(uid, orderId, receiptImageUrl, referenceNumber)
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error saving payment receipt verification: ${e.message}", e)
            e.printStackTrace()
            throw e
        }
    }
    
    /**
     * Update order node with payment receipt information
     * Updates both user_order path and main order path
     */
    suspend fun updateOrderWithPaymentReceipt(
        uid: String,
        orderId: String,
        receiptImageUrl: String? = null,
        referenceNumber: String? = null
    ) {
        try {
            android.util.Log.d("FirebaseDatabaseHelper", "Updating order $orderId with payment receipt info (uid: $uid)")
            
            val updates = hashMapOf<String, Any>()
            
            // Add receipt image URL to order
            if (receiptImageUrl != null && receiptImageUrl.isNotEmpty()) {
                updates["receiptImageUrl"] = receiptImageUrl
                updates["paymentReceiptUrl"] = receiptImageUrl // Alternative field name for compatibility
                android.util.Log.d("FirebaseDatabaseHelper", "Adding receipt image URL to order: $receiptImageUrl")
            }
            
            // Add reference number to order
            if (referenceNumber != null && referenceNumber.isNotEmpty()) {
                updates["paymentReferenceNumber"] = referenceNumber
                updates["referenceNumber"] = referenceNumber // Alternative field name for compatibility
                android.util.Log.d("FirebaseDatabaseHelper", "Adding reference number to order: $referenceNumber")
            }
            
            if (updates.isNotEmpty()) {
                // Update in user_order path (primary location where orders are stored per user)
                try {
                    val userOrderRef = database.getReference("user_order").child(uid).child(orderId)
                    userOrderRef.updateChildren(updates).await()
                    android.util.Log.d("FirebaseDatabaseHelper", "Order updated in user_order/$uid/$orderId with receipt info")
                } catch (e: Exception) {
                    android.util.Log.w("FirebaseDatabaseHelper", "Failed to update user_order path: ${e.message}", e)
                }
                
                // Also update in main order path (root level - for admin/system access)
                try {
                    val mainOrderRef = database.getReference("order").child(orderId)
                    mainOrderRef.updateChildren(updates).await()
                    android.util.Log.d("FirebaseDatabaseHelper", "Order updated in order/$orderId with receipt info")
                } catch (e: Exception) {
                    android.util.Log.w("FirebaseDatabaseHelper", "Failed to update main order path: ${e.message}", e)
                }
                
                // ALSO try to update at root level (in case order is stored directly as orderId)
                // Some Firebase structures store orders directly at root level
                try {
                    val rootOrderRef = database.getReference(orderId)
                    rootOrderRef.updateChildren(updates).await()
                    android.util.Log.d("FirebaseDatabaseHelper", "Order updated at root level $orderId with receipt info")
                } catch (e: Exception) {
                    android.util.Log.w("FirebaseDatabaseHelper", "Failed to update root level order: ${e.message}", e)
                }
                
                android.util.Log.d("FirebaseDatabaseHelper", "Successfully updated order $orderId with payment receipt information")
            } else {
                android.util.Log.w("FirebaseDatabaseHelper", "No receipt information to update (both receiptImageUrl and referenceNumber are null/empty)")
            }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error updating order with payment receipt: ${e.message}", e)
            e.printStackTrace()
            // Don't throw - this is supplementary, verification node is primary
        }
    }
    
    /**
     * Get payment receipt verification for an order
     * @param uid User ID
     * @param orderId Order ID
     * @return Map containing verification data or null if not found
     */
    suspend fun getPaymentReceiptVerification(uid: String, orderId: String): Map<String, Any>? {
        return try {
            android.util.Log.d("FirebaseDatabaseHelper", "Getting payment receipt verification for user: $uid, order: $orderId")
            val receiptRef = database.getReference("user_verification_payment_receipt")
                .child(uid)
                .child(orderId)
            val snapshot = receiptRef.get().await()
            
            if (snapshot.exists()) {
                val data = snapshot.value as? Map<String, Any>
                android.util.Log.d("FirebaseDatabaseHelper", "Payment receipt verification retrieved successfully")
                data
            } else {
                android.util.Log.w("FirebaseDatabaseHelper", "Payment receipt verification not found")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error getting payment receipt verification: ${e.message}", e)
            null
        }
    }
    
    // Job Postings
    suspend fun getJobPostings(): List<JobPosting> {
        return try {
            val jobPostingsRef = database.getReference("job_posting")
            val snapshot = jobPostingsRef.get().await()
            
            val jobPostings = mutableListOf<JobPosting>()
            
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    try {
                        val data = child.value as? Map<*, *>
                        data?.let {
                            val jobPosting = JobPosting(
                                id = child.key ?: "",
                                title = it["title"]?.toString() ?: "",
                                description = it["description"]?.toString() ?: "",
                                requirements = it["requirements"]?.toString() ?: "",
                                location = it["location"]?.toString() ?: "",
                                jobType = it["jobType"]?.toString() ?: it["job_type"]?.toString() ?: "",
                                salary = it["salary"]?.toString() ?: "",
                                department = it["department"]?.toString() ?: "",
                                status = it["status"]?.toString() ?: "active",
                                createdAt = (it["createdAt"] as? Number)?.toLong() 
                                    ?: (it["created_at"] as? Number)?.toLong() 
                                    ?: System.currentTimeMillis(),
                                updatedAt = (it["updatedAt"] as? Number)?.toLong() 
                                    ?: (it["updated_at"] as? Number)?.toLong() 
                                    ?: System.currentTimeMillis(),
                                applicationDeadline = (it["applicationDeadline"] as? Number)?.toLong() 
                                    ?: (it["application_deadline"] as? Number)?.toLong() 
                                    ?: 0L,
                                postedBy = it["postedBy"]?.toString() ?: it["posted_by"]?.toString() ?: "",
                                contactEmail = it["contactEmail"]?.toString() ?: it["contact_email"]?.toString() ?: "",
                                contactPhone = it["contactPhone"]?.toString() ?: it["contact_phone"]?.toString() ?: ""
                            )
                            
                            // Only add active job postings
                            if (jobPosting.isActive()) {
                                jobPostings.add(jobPosting)
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("FirebaseDatabaseHelper", "Error parsing job posting: ${e.message}", e)
                    }
                }
            }
            
            android.util.Log.d("FirebaseDatabaseHelper", "Fetched ${jobPostings.size} active job postings from Firebase")
            jobPostings
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error getting job postings: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun hasActiveJobPostings(): Boolean {
        return try {
            val jobPostings = getJobPostings()
            jobPostings.isNotEmpty()
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "Error checking active job postings: ${e.message}", e)
            false
        }
    }
    
    // Job Applications
    fun saveJobApplication(application: JobApplication) {
        try {
            android.util.Log.d("FirebaseDatabaseHelper", "=== SAVING JOB APPLICATION TO FIREBASE ===")
            android.util.Log.d("FirebaseDatabaseHelper", "Application ID: ${application.id}")
            android.util.Log.d("FirebaseDatabaseHelper", "Job Title: ${application.jobTitle}")
            android.util.Log.d("FirebaseDatabaseHelper", "Department: ${application.department}")
            android.util.Log.d("FirebaseDatabaseHelper", "Full Name: ${application.fullName}")
            android.util.Log.d("FirebaseDatabaseHelper", "Email: ${application.email}")
            android.util.Log.d("FirebaseDatabaseHelper", "Status: ${application.status}")
            
            // Log document URLs
            android.util.Log.d("FirebaseDatabaseHelper", "Document base64 strings:")
            android.util.Log.d("FirebaseDatabaseHelper", "  Resume base64: ${if (application.resumeUrl.isNotEmpty()) "Present (${application.resumeUrl.length} chars)" else "EMPTY"}")
            if (application.diplomaUrl.isNotEmpty()) {
                android.util.Log.d("FirebaseDatabaseHelper", "  Diploma base64: Present (${application.diplomaUrl.length} chars)")
            }
            if (application.idUrl.isNotEmpty()) {
                android.util.Log.d("FirebaseDatabaseHelper", "  ID base64: Present (${application.idUrl.length} chars)")
            }
            if (application.tinUrl.isNotEmpty()) {
                android.util.Log.d("FirebaseDatabaseHelper", "  TIN base64: Present (${application.tinUrl.length} chars)")
            }
            if (application.driverLicenseUrl.isNotEmpty()) {
                android.util.Log.d("FirebaseDatabaseHelper", "  Driver License base64: Present (${application.driverLicenseUrl.length} chars)")
            }
            if (application.nbiClearanceUrl.isNotEmpty()) {
                android.util.Log.d("FirebaseDatabaseHelper", "  NBI Clearance base64: Present (${application.nbiClearanceUrl.length} chars)")
            }
            if (application.orcrUrl.isNotEmpty()) {
                android.util.Log.d("FirebaseDatabaseHelper", "  OR/CR base64: Present (${application.orcrUrl.length} chars)")
            }
            if (application.vaccinationProofUrl.isNotEmpty()) {
                android.util.Log.d("FirebaseDatabaseHelper", "  Vaccination Proof base64: Present (${application.vaccinationProofUrl.length} chars)")
            }
            if (application.drugTestClearanceUrl.isNotEmpty()) {
                android.util.Log.d("FirebaseDatabaseHelper", "  Drug Test Clearance base64: Present (${application.drugTestClearanceUrl.length} chars)")
            }
            
            val applicationRef = database.getReference("job_application").child(application.id)
            
            val applicationData: HashMap<String, Any?> = hashMapOf<String, Any?>(
                "id" to application.id,
                "jobPostingId" to application.jobPostingId,
                "jobTitle" to application.jobTitle,
                "department" to application.department,
                "fullName" to application.fullName,
                "email" to application.email,
                "phone" to application.phone,
                "experience" to application.experience,
                "education" to application.education,
                "coverLetter" to application.coverLetter,
                "resumeUrl" to application.resumeUrl,
                "diplomaUrl" to application.diplomaUrl,
                "idUrl" to application.idUrl,
                "tinUrl" to application.tinUrl,
                "driverLicenseUrl" to application.driverLicenseUrl,
                "nbiClearanceUrl" to application.nbiClearanceUrl,
                "orcrUrl" to application.orcrUrl,
                "vaccinationProofUrl" to application.vaccinationProofUrl,
                "drugTestClearanceUrl" to application.drugTestClearanceUrl,
                "status" to application.status,
                "appliedAt" to application.appliedAt,
                "reviewedAt" to application.reviewedAt,
                "reviewerName" to application.reviewerName,
                "notes" to application.notes
            )
            
            android.util.Log.d("FirebaseDatabaseHelper", "Saving to Firebase Realtime Database path: /job_application/${application.id}")
            applicationRef.setValue(applicationData)
                .addOnSuccessListener {
                    android.util.Log.d("FirebaseDatabaseHelper", "✅✅✅ Job application saved successfully to Firebase: /job_application/${application.id}")
                    android.util.Log.d("FirebaseDatabaseHelper", "   Resume base64 saved: ${if (application.resumeUrl.isNotEmpty()) "YES (${application.resumeUrl.length} chars)" else "NO (EMPTY)"}")
                    if (application.diplomaUrl.isNotEmpty()) {
                        android.util.Log.d("FirebaseDatabaseHelper", "   Diploma base64 saved: YES (${application.diplomaUrl.length} chars)")
                    }
                    if (application.idUrl.isNotEmpty()) {
                        android.util.Log.d("FirebaseDatabaseHelper", "   ID base64 saved: YES (${application.idUrl.length} chars)")
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("FirebaseDatabaseHelper", "❌❌❌ Failed to save job application to Firebase: ${e.message}", e)
                    e.printStackTrace()
                }
        } catch (e: Exception) {
            android.util.Log.e("FirebaseDatabaseHelper", "❌ Error saving job application: ${e.message}", e)
            e.printStackTrace()
        }
    }
}
