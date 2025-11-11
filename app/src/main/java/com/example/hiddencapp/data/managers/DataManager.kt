package com.example.hiddencapp.data.managers

import android.content.Context
import android.content.SharedPreferences
import com.example.hiddencapp.R
import com.example.hiddencapp.ui.models.*
import com.example.hiddencapp.utils.FirebaseDatabaseHelper
import com.example.hiddencapp.utils.MySQLSyncHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import java.text.SimpleDateFormat
import java.util.*

object DataManager {
    
    private val firebaseHelper: FirebaseDatabaseHelper by lazy { FirebaseDatabaseHelper() }
    private var auth: FirebaseAuth? = null
    private var context: Context? = null
    private val gson = Gson()
    
    // Lazy initialization of FirebaseAuth to prevent crashes
    private fun getAuth(): FirebaseAuth? {
        if (auth == null) {
            try {
                // Ensure Firebase is initialized
                if (context != null) {
                    com.example.hiddencapp.utils.FirebaseInitializer.initializeFirebase(context!!)
                    auth = FirebaseAuth.getInstance()
                } else {
                    android.util.Log.w("DataManager", "Context is null, cannot initialize Firebase Auth")
                    return null
                }
            } catch (e: Exception) {
                android.util.Log.w("DataManager", "Firebase Auth not available: ${e.message}")
                return null
            }
        }
        return auth
    }
    
    // SharedPreferences keys
    private const val PREFS_NAME = "HiddenCappPrefs"
    private const val KEY_CART_ITEMS = "cart_items" // For guest cart only
    private const val KEY_LAST_USER_UID = "last_user_uid" // Track last logged-in user
    
    // Track current user's UID for cart separation
    private var currentUserUid: String? = null
    
    // Initialize with context (should be called from Application class)
    fun initialize(context: Context) {
        try {
            this.context = context.applicationContext
            // Firebase should already be initialized by Application class, but ensure it
            try {
                com.example.hiddencapp.utils.FirebaseInitializer.initializeFirebase(context)
                // Now initialize auth (only if Firebase is initialized)
                auth = FirebaseAuth.getInstance()
            } catch (e: Exception) {
                android.util.Log.w("DataManager", "Firebase not available during initialization: ${e.message}")
                // Continue without Firebase - cart will be saved to SharedPreferences only
            }
            
            // Only load guest cart if no user is logged in
            // Use try-catch to handle case where Firebase is not available
            val uid = try {
                getCurrentUserId()
            } catch (e: Exception) {
                android.util.Log.w("DataManager", "Could not get current user ID: ${e.message}")
                null
            }
            
            if (uid == null) {
                loadGuestCartFromSharedPreferences()
            } else {
                // User is logged in - don't load guest cart, will load user cart on login
                currentUserUid = uid
                android.util.Log.d("DataManager", "User already logged in: $uid, skipping guest cart load")
            }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error initializing DataManager: ${e.message}", e)
            // Continue even if Firebase initialization fails
            this.context = context.applicationContext
            // Still load guest cart from SharedPreferences
            loadGuestCartFromSharedPreferences()
        }
    }
    
    // Local cart storage (synced with Firebase and SharedPreferences)
    private val cartItems = mutableListOf<CartItem>()
    
    // Temporary cart storage for "Buy Now" feature
    // This stores the original cart items before buy now, so they can be restored after checkout
    private var savedCartItemsForBuyNow: List<CartItem> = emptyList()
    
    // Local orders storage (synced with Firebase)
    private val orders = mutableListOf<Order>()
    
    // Get current user ID
    fun getCurrentUserId(): String? {
        return try {
            getAuth()?.currentUser?.uid
        } catch (e: Exception) {
            android.util.Log.w("DataManager", "Error getting current user ID: ${e.message}", e)
            null
        }
    }
    
    // Cart management
    fun getCartItems(): List<CartItem> = cartItems.toList()
    
    fun addToCart(menuItem: MenuItem, quantity: Int = 1) {
        val existingItem = cartItems.find { it.name == menuItem.name }
        if (existingItem != null) {
            val index = cartItems.indexOf(existingItem)
            val newQuantity = existingItem.quantity + quantity
            cartItems[index] = existingItem.copy(quantity = newQuantity)
        } else {
            cartItems.add(
                CartItem(
                    name = menuItem.name,
                    description = menuItem.description,
                    price = menuItem.price,
                    imageUrl = menuItem.imageUrl,
                    imageRes = menuItem.imageRes,
                    category = menuItem.category,
                    quantity = quantity
                )
            )
        }
        // Sync to Firebase
        syncCartToFirebase()
    }
    
    fun updateCartItemQuantity(cartItem: CartItem, newQuantity: Int) {
        val index = cartItems.indexOfFirst { it.name == cartItem.name }
        if (index != -1) {
            if (newQuantity > 0) {
                cartItems[index] = cartItems[index].copy(quantity = newQuantity)
            } else if (newQuantity <= 0) {
                cartItems.removeAt(index)
            }
        }
        // Sync to Firebase
        syncCartToFirebase()
    }
    
    fun removeFromCart(cartItem: CartItem) {
        cartItems.removeAll { it.name == cartItem.name }
        // Sync to Firebase
        syncCartToFirebase()
    }
    
    fun clearCart() {
        // Clear cart from memory, SharedPreferences, and Firebase
        clearCartPersistent()
    }
    
    fun getCartItemCount(): Int = cartItems.sumOf { it.quantity }
    
    fun getCartTotal(): Double {
        return cartItems.sumOf {
            val price = it.price.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
            price * it.quantity
        }
    }
    
    // Sync cart to Firebase and SharedPreferences
    private fun syncCartToFirebase() {
        val uid = getCurrentUserId() ?: currentUserUid
        if (uid != null) {
            // User is logged in - save to Firebase (per-user cart)
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    firebaseHelper.saveCart(uid, cartItems.toList())
                    android.util.Log.d("DataManager", "Cart synced to Firebase for user: $uid (${cartItems.size} items)")
                } catch (e: Exception) {
                    android.util.Log.e("DataManager", "Error syncing cart to Firebase: ${e.message}", e)
                }
            }
            // Clear guest cart in SharedPreferences since user is logged in
            clearGuestCartFromSharedPreferences()
        } else {
            // No user logged in - save to SharedPreferences as guest cart
            saveGuestCartToSharedPreferences()
        }
    }
    
    // Force sync cart to Firebase before logout (synchronous, waits for completion)
    suspend fun syncCartBeforeLogout(uid: String) {
        if (cartItems.isNotEmpty()) {
            try {
                android.util.Log.d("DataManager", "Force syncing cart before logout: $uid (${cartItems.size} items)")
                saveCartToFirebaseSync(uid, cartItems.toList())
                android.util.Log.d("DataManager", "Cart force sync completed for user: $uid")
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error in force sync before logout: ${e.message}", e)
            }
        } else {
            android.util.Log.d("DataManager", "No cart items to sync before logout")
        }
    }
    
    // Save guest cart to SharedPreferences (for users not logged in)
    private fun saveGuestCartToSharedPreferences() {
        val ctx = context ?: return
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cartJson = gson.toJson(cartItems)
            prefs.edit().putString(KEY_CART_ITEMS, cartJson).apply()
            android.util.Log.d("DataManager", "Guest cart saved to SharedPreferences: ${cartItems.size} items")
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error saving guest cart to SharedPreferences: ${e.message}", e)
        }
    }
    
    // Load guest cart from SharedPreferences (for users not logged in)
    private fun loadGuestCartFromSharedPreferences() {
        val ctx = context ?: return
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cartJson = prefs.getString(KEY_CART_ITEMS, null)
            if (cartJson != null) {
                val type = object : TypeToken<List<CartItem>>() {}.type
                val loadedItems = gson.fromJson<List<CartItem>>(cartJson, type)
                cartItems.clear()
                cartItems.addAll(loadedItems)
                android.util.Log.d("DataManager", "Guest cart loaded from SharedPreferences: ${cartItems.size} items")
            } else {
                // No guest cart data - keep empty cart
                android.util.Log.d("DataManager", "No guest cart data in SharedPreferences")
            }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error loading guest cart from SharedPreferences: ${e.message}", e)
        }
    }
    
    // Clear guest cart from SharedPreferences
    private fun clearGuestCartFromSharedPreferences() {
        val ctx = context ?: return
        try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().remove(KEY_CART_ITEMS).apply()
            android.util.Log.d("DataManager", "Guest cart cleared from SharedPreferences")
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error clearing guest cart from SharedPreferences: ${e.message}", e)
        }
    }
    
    // Called when user logs in - load their cart from Firebase
    suspend fun onUserLogin(uid: String) {
        android.util.Log.d("DataManager", "User logged in: $uid, loading user cart from Firebase (currentUserUid=$currentUserUid)")
        
        // If same user is already logged in, don't clear cart - just refresh
        if (currentUserUid == uid) {
            android.util.Log.d("DataManager", "Same user already logged in, refreshing cart only")
            try {
                val firebaseCartItems = firebaseHelper.getCart(uid)
                if (firebaseCartItems.isNotEmpty()) {
                    // Use Firebase cart if it has items
                    cartItems.clear()
                    cartItems.addAll(firebaseCartItems)
                    android.util.Log.d("DataManager", "Refreshed cart from Firebase: ${cartItems.size} items")
                }
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error refreshing cart: ${e.message}", e)
            }
            return
        }
        
        // Different user or switching users - save current cart first
        if (currentUserUid != null && currentUserUid != uid && cartItems.isNotEmpty()) {
            android.util.Log.d("DataManager", "Switching users: saving cart for previous user: $currentUserUid")
            try {
                saveCartToFirebaseSync(currentUserUid!!, cartItems.toList())
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error saving previous user's cart: ${e.message}", e)
            }
        }
        
        // Save current cart as guest cart if switching from guest to logged in
        if (currentUserUid == null && cartItems.isNotEmpty()) {
            saveGuestCartToSharedPreferences()
            android.util.Log.d("DataManager", "Saved guest cart before login")
        }
        
        // Clear current cart and load user's cart from Firebase
        cartItems.clear()
        currentUserUid = uid
        
        // Load user's cart from Firebase
        try {
            val firebaseCartItems = firebaseHelper.getCart(uid)
            if (firebaseCartItems.isNotEmpty()) {
                cartItems.addAll(firebaseCartItems)
                android.util.Log.d("DataManager", "Loaded ${firebaseCartItems.size} items from Firebase for user: $uid")
            } else {
                // New user or empty cart - start with empty cart
                android.util.Log.d("DataManager", "Empty cart for user: $uid (new account or no items)")
                cartItems.clear()
            }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error loading cart from Firebase: ${e.message}", e)
            // Keep cart empty if loading fails
            cartItems.clear()
        }
        
        // Clear guest cart since user is now logged in
        clearGuestCartFromSharedPreferences()
        
        // Load delivery addresses from both Firebase and MySQL
        try {
            val user = currentUserData
            val mysqlId = user?.id ?: 0
            if (mysqlId > 0) {
                // Sync from both sources
                syncDeliveryAddressesFromBothSources(uid, mysqlId)
            } else {
                // Fallback to Firebase only
                loadDeliveryAddressesFromFirebase(uid)
            }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error loading delivery addresses: ${e.message}", e)
        }
    }
    
    // Called when user logs out - save their cart to Firebase and switch to guest cart
    suspend fun onUserLogout() {
        // Get UID from both currentUserUid and getCurrentUserId() to ensure we have the correct one
        val uid = currentUserUid ?: getCurrentUserId()
        if (uid != null && cartItems.isNotEmpty()) {
            android.util.Log.d("DataManager", "User logging out: $uid, saving cart to Firebase (${cartItems.size} items)")
            
            // Save current cart to Firebase before logout (wait for completion)
            try {
                // Use suspend function to ensure cart is saved before proceeding
                saveCartToFirebaseSync(uid, cartItems.toList())
                android.util.Log.d("DataManager", "Cart saved to Firebase for user: $uid before logout")
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error saving cart to Firebase before logout: ${e.message}", e)
                // Try to save one more time with regular saveCart
                try {
                    firebaseHelper.saveCart(uid, cartItems.toList())
                    android.util.Log.d("DataManager", "Cart saved using fallback method")
                } catch (e2: Exception) {
                    android.util.Log.e("DataManager", "Fallback cart save also failed: ${e2.message}", e2)
                }
            }
        } else {
            android.util.Log.d("DataManager", "No cart to save on logout (uid=$uid, items=${cartItems.size})")
        }
        
        // Clear current cart and switch to guest cart
        cartItems.clear()
        currentUserUid = null
        
        // Load guest cart from SharedPreferences
        loadGuestCartFromSharedPreferences()
        
        android.util.Log.d("DataManager", "User logged out, switched to guest cart: ${cartItems.size} items")
    }
    
    // Save cart to Firebase synchronously (waits for completion)
    private suspend fun saveCartToFirebaseSync(uid: String, items: List<CartItem>) {
        return withContext(Dispatchers.IO) {
            try {
                val database = com.example.hiddencapp.utils.FirebaseInitializer.getDatabase()
                val cartRef = database.getReference("user_cart").child(uid)
                
                // Convert cart items to map - use item name as key for easier lookup (same as FirebaseDatabaseHelper)
                val cartMap = items.associate { item ->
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
                
                // Save to Firebase and wait for completion using suspendCancellableCoroutine
                suspendCancellableCoroutine<Unit> { continuation ->
                    cartRef.setValue(cartMap)
                        .addOnSuccessListener {
                            android.util.Log.d("DataManager", "Cart saved to Firebase successfully for user: $uid (${items.size} items)")
                            continuation.resume(Unit)
                        }
                        .addOnFailureListener { e: Exception ->
                            android.util.Log.e("DataManager", "Error saving cart to Firebase: ${e.message}", e)
                            continuation.resumeWithException(e)
                        }
                }
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error in saveCartToFirebaseSync: ${e.message}", e)
                throw e
            }
        }
    }
    
    // Called when new account is created - ensure empty cart
    fun onNewAccountCreated(uid: String) {
        android.util.Log.d("DataManager", "New account created: $uid, clearing cart")
        cartItems.clear()
        currentUserUid = uid
        // Clear guest cart
        clearGuestCartFromSharedPreferences()
        // Ensure Firebase cart is empty for new user
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseHelper.clearCart(uid)
                android.util.Log.d("DataManager", "Cleared Firebase cart for new user: $uid")
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error clearing Firebase cart for new user: ${e.message}", e)
            }
        }
    }
    
    // Load cart from Firebase for current user (doesn't clear cart if same user)
    suspend fun loadCartFromFirebase(): Boolean {
        val uid = getCurrentUserId()
        if (uid != null) {
            // If same user, just refresh cart from Firebase without clearing
            if (currentUserUid == uid) {
                try {
                    android.util.Log.d("DataManager", "Refreshing cart for same user: $uid")
                val firebaseCartItems = firebaseHelper.getCart(uid)
                if (firebaseCartItems.isNotEmpty()) {
                    cartItems.clear()
                    cartItems.addAll(firebaseCartItems)
                        android.util.Log.d("DataManager", "Refreshed cart: ${cartItems.size} items")
                    } else {
                        android.util.Log.d("DataManager", "Firebase cart is empty for user: $uid")
                    }
                    return true
                } catch (e: Exception) {
                    android.util.Log.e("DataManager", "Error refreshing cart from Firebase: ${e.message}", e)
                    return false
                }
            } else {
                // Different user or no current user - use onUserLogin
                try {
                    onUserLogin(uid)
                    return true
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error loading cart from Firebase: ${e.message}", e)
                    return false
                }
            }
        } else {
            android.util.Log.w("DataManager", "No user logged in, using guest cart only")
            return false
        }
    }
    
    // Order management
    fun getOrders(): List<Order> = orders.toList()
    
    /**
     * Update orders list (used for real-time updates)
     */
    fun updateOrders(newOrders: List<Order>) {
        orders.clear()
        orders.addAll(newOrders)
        android.util.Log.d("DataManager", "Orders updated: ${orders.size} orders")
    }
    
    fun createOrderFromCart(
        deliveryAddress: String, 
        paymentMethod: String,
        municipality: String = "",
        barangay: String = "",
        specificAddress: String = "",
        customerName: String = "",
        customerPhone: String = "",
        customerEmail: String = "",
        deliveryFee: Double = 0.0
    ): Order {
        val orderNumber = "ORD-${String.format("%03d", orders.size + 1)}"
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val currentDate = Date()
        val currentTimeMillis = System.currentTimeMillis()
        
        // Save cart items before clearing
        val savedCartItems = cartItems.toList()
        
        // Get user info if not provided
        val finalCustomerName = customerName.ifEmpty { 
            currentUserData?.getFullName() ?: currentUserData?.username ?: "Customer"
        }
        val finalCustomerPhone = customerPhone.ifEmpty { 
            currentUserData?.phone ?: ""
        }
        val finalCustomerEmail = customerEmail.ifEmpty { 
            currentUserData?.email ?: getAuth()?.currentUser?.email ?: ""
        }
        
        // Calculate total amount including delivery fee
        val subtotal = getCartTotal()
        val finalTotal = subtotal + deliveryFee
        
        val order = Order(
            orderNumber = orderNumber,
            status = "Pending",
            totalAmount = "₱${String.format("%.2f", finalTotal)}",
            orderDate = dateFormat.format(currentDate),
            orderTime = timeFormat.format(currentDate),
            itemCount = getCartItemCount(),
            deliveryAddress = deliveryAddress,
            paymentMethod = paymentMethod,
            createdAt = currentTimeMillis,
            cartItems = savedCartItems, // Store cart items with images
            // Additional customer information
            municipality = municipality,
            barangay = barangay,
            specificAddress = specificAddress,
            customerName = finalCustomerName,
            customerPhone = finalCustomerPhone,
            customerEmail = finalCustomerEmail
        )
        
        orders.add(0, order) // Add to beginning of list
        
        // Save order to Firebase
        saveOrderToFirebase(order)
        
        // Clear cart after order is created
        clearCart()
        
        return order
    }
    
    // Save order to Firebase and MySQL
    private fun saveOrderToFirebase(order: Order) {
        val uid = getCurrentUserId()
        if (uid != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Convert UI Order to Firebase Order
                    val firebaseOrder = com.example.hiddencapp.models.Order(
                        id = order.orderNumber,
                        customerId = uid,
                        customerName = order.customerName.ifEmpty { 
                            getAuth()?.currentUser?.displayName ?: getAuth()?.currentUser?.email ?: "Unknown Customer"
                        },
                        items = order.cartItems.map { cartItem ->
                            com.example.hiddencapp.models.OrderItem(
                                menuItemId = cartItem.name,
                                menuItemName = cartItem.name,
                                quantity = cartItem.quantity,
                                price = cartItem.price.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0,
                                specialInstructions = ""
                            )
                        },
                        totalAmount = order.totalAmount.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0,
                        status = when (order.status) {
                            "Pending" -> "pending"
                            "Confirmed" -> "confirmed"
                            "Preparing" -> "preparing"
                            "Ready for Pickup" -> "ready"
                            "Out for Delivery" -> "out_for_delivery"
                            "Delivered" -> "delivered"
                            "Cancelled" -> "cancelled"
                            else -> "pending"
                        },
                        orderType = "delivery",
                        deliveryAddress = order.deliveryAddress,
                        notes = "Municipality: ${order.municipality}, Barangay: ${order.barangay}, Phone: ${order.customerPhone}, Email: ${order.customerEmail}",
                        createdAt = order.createdAt,
                        updatedAt = System.currentTimeMillis()
                    )
                    
                    // Save order to Firebase
                    firebaseHelper.saveOrder(firebaseOrder)
                    
                    // Note: Removed user_order path - orders are now stored only in /order path
                    // Orders can be filtered by customerId field in the order data
                    
                    android.util.Log.d("DataManager", "Order saved to Firebase: ${order.orderNumber}")
                    
                    // Also send order to MySQL via Flask API so it appears in web orders management
                    try {
                        val totalPrice = order.totalAmount.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
                        val customerName = order.customerName.ifEmpty { 
                            getAuth()?.currentUser?.displayName ?: getAuth()?.currentUser?.email ?: "Unknown Customer"
                        }
                        val customerEmail = order.customerEmail.ifEmpty {
                            getAuth()?.currentUser?.email ?: ""
                        }
                        val specialInstructions = "Municipality: ${order.municipality}, Barangay: ${order.barangay}, Phone: ${order.customerPhone}, Email: ${customerEmail}"
                        
                        android.util.Log.d("DataManager", "Attempting to send order to MySQL: ${order.orderNumber}")
                        android.util.Log.d("DataManager", "  Customer: $customerName ($customerEmail)")
                        android.util.Log.d("DataManager", "  Total Price: $totalPrice")
                        android.util.Log.d("DataManager", "  Items: ${order.cartItems.size}")
                        
                        val success = MySQLSyncHelper.sendOrderToMySQL(
                            orderNumber = order.orderNumber,
                            customerName = customerName,
                            customerPhone = order.customerPhone,
                            customerEmail = customerEmail,
                            customerId = uid,
                            deliveryAddress = order.deliveryAddress,
                            municipality = order.municipality,
                            barangay = order.barangay,
                            specificAddress = order.specificAddress,
                            totalPrice = totalPrice,
                            paymentMethod = order.paymentMethod,
                            items = order.cartItems,
                            specialInstructions = specialInstructions
                        )
                        
                        if (success) {
                            android.util.Log.d("DataManager", "✅ Order sent to MySQL successfully: ${order.orderNumber}")
                        } else {
                            android.util.Log.e("DataManager", "❌ Failed to send order to MySQL: ${order.orderNumber}")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("DataManager", "❌ Error sending order to MySQL: ${e.message}", e)
                        e.printStackTrace()
                        // Don't fail the order creation if MySQL sync fails - Firebase is primary
                    }
                } catch (e: Exception) {
                    android.util.Log.e("DataManager", "Error saving order to Firebase: ${e.message}", e)
                }
            }
        }
    }
    
    // Note: Removed saveUserOrderToFirebase function
    // Orders are now stored only in /order path in Firebase
    // Orders can be filtered by customerId field in the order data
    
    // Load orders from Firebase for current user
    suspend fun loadOrdersFromFirebase(): Boolean {
        val uid = getCurrentUserId()
        if (uid != null) {
            return try {
                val loadedOrders = mutableListOf<Order>()
                val database = com.example.hiddencapp.utils.FirebaseInitializer.getDatabase()
                
                // Load orders from /order path filtered by customerId (removed user_order path)
                try {
                    val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                    val firebaseOrders = firebaseHelper.getOrdersByCustomer(uid)
                    val ordersFromFirebase = firebaseOrders.map { firebaseOrder ->
                        convertFirebaseOrderToUIOrder(firebaseOrder)
                    }
                    android.util.Log.d("DataManager", "Loaded ${ordersFromFirebase.size} orders from /order path for user: $uid")
                    
                    // Merge with local orders (to include orders that were just created but not yet in Firebase)
                    // Use a map to avoid duplicates by orderNumber
                    val ordersMap = mutableMapOf<String, Order>()
                    
                    // First, add local orders (newly created orders that might not be in Firebase yet)
                    orders.forEach { order ->
                        ordersMap[order.orderNumber] = order
                    }
                    
                    // Then, add Firebase orders (will overwrite local orders with same orderNumber if they exist)
                    ordersFromFirebase.forEach { order ->
                        ordersMap[order.orderNumber] = order
                    }
                    
                    loadedOrders.addAll(ordersMap.values)
                    android.util.Log.d("DataManager", "Merged orders: ${orders.size} local + ${ordersFromFirebase.size} from Firebase = ${loadedOrders.size} total")
                } catch (e: Exception) {
                    android.util.Log.e("DataManager", "Error loading orders from /order path: ${e.message}", e)
                    // On error, use local orders only
                    loadedOrders.addAll(orders)
                    android.util.Log.d("DataManager", "Using local orders only due to error: ${orders.size} orders")
                }
                
                // Update local orders (merge, don't clear)
                // Keep local orders that are not yet in Firebase, update existing ones from Firebase
                val ordersMap = mutableMapOf<String, Order>()
                orders.forEach { order ->
                    ordersMap[order.orderNumber] = order
                }
                loadedOrders.forEach { order ->
                    ordersMap[order.orderNumber] = order
                }
                orders.clear()
                orders.addAll(ordersMap.values.sortedByDescending { it.createdAt })
                
                android.util.Log.d("DataManager", "Loaded ${orders.size} total orders from Firebase for user: $uid")
                true
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error loading orders from Firebase: ${e.message}", e)
                false
            }
        } else {
            android.util.Log.w("DataManager", "No user logged in, using local orders only")
            return false
        }
    }
    
    // Convert Firebase Order to UI Order
    /**
     * Convert Firebase Order to UI Order
     * This is used for real-time order updates
     */
    fun convertFirebaseOrderToUIOrder(firebaseOrder: com.example.hiddencapp.models.Order): Order {
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        
        // Parse notes to extract customer info if available
        val notes = firebaseOrder.notes
        var municipality = ""
        var barangay = ""
        var customerPhone = ""
        var customerEmail = ""
        
        if (notes.isNotEmpty()) {
            // Parse notes format: "Municipality: X, Barangay: Y, Phone: Z, Email: W"
            notes.split(",").forEach { part ->
                when {
                    part.contains("Municipality:") -> municipality = part.replace("Municipality:", "").trim()
                    part.contains("Barangay:") -> barangay = part.replace("Barangay:", "").trim()
                    part.contains("Phone:") -> customerPhone = part.replace("Phone:", "").trim()
                    part.contains("Email:") -> customerEmail = part.replace("Email:", "").trim()
                }
            }
        }
        
        return Order(
            orderNumber = firebaseOrder.id,
            status = when (firebaseOrder.status) {
                "pending" -> "Pending"
                "confirmed" -> "Confirmed"
                "preparing" -> "Preparing"
                "ready" -> "Ready for Pickup"
                "out_for_delivery" -> "Out for Delivery"
                "delivered" -> "Delivered"
                "cancelled" -> "Cancelled"
                else -> firebaseOrder.status
            },
            totalAmount = "₱${String.format("%.2f", firebaseOrder.totalAmount)}",
            orderDate = dateFormat.format(Date(firebaseOrder.createdAt)),
            orderTime = timeFormat.format(Date(firebaseOrder.createdAt)),
            itemCount = firebaseOrder.items.size,
            deliveryAddress = firebaseOrder.deliveryAddress,
            paymentMethod = "Cash on Delivery",
            createdAt = firebaseOrder.createdAt,
            cartItems = emptyList(), // Will be loaded from user_orders if available
            // Customer information from checkout (parsed from notes or empty)
            municipality = municipality,
            barangay = barangay,
            specificAddress = "", // Not stored in Firebase Order notes, will be empty
            customerName = firebaseOrder.customerName,
            customerPhone = customerPhone,
            customerEmail = customerEmail
        )
    }
    
    fun updateOrderStatus(orderNumber: String, newStatus: String) {
        val index = orders.indexOfFirst { it.orderNumber == orderNumber }
        if (index != -1) {
            orders[index] = orders[index].copy(status = newStatus)
        }
    }
    
    // Clear all data (for logout)
    // NOTE: Cart is NOT cleared on logout - it persists in SharedPreferences
    fun clearAllData() {
        // Don't clear cart - keep it persistent even after logout
        // cartItems.clear() // REMOVED - cart should persist
        
        // Clear orders (user-specific data)
        orders.clear()
        
        // Clear SharedPreferences cart only if explicitly requested
        // For now, we keep the cart even after logout
        
        android.util.Log.d("DataManager", "User data cleared (cart preserved): ${cartItems.size} items remain in cart")
    }
    
    // Clear cart from both memory and SharedPreferences (for explicit clear action)
    fun clearCartPersistent() {
        cartItems.clear()
        context?.let { ctx ->
            try {
                val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit().remove(KEY_CART_ITEMS).apply()
                android.util.Log.d("DataManager", "Cart cleared from SharedPreferences")
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error clearing cart from SharedPreferences: ${e.message}", e)
            }
        }
        
        // Also clear from Firebase if user is logged in
        val uid = getCurrentUserId()
        if (uid != null) {
            firebaseHelper.clearCart(uid)
        }
    }
    
    // Set cart items (for loading from Firebase)
    // This also saves to SharedPreferences for persistence
    fun setCartItems(items: List<CartItem>) {
        cartItems.clear()
        cartItems.addAll(items)
        // Sync to Firebase (if logged in) or SharedPreferences (if guest)
        syncCartToFirebase()
    }
    
    // Save current cart for "Buy Now" feature
    // This allows restoring the cart after buy now checkout
    fun saveCartForBuyNow() {
        savedCartItemsForBuyNow = cartItems.toList()
        android.util.Log.d("DataManager", "Saved ${savedCartItemsForBuyNow.size} cart items for buy now restoration")
    }
    
    // Restore cart after "Buy Now" checkout
    // This restores the original cart items that were saved before buy now
    fun restoreCartAfterBuyNow() {
        if (savedCartItemsForBuyNow.isNotEmpty()) {
            cartItems.clear()
            cartItems.addAll(savedCartItemsForBuyNow)
            savedCartItemsForBuyNow = emptyList()
            // Sync restored cart to Firebase/SharedPreferences
            syncCartToFirebase()
            android.util.Log.d("DataManager", "Restored ${cartItems.size} cart items after buy now")
        } else {
            android.util.Log.d("DataManager", "No saved cart items to restore after buy now")
        }
    }
    
    // Clear saved cart for buy now (if user cancels buy now flow)
    fun clearSavedCartForBuyNow() {
        savedCartItemsForBuyNow = emptyList()
        android.util.Log.d("DataManager", "Cleared saved cart for buy now")
    }
    
    // Check if there's a saved cart for buy now
    fun hasSavedCartForBuyNow(): Boolean {
        return savedCartItemsForBuyNow.isNotEmpty()
    }
    
    // Create order from a single menu item (for Buy Now feature)
    // This does NOT modify the cart - it creates order directly from menu item
    fun createOrderFromMenuItem(
        menuItem: MenuItem,
        quantity: Int = 1,
        deliveryAddress: String,
        paymentMethod: String,
        municipality: String = "",
        barangay: String = "",
        specificAddress: String = "",
        customerName: String = "",
        customerPhone: String = "",
        customerEmail: String = "",
        deliveryFee: Double = 0.0
    ): Order {
        // Generate unique order number - use timestamp to ensure uniqueness
        val timestamp = System.currentTimeMillis()
        val orderNumber = try {
            "ORD-${String.format("%03d", (orders.size + 1).coerceAtLeast(1))}-${timestamp.toString().takeLast(4)}"
        } catch (e: Exception) {
            "ORD-${timestamp}" // Fallback to timestamp if formatting fails
        }
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val currentDate = Date()
        val currentTimeMillis = timestamp
        
        // Create cart item from menu item (for order display)
        val orderCartItem = CartItem(
            name = menuItem.name,
            description = menuItem.description,
            price = menuItem.price,
            imageUrl = menuItem.imageUrl,
            imageRes = menuItem.imageRes,
            category = menuItem.category,
            quantity = quantity
        )
        
        // Get user info if not provided
        val finalCustomerName = customerName.ifEmpty { 
            currentUserData?.getFullName() ?: currentUserData?.username ?: "Customer"
        }
        val finalCustomerPhone = customerPhone.ifEmpty { 
            currentUserData?.phone ?: ""
        }
        val finalCustomerEmail = customerEmail.ifEmpty { 
            currentUserData?.email ?: getAuth()?.currentUser?.email ?: ""
        }
        
        // Calculate total amount including delivery fee
        val price = menuItem.price.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
        val subtotal = price * quantity
        val finalTotal = subtotal + deliveryFee
        
        val order = Order(
            orderNumber = orderNumber,
            status = "Pending",
            totalAmount = "₱${String.format("%.2f", finalTotal)}",
            orderDate = dateFormat.format(currentDate),
            orderTime = timeFormat.format(currentDate),
            itemCount = quantity,
            deliveryAddress = deliveryAddress,
            paymentMethod = paymentMethod,
            createdAt = currentTimeMillis,
            cartItems = listOf(orderCartItem), // Store single menu item as cart item for display
            // Additional customer information
            municipality = municipality,
            barangay = barangay,
            specificAddress = specificAddress,
            customerName = finalCustomerName,
            customerPhone = finalCustomerPhone,
            customerEmail = finalCustomerEmail
        )
        
        orders.add(0, order) // Add to beginning of list
        
        // Save order to Firebase
        saveOrderToFirebase(order)
        
        // NOTE: Cart is NOT modified for Buy Now orders
        
        android.util.Log.d("DataManager", "Order created from menu item (Buy Now): ${order.orderNumber}, item: ${menuItem.name}")
        return order
    }
    
    // Menu items storage
    private val menuItems = mutableListOf<MenuItem>()

    fun setMenuItems(items: List<MenuItem>) {
        menuItems.clear()
        menuItems.addAll(items)
    }

    fun getMenuItems(): List<MenuItem> {
        return menuItems.toList()
    }

    fun getMenuItemsByCategory(category: String): List<MenuItem> {
        // If "All" is selected, return all menu items
        if (category.equals("All", ignoreCase = true)) {
            return menuItems.toList()
        }
        // Otherwise, filter by category
        return menuItems.filter { it.category.equals(category, ignoreCase = true) }
    }
    
    fun getMenuItemByName(name: String): MenuItem? {
        return menuItems.find { it.name == name }
    }
    
    // Temporary storage for Buy Now menu item (to avoid Intent size limitations)
    private var buyNowMenuItem: MenuItem? = null
    
    fun setBuyNowMenuItem(menuItem: MenuItem) {
        buyNowMenuItem = menuItem
        android.util.Log.d("DataManager", "Buy Now menu item stored: ${menuItem.name}")
    }
    
    fun getBuyNowMenuItem(): MenuItem? {
        // Don't clear automatically - let CheckoutActivity manage when to clear
        return buyNowMenuItem
    }
    
    fun getBuyNowMenuItemAndClear(): MenuItem? {
        val item = buyNowMenuItem
        // Clear after retrieval (used when we want to clear immediately)
        buyNowMenuItem = null
        return item
    }
    
    fun clearBuyNowMenuItem() {
        buyNowMenuItem = null
        android.util.Log.d("DataManager", "Buy Now menu item cleared")
    }
    
    // Order cancellation
    fun cancelOrder(orderNumber: String) {
        val order = orders.find { it.orderNumber == orderNumber }
        order?.let {
            val index = orders.indexOf(it)
            val cancelledOrder = it.copy(status = "Cancelled")
            orders[index] = cancelledOrder
            android.util.Log.d("DataManager", "Order $orderNumber cancelled locally")
            
            // Update order status in Firebase
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    firebaseHelper.updateOrderStatus(orderNumber, "cancelled")
                    // Also save the full order to Firebase to ensure all data is synced
                    saveOrderToFirebase(cancelledOrder)
                    android.util.Log.d("DataManager", "Order $orderNumber cancelled in Firebase")
                } catch (e: Exception) {
                    android.util.Log.e("DataManager", "Error cancelling order in Firebase: ${e.message}", e)
                    // Continue even if Firebase update fails - local update is done
                }
            }
        }
    }
    
    // User data
    var currentUserData: com.example.hiddencapp.models.User? = null
    
    fun getCurrentUser(): com.example.hiddencapp.models.User? {
        return currentUserData
    }
    
    fun getUserStats(): Triple<Int, Double, String> {
        val totalOrders = orders.size
        val totalSpent = orders.sumOf { 
            it.totalAmount.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0 
        }
        val memberSince = currentUserData?.createdAt?.let {
            SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(it))
        } ?: "N/A"
        return Triple(totalOrders, totalSpent, memberSince)
    }
    
    fun updateUserProfile(name: String, email: String, phone: String) {
        currentUserData?.let { user: com.example.hiddencapp.models.User ->
            currentUserData = user.copy(
                name = name,
                email = email,
                phone = phone
            )
            android.util.Log.d("DataManager", "User profile updated")
        }
    }
    
    fun updateUserAvatar(avatarRes: Int) {
        currentUserData?.let { user: com.example.hiddencapp.models.User ->
            currentUserData = user.copy(avatarRes = avatarRes)
            android.util.Log.d("DataManager", "User avatar updated")
        }
    }
    
    // Delivery addresses
    data class DeliveryAddress(
        val id: String,
        val label: String,
        val municipality: String,
        val barangay: String,
        val specificAddress: String,
        val isDefault: Boolean = false
    ) {
        fun getFullAddress(): String {
            return "$specificAddress, $barangay, $municipality"
        }
    }
    
    private val deliveryAddresses = mutableListOf<DeliveryAddress>()
    
    fun getDeliveryAddresses(): List<DeliveryAddress> {
        return deliveryAddresses.toList()
    }
    
    suspend fun addDeliveryAddress(address: DeliveryAddress) {
        val uid = getCurrentUserId()
        if (uid == null) {
            android.util.Log.w("DataManager", "Cannot add delivery address: User not logged in")
            throw IllegalStateException("User must be logged in to save delivery addresses")
        }
        
        if (address.isDefault) {
            // Remove default from other addresses
            deliveryAddresses.forEachIndexed { index, addr ->
                if (addr.isDefault) {
                    deliveryAddresses[index] = addr.copy(isDefault = false)
                }
            }
        }
        deliveryAddresses.add(address)
        android.util.Log.d("DataManager", "Delivery address added locally: ${address.label} (Total: ${deliveryAddresses.size})")
        
        try {
            // Save to Firebase (wait for completion)
            android.util.Log.d("DataManager", "Saving ${deliveryAddresses.size} addresses to Firebase for user: $uid")
            firebaseHelper.saveDeliveryAddresses(uid, deliveryAddresses.toList())
            android.util.Log.d("DataManager", "Successfully saved addresses to Firebase")
            
            // Sync to MySQL
            val user = currentUserData
            if (user != null && user.id > 0) {
                val mysqlId = user.id
                val userEmail = user.email
                val username = user.username
                
                android.util.Log.d("DataManager", "Syncing ${deliveryAddresses.size} addresses to MySQL for user ID: $mysqlId")
                // Sync all addresses to MySQL (to ensure consistency)
                val mysqlSuccess = com.example.hiddencapp.utils.MySQLSyncHelper.syncDeliveryAddressesToMySQL(
                    mysqlId,
                    userEmail,
                    username,
                    deliveryAddresses.toList()
                )
                if (mysqlSuccess) {
                    android.util.Log.d("DataManager", "Successfully synced addresses to MySQL")
                } else {
                    android.util.Log.w("DataManager", "Failed to sync addresses to MySQL (but saved to Firebase)")
                }
            } else {
                android.util.Log.w("DataManager", "User data not available (id=${user?.id}), skipping MySQL sync")
            }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error saving delivery addresses: ${e.message}", e)
            e.printStackTrace()
            // Remove address from local list if save failed
            deliveryAddresses.remove(address)
            throw e // Re-throw to let caller know save failed
        }
    }
    
    fun updateDeliveryAddress(id: String, updatedAddress: DeliveryAddress) {
        val index = deliveryAddresses.indexOfFirst { it.id == id }
        if (index != -1) {
            if (updatedAddress.isDefault) {
                // Remove default from other addresses
                deliveryAddresses.forEachIndexed { i, addr ->
                    if (addr.isDefault && i != index) {
                        deliveryAddresses[i] = addr.copy(isDefault = false)
                    }
                }
            }
            deliveryAddresses[index] = updatedAddress
            android.util.Log.d("DataManager", "Delivery address updated: ${updatedAddress.label}")
            
            // Save to both Firebase and MySQL if user is logged in
            val uid = getCurrentUserId()
            if (uid != null) {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // Save to Firebase
                        firebaseHelper.saveDeliveryAddresses(uid, deliveryAddresses.toList())
                        
                        // Sync to MySQL
                        val user = currentUserData
                        if (user != null && user.id > 0) {
                            val mysqlId = user.id
                            val userEmail = user.email
                            val username = user.username
                            
                            // Update specific address in MySQL
                            com.example.hiddencapp.utils.MySQLSyncHelper.updateDeliveryAddressInMySQL(
                                mysqlId,
                                userEmail,
                                username,
                                updatedAddress
                            )
                        } else {
                            android.util.Log.w("DataManager", "User data not available, skipping MySQL sync")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("DataManager", "Error updating delivery addresses: ${e.message}", e)
                    }
                }
            }
        }
    }
    
    suspend fun deleteDeliveryAddress(addressId: String) {
        val uid = getCurrentUserId()
        if (uid == null) {
            android.util.Log.w("DataManager", "Cannot delete delivery address: User not logged in")
            throw IllegalStateException("User must be logged in to delete delivery addresses")
        }
        
        val addressToDelete = deliveryAddresses.find { it.id == addressId }
        if (addressToDelete == null) {
            android.util.Log.w("DataManager", "Address not found: $addressId")
            return
        }
        
        deliveryAddresses.removeAll { it.id == addressId }
        android.util.Log.d("DataManager", "Delivery address deleted locally: ${addressToDelete.label} (Remaining: ${deliveryAddresses.size})")
        
        try {
            // Save updated list to Firebase (wait for completion)
            android.util.Log.d("DataManager", "Saving ${deliveryAddresses.size} addresses to Firebase after deletion")
            firebaseHelper.saveDeliveryAddresses(uid, deliveryAddresses.toList())
            android.util.Log.d("DataManager", "Successfully saved addresses to Firebase after deletion")
            
            // Sync to MySQL
            val user = currentUserData
            if (user != null && user.id > 0) {
                val mysqlId = user.id
                val userEmail = user.email
                val username = user.username
                
                android.util.Log.d("DataManager", "Syncing ${deliveryAddresses.size} addresses to MySQL after deletion")
                // Sync all addresses to MySQL (to ensure consistency)
                val mysqlSuccess = com.example.hiddencapp.utils.MySQLSyncHelper.syncDeliveryAddressesToMySQL(
                    mysqlId,
                    userEmail,
                    username,
                    deliveryAddresses.toList()
                )
                if (mysqlSuccess) {
                    android.util.Log.d("DataManager", "Successfully synced addresses to MySQL after deletion")
                } else {
                    android.util.Log.w("DataManager", "Failed to sync addresses to MySQL after deletion (but saved to Firebase)")
                }
                
                // Also try to delete from MySQL directly
                com.example.hiddencapp.utils.MySQLSyncHelper.deleteDeliveryAddressFromMySQL(mysqlId, addressId)
            } else {
                android.util.Log.w("DataManager", "User data not available (id=${user?.id}), skipping MySQL sync")
            }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error deleting delivery address: ${e.message}", e)
            e.printStackTrace()
            // Add address back to local list if save failed
            addressToDelete?.let { deliveryAddresses.add(it) }
            throw e // Re-throw to let caller know delete failed
        }
    }
    
    suspend fun loadDeliveryAddressesFromFirebase(uid: String) {
        try {
            val addresses = firebaseHelper.getDeliveryAddresses(uid)
            deliveryAddresses.clear()
            deliveryAddresses.addAll(addresses)
            android.util.Log.d("DataManager", "Loaded ${addresses.size} delivery addresses from Firebase for user: $uid")
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error loading delivery addresses from Firebase: ${e.message}", e)
        }
    }
    
    suspend fun loadDeliveryAddressesFromMySQL(userId: Int) {
        try {
            val addresses = com.example.hiddencapp.utils.MySQLSyncHelper.loadDeliveryAddressesFromMySQL(userId)
            if (addresses.isNotEmpty()) {
                // Merge with existing addresses (update existing, add new)
                addresses.forEach { mysqlAddress ->
                    val existingIndex = deliveryAddresses.indexOfFirst { it.id == mysqlAddress.id }
                    if (existingIndex != -1) {
                        // Update existing address
                        deliveryAddresses[existingIndex] = mysqlAddress
                    } else {
                        // Add new address
                        deliveryAddresses.add(mysqlAddress)
                    }
                }
                android.util.Log.d("DataManager", "Loaded ${addresses.size} delivery addresses from MySQL for user: $userId. Total addresses: ${deliveryAddresses.size}")
                
                // Also sync to Firebase to keep both in sync
                val uid = getCurrentUserId()
                if (uid != null) {
                    firebaseHelper.saveDeliveryAddresses(uid, deliveryAddresses.toList())
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error loading delivery addresses from MySQL: ${e.message}", e)
        }
    }
    
    suspend fun syncDeliveryAddressesFromBothSources(uid: String, userId: Int) {
        // Load from both Firebase and MySQL, then merge
        try {
            // Load from Firebase first
            loadDeliveryAddressesFromFirebase(uid)
            
            // Also load from MySQL and merge
            if (userId > 0) {
                loadDeliveryAddressesFromMySQL(userId)
            }
            
            android.util.Log.d("DataManager", "Synced delivery addresses from both sources. Total: ${deliveryAddresses.size}")
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error syncing delivery addresses: ${e.message}", e)
        }
    }
    
    // Rider-related methods
    fun setCurrentUser(username: String, userRole: String) {
        val uid = getCurrentUserId() ?: ""
        currentUserData = com.example.hiddencapp.models.User(
            uid = uid,
            username = username,
            role = userRole,
            email = getAuth()?.currentUser?.email ?: "",
            phone = "",
            avatarRes = R.drawable.logo
        )
        android.util.Log.d("DataManager", "Current user set: $username ($userRole)")
    }
    
    fun getRiderEarnings(): Pair<Int, Double> {
        // For now, we'll calculate from all delivered orders
        // In the future, this should filter by riderId from Firebase
        // val riderId = getCurrentUserId() ?: return Pair(0, 0.0)
        val riderOrders = orders.filter { order ->
            order.status.equals("Delivered", ignoreCase = true)
        }
        val totalDeliveries = riderOrders.size
        val totalEarnings = riderOrders.sumOf { order ->
            // Calculate earnings (assuming a fixed rate per delivery or percentage)
            // For now, using a simple calculation: 10% of order total
            val orderTotal = order.totalAmount.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
            orderTotal * 0.10 // 10% commission
        }
        return Pair(totalDeliveries, totalEarnings)
    }
    
    suspend fun getAvailablePickupOrders(): List<Order> {
        return try {
            // Get orders with ready_for_pickup or ready status and no rider assigned
            val allReadyOrders = firebaseHelper.getOrdersByStatus("ready_for_pickup") + 
                                firebaseHelper.getOrdersByStatus("ready")
            
            // Filter out orders that already have a rider assigned
            val availableOrders = allReadyOrders.filter { order ->
                order.riderId.isNullOrEmpty()
            }
            
            android.util.Log.d("DataManager", "Found ${availableOrders.size} available pickup orders (out of ${allReadyOrders.size} ready orders)")
            
            availableOrders.map { firebaseOrder ->
                convertFirebaseOrderToUIOrder(firebaseOrder)
            }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error getting available orders: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun getMyActiveDeliveries(): List<Order> {
        return try {
            val riderId = getCurrentUserId() ?: return emptyList()
            val firebaseOrders = firebaseHelper.getOrdersByRider(riderId)
            firebaseOrders.filter { it.status == "out_for_delivery" }
                .map { convertFirebaseOrderToUIOrder(it) }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error getting active deliveries: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun getRecentDeliveredOrders(limit: Int = 3): List<Order> {
        return try {
            val riderId = getCurrentUserId() ?: return emptyList()
            val firebaseOrders = firebaseHelper.getOrdersByRider(riderId)
            firebaseOrders.filter { it.status == "delivered" }
                .sortedByDescending { it.updatedAt }
                .take(limit)
                .map { convertFirebaseOrderToUIOrder(it) }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error getting recent delivered orders: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun getMyDeliveryHistory(): List<Order> {
        return try {
            val riderId = getCurrentUserId() ?: return emptyList()
            val firebaseOrders = firebaseHelper.getOrdersByRider(riderId)
            firebaseOrders.filter { it.status == "delivered" }
                .sortedByDescending { it.updatedAt }
                .map { convertFirebaseOrderToUIOrder(it) }
        } catch (e: Exception) {
            android.util.Log.e("DataManager", "Error getting delivery history: ${e.message}", e)
            emptyList()
        }
    }
    
    fun assignOrderToCurrentRider(orderNumber: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val riderId = getCurrentUserId() ?: return@launch
                val riderName = currentUserData?.username ?: getAuth()?.currentUser?.displayName ?: "Rider"
                firebaseHelper.assignRiderToOrder(orderNumber, riderId, riderName)
                android.util.Log.d("DataManager", "Order $orderNumber assigned to rider: $riderId")
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error assigning order to rider: ${e.message}", e)
            }
        }
    }
    
    fun markPickedUp(orderNumber: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseHelper.updateOrderStatus(orderNumber, "out_for_delivery")
                // Update local order status
                val index = orders.indexOfFirst { it.orderNumber == orderNumber }
                if (index != -1) {
                    orders[index] = orders[index].copy(status = "Out for Delivery")
                }
                android.util.Log.d("DataManager", "Order $orderNumber marked as picked up")
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error marking order as picked up: ${e.message}", e)
            }
        }
    }
    
    fun markDelivered(orderNumber: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseHelper.updateOrderStatus(orderNumber, "delivered")
                // Update local order status
                val index = orders.indexOfFirst { it.orderNumber == orderNumber }
                if (index != -1) {
                    orders[index] = orders[index].copy(status = "Delivered")
                }
                android.util.Log.d("DataManager", "Order $orderNumber marked as delivered")
            } catch (e: Exception) {
                android.util.Log.e("DataManager", "Error marking order as delivered: ${e.message}", e)
            }
        }
    }
}



