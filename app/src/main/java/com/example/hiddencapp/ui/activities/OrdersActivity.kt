package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ActivityOrdersBinding
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.ui.adapters.OrderAdapter
import com.example.hiddencapp.data.enums.OrderStatus
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await

class OrdersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrdersBinding
    private lateinit var orderAdapter: OrderAdapter
    private val timerHandler = Handler(Looper.getMainLooper())
    private var timerRunnable: Runnable? = null
    private var orderListener: ValueEventListener? = null  // Real-time listener for order updates
    private var currentFilter: String = "All"  // Current filter status

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrdersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupRecyclerView()
        setupSwipeRefresh()
        setupRealtimeOrderListener()  // Set up real-time listener for order updates
        loadOrders()  // Initial load
        updateCartBadge()
        startTimer()
    }
    
    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            refreshData()
        }
        
        // Configure refresh colors
        binding.swipeRefreshLayout.setColorSchemeResources(
            android.R.color.holo_blue_bright,
            android.R.color.holo_green_light,
            android.R.color.holo_orange_light,
            android.R.color.holo_red_light
        )
    }
    
    private fun refreshData() {
        // Fetch fresh orders from Firebase
        CoroutineScope(Dispatchers.Main).launch {
            try {
                android.util.Log.d("OrdersActivity", "Refreshing orders from Firebase...")
                
                // Show loading indicator
                binding.progressBarOrders.visibility = android.view.View.VISIBLE
                binding.rvOrders.visibility = android.view.View.GONE
                
                // Load orders from Firebase using DataManager
                val success = withContext(Dispatchers.IO) {
                    DataManager.loadOrdersFromFirebase()
                }
                
                // Get orders from DataManager
                val orders = DataManager.getOrders()
                
                // Hide loading indicator
                binding.progressBarOrders.visibility = android.view.View.GONE
                binding.rvOrders.visibility = android.view.View.VISIBLE
                
                // Update adapter with fresh orders
                orderAdapter.submitList(orders)
                updateOrderStats()
                
                // Stop refreshing
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(this@OrdersActivity, "Orders refreshed successfully", Toast.LENGTH_SHORT).show()
                
            } catch (e: Exception) {
                android.util.Log.e("OrdersActivity", "Error refreshing orders: ${e.message}", e)
                binding.progressBarOrders.visibility = android.view.View.GONE
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(this@OrdersActivity, "Failed to refresh orders", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateCartBadge()
        startTimer()
        // Real-time listener is already active, it will automatically update when orders change
    }

    override fun onPause() {
        super.onPause()
        stopTimer()
        // Keep listener active even when paused so we get updates
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTimer()
        removeRealtimeOrderListener()  // Remove listener when activity is destroyed
    }

    private fun setupUI() {
        // Navigation bar clicks
        binding.navHome.setOnClickListener {
            val intent = Intent(this@OrdersActivity, CustomerDashboardActivity::class.java)
            startActivity(intent)
            finish()
        }

        binding.navMenu.setOnClickListener {
            val intent = Intent(this@OrdersActivity, MenuActivity::class.java)
            startActivity(intent)
        }

        binding.navCart.setOnClickListener {
            val intent = Intent(this@OrdersActivity, CartActivity::class.java)
            startActivity(intent)
        }

        binding.navOrders.setOnClickListener {
            Toast.makeText(this, "You're already on Orders!", Toast.LENGTH_SHORT).show()
        }

        binding.navProfile.setOnClickListener {
            val intent = Intent(this@OrdersActivity, ProfileActivity::class.java)
            startActivity(intent)
        }

        // Filter buttons
        binding.btnAllOrders.setOnClickListener {
            filterOrders("All")
        }

        binding.btnPendingOrders.setOnClickListener {
            filterOrders("Pending")
        }

        binding.btnProcessingOrders.setOnClickListener {
            filterOrders("Processing")
        }

        binding.btnReadyPickupOrders.setOnClickListener {
            filterOrders("Ready for Pickup")
        }

        binding.btnOutDeliveryOrders.setOnClickListener {
            filterOrders("Out for Delivery")
        }

        binding.btnDeliveredOrders.setOnClickListener {
            filterOrders("Delivered")
        }

        binding.btnCancelledOrders.setOnClickListener {
            filterOrders("Cancelled")
        }

        binding.btnReturnRefundOrders.setOnClickListener {
            filterOrders("Return and Refund")
        }
    }

    private fun setupRecyclerView() {
        orderAdapter = OrderAdapter(
            onOrderClick = { order ->
                showOrderDetailsDialog(order)
            },
            onCancelOrder = { order ->
                showCancelOrderDialog(order)
            }
        )
        
        binding.rvOrders.layoutManager = LinearLayoutManager(this)
        binding.rvOrders.adapter = orderAdapter
    }

    /**
     * Set up real-time listener for order updates
     * This will automatically update the UI when order status changes in Firebase
     */
    private fun setupRealtimeOrderListener() {
        val uid = DataManager.getCurrentUserId()
        if (uid == null) {
            android.util.Log.w("OrdersActivity", "No user logged in, cannot set up real-time listener")
            return
        }
        
        android.util.Log.d("OrdersActivity", "Setting up real-time order listener for user: $uid")
        
        val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
        
        // Set up listener for user orders
        // This listener will be called automatically whenever orders change in Firebase
        orderListener = firebaseHelper.listenToUserOrders(uid) { firebaseOrders ->
            // This callback is called whenever orders change in Firebase (including status changes)
            android.util.Log.d("OrdersActivity", "📡📡📡 REAL-TIME CALLBACK TRIGGERED!")
            android.util.Log.d("OrdersActivity", "   Received ${firebaseOrders.size} orders from Firebase")
            android.util.Log.d("OrdersActivity", "   Orders: ${firebaseOrders.map { "${it.id}=${it.status}" }}")
            
            // Process update on background thread, then update UI on main thread
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // firebaseOrders is already filtered by customerId from the listener
                    // Convert Firebase Order models to UI Order models
                    val uiOrders = mutableListOf<com.example.hiddencapp.ui.models.Order>()
                    
                    android.util.Log.d("OrdersActivity", "Processing ${firebaseOrders.size} orders from real-time listener")
                    
                    for (firebaseOrder in firebaseOrders) {
                        try {
                            val orderId = firebaseOrder.id
                            val statusValue = firebaseOrder.status
                            
                            android.util.Log.d("OrdersActivity", "🔄 Processing order $orderId: Firebase status='$statusValue'")
                            
                            // Parse status - convert to UI format
                            // Status from Firebase is already normalized to lowercase in parseOrderFromData
                            val status = when (statusValue.lowercase().trim()) {
                                "pending" -> "Pending"
                                "confirmed", "processing", "preparing" -> "Processing"
                                "ready", "ready_for_pickup", "ready for pickup" -> "Ready for Pickup"
                                "out_for_delivery", "out for delivery" -> "Out for Delivery"
                                "delivered" -> "Delivered"
                                "cancelled", "canceled" -> "Cancelled"
                                else -> {
                                    android.util.Log.w("OrdersActivity", "⚠️ Unknown status: '$statusValue', using as-is")
                                    // Try to capitalize first letter as fallback
                                    statusValue.replaceFirstChar { it.uppercase() }
                                }
                            }
                            
                            android.util.Log.d("OrdersActivity", "✅ Order $orderId: Converted status='$status' (from Firebase: '$statusValue')")
                            
                            // Parse cartItems from Firebase order items
                            val cartItemsList = firebaseOrder.items.map { orderItem ->
                                com.example.hiddencapp.ui.models.CartItem(
                                    name = orderItem.menuItemName,
                                    description = "", // Not stored in Firebase Order model
                                    price = "₱${String.format("%.2f", orderItem.price)}",
                                    imageUrl = "", // Not stored in Firebase Order model
                                    imageRes = 0,
                                    category = "", // Not stored in Firebase Order model
                                    quantity = orderItem.quantity
                                )
                            }
                            
                            // Parse dates
                            val createdAt = firebaseOrder.createdAt
                            val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                            val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                            val orderDate = dateFormat.format(java.util.Date(createdAt))
                            val orderTime = timeFormat.format(java.util.Date(createdAt))
                            
                            // Get total amount from Firebase order
                            val totalAmount = firebaseOrder.totalAmount
                            val totalAmountDisplay = "₱${String.format("%.2f", totalAmount)}"
                            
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
                            
                            val order = com.example.hiddencapp.ui.models.Order(
                                orderNumber = orderId,
                                status = status,
                                totalAmount = totalAmountDisplay,
                                orderDate = orderDate,
                                orderTime = orderTime,
                                itemCount = firebaseOrder.items.size,
                                deliveryAddress = firebaseOrder.deliveryAddress,
                                paymentMethod = "Cash on Delivery", // Default, can be enhanced
                                createdAt = createdAt,
                                cartItems = cartItemsList,
                                municipality = municipality,
                                barangay = barangay,
                                specificAddress = "", // Not stored in Firebase Order model
                                customerName = firebaseOrder.customerName,
                                customerPhone = customerPhone,
                                customerEmail = customerEmail
                            )
                            uiOrders.add(order)
                            
                            android.util.Log.d("OrdersActivity", "✅ Parsed order: $orderId, status=$status")
                        } catch (e: Exception) {
                            android.util.Log.e("OrdersActivity", "Error parsing order in real-time listener: ${e.message}", e)
                            e.printStackTrace()
                        }
                    }
                    
                    // Sort by creation date (newest first)
                    val sortedOrders = uiOrders.sortedByDescending { it.createdAt }
                    
                    android.util.Log.d("OrdersActivity", "📊 Processed ${sortedOrders.size} orders with statuses: ${sortedOrders.map { "${it.orderNumber}=${it.status}" }}")
                    
                    // Merge with existing orders in DataManager (don't replace, merge to keep newly created orders)
                    val existingOrders = DataManager.getOrders()
                    val ordersMap = mutableMapOf<String, com.example.hiddencapp.ui.models.Order>()
                    
                    // First, add existing local orders (newly created orders that might not be in Firebase yet)
                    existingOrders.forEach { order ->
                        ordersMap[order.orderNumber] = order
                        android.util.Log.d("OrdersActivity", "   Local order: ${order.orderNumber} status=${order.status}")
                    }
                    
                    // Then, add/update with Firebase orders (will update existing orders with same orderNumber)
                    // IMPORTANT: Firebase orders will overwrite local orders with updated status
                    var statusChanged = false
                    sortedOrders.forEach { order ->
                        val existingOrder = ordersMap[order.orderNumber]
                        if (existingOrder != null && existingOrder.status != order.status) {
                            statusChanged = true
                            android.util.Log.d("OrdersActivity", "🔄🔄🔄 STATUS CHANGE DETECTED: ${order.orderNumber}")
                            android.util.Log.d("OrdersActivity", "   Old status: '${existingOrder.status}'")
                            android.util.Log.d("OrdersActivity", "   New status: '${order.status}'")
                        }
                        ordersMap[order.orderNumber] = order
                        android.util.Log.d("OrdersActivity", "   Firebase order: ${order.orderNumber} status=${order.status}")
                    }
                    
                    if (statusChanged) {
                        android.util.Log.d("OrdersActivity", "✅ Status change detected! Orders will be updated in UI")
                    }
                    
                    val mergedOrders = ordersMap.values.sortedByDescending { it.createdAt }
                    android.util.Log.d("OrdersActivity", "📊 Merged orders: ${existingOrders.size} local + ${sortedOrders.size} from Firebase = ${mergedOrders.size} total")
                    
                    // Log final status of all orders
                    mergedOrders.forEach { order ->
                        android.util.Log.d("OrdersActivity", "   ✅ Final order: ${order.orderNumber} status='${order.status}'")
                    }
                    
                    // Update DataManager with merged orders
                    DataManager.updateOrders(mergedOrders.toList())

                    // Update UI on main thread
                    withContext(Dispatchers.Main) {
                        val orders = DataManager.getOrders()
                        
                        android.util.Log.d("OrdersActivity", "🔄 Updating UI with ${orders.size} orders from DataManager")
                        android.util.Log.d("OrdersActivity", "   Current filter: '$currentFilter'")
                        android.util.Log.d("OrdersActivity", "   All orders statuses: ${orders.map { "${it.orderNumber}=${it.status}" }}")

                        // Apply current filter if any
                        val filteredOrders = if (currentFilter == "All") {
                            orders
                        } else {
                            // Filter by status using OrderStatus enum
                            val filtered = orders.filter { order ->
                                val matches = when (currentFilter) {
                                    "Pending" -> order.getOrderStatus() == com.example.hiddencapp.data.enums.OrderStatus.PENDING
                                    "Processing" -> order.getOrderStatus() == com.example.hiddencapp.data.enums.OrderStatus.PROCESSING
                                    "Ready for Pickup" -> order.getOrderStatus() == com.example.hiddencapp.data.enums.OrderStatus.READY_FOR_PICKUP
                                    "Out for Delivery" -> order.getOrderStatus() == com.example.hiddencapp.data.enums.OrderStatus.OUT_FOR_DELIVERY
                                    "Delivered" -> order.getOrderStatus() == com.example.hiddencapp.data.enums.OrderStatus.DELIVERED
                                    "Cancelled" -> order.getOrderStatus() == com.example.hiddencapp.data.enums.OrderStatus.CANCELLED
                                    else -> true
                                }
                                if (!matches) {
                                    android.util.Log.d("OrdersActivity", "   Filtered out: ${order.orderNumber} (status='${order.status}' doesn't match filter='$currentFilter')")
                                }
                                matches
                            }
                            android.util.Log.d("OrdersActivity", "   Filtered ${filtered.size} orders from ${orders.size} total (filter: '$currentFilter')")
                            filtered
                        }

                        // Force adapter update - use a new list instance to ensure DiffUtil detects changes
                        val ordersList = filteredOrders.toList() // Create new list instance
                        
                        // Check if status changed for any order
                        val currentAdapterList = orderAdapter.currentList
                        val statusChanges = mutableListOf<Int>() // Track positions with status changes
                        
                        ordersList.forEachIndexed { index, newOrder ->
                            val oldOrder = currentAdapterList.find { it.orderNumber == newOrder.orderNumber }
                            if (oldOrder != null && oldOrder.status != newOrder.status) {
                                statusChanges.add(index)
                                android.util.Log.d("OrdersActivity", "🔄 Status changed for order at position $index: ${oldOrder.orderNumber} '${oldOrder.status}' -> '${newOrder.status}'")
                            }
                        }
                        
                        // Submit new list - DiffUtil will automatically detect changes and update only changed items
                        orderAdapter.submitList(ordersList) {
                            android.util.Log.d("OrdersActivity", "✅ Adapter submitted ${ordersList.size} orders")
                            
                            // If status changed, notify specific items to ensure UI updates
                            if (statusChanges.isNotEmpty()) {
                                android.util.Log.d("OrdersActivity", "🔄 Notifying ${statusChanges.size} items with status changes")
                                statusChanges.forEach { position ->
                                    if (position < ordersList.size) {
                                        orderAdapter.notifyItemChanged(position, "status_changed")
                                    }
                                }
                            }
                            
                            // Also request layout to ensure views are redrawn
                            binding.rvOrders.post {
                                binding.rvOrders.requestLayout()
                                android.util.Log.d("OrdersActivity", "✅ RecyclerView layout requested after adapter update")
                            }
                        }
                        
                        // Also update order stats
                        updateOrderStats()

                        android.util.Log.d("OrdersActivity", "✅✅✅ UI UPDATE COMPLETE!")
                        android.util.Log.d("OrdersActivity", "   Total orders: ${orders.size}")
                        android.util.Log.d("OrdersActivity", "   Filtered orders: ${filteredOrders.size} (filter: '$currentFilter')")
                        android.util.Log.d("OrdersActivity", "   Filtered orders statuses: ${filteredOrders.map { "${it.orderNumber}=${it.status}" }}")

                        // Hide loading indicator if it was shown
                        binding.progressBarOrders.visibility = android.view.View.GONE
                        binding.rvOrders.visibility = android.view.View.VISIBLE

                        // Stop swipe refresh if it was refreshing
                        binding.swipeRefreshLayout.isRefreshing = false
                    }
                } catch (e: Exception) {
                    android.util.Log.e("OrdersActivity", "❌ Error processing real-time order update: ${e.message}", e)
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        binding.swipeRefreshLayout.isRefreshing = false
                    }
                }
            }
        }
        
        android.util.Log.d("OrdersActivity", "✅ Real-time order listener set up successfully")
    }
    
    /**
     * Remove real-time order listener
     */
    private fun removeRealtimeOrderListener() {
        orderListener?.let { listener ->
            val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
            // Listener is attached to /order path (not user_order path)
            firebaseHelper.removeListener(listener, "order")
            android.util.Log.d("OrdersActivity", "Real-time order listener removed from /order path")
            orderListener = null
        }
    }
    
    private fun loadOrders() {
        // Show loading indicator
        binding.progressBarOrders.visibility = android.view.View.VISIBLE
        binding.rvOrders.visibility = android.view.View.GONE
        
        // First, show local orders immediately (newly created orders that might not be in Firebase yet)
        val localOrders = DataManager.getOrders()
        if (localOrders.isNotEmpty()) {
            android.util.Log.d("OrdersActivity", "Showing ${localOrders.size} local orders immediately")
            orderAdapter.submitList(localOrders)
            updateOrderStats()
            binding.progressBarOrders.visibility = android.view.View.GONE
            binding.rvOrders.visibility = android.view.View.VISIBLE
        }
        
        // Load orders from Firebase (initial load)
        // Note: Real-time listener will handle subsequent updates automatically
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    DataManager.loadOrdersFromFirebase()
                }
                
                // Get updated orders (merged local + Firebase)
                val orders = DataManager.getOrders()
                android.util.Log.d("OrdersActivity", "Loaded ${orders.size} orders from Firebase (merged with local)")
                orderAdapter.submitList(orders)
                updateOrderStats()
                
                // Hide loading indicator and show RecyclerView
                binding.progressBarOrders.visibility = android.view.View.GONE
                binding.rvOrders.visibility = android.view.View.VISIBLE
            } catch (e: Exception) {
                android.util.Log.e("OrdersActivity", "Error loading orders: ${e.message}", e)
                // Fallback to local orders
                val orders = DataManager.getOrders()
                android.util.Log.d("OrdersActivity", "Using ${orders.size} local orders due to error")
                orderAdapter.submitList(orders)
                updateOrderStats()
                
                binding.progressBarOrders.visibility = android.view.View.GONE
                binding.rvOrders.visibility = android.view.View.VISIBLE
            }
        }
    }

    private fun filterOrders(status: String) {
        currentFilter = status  // Update current filter
        val allOrders = DataManager.getOrders()
        val filteredOrders = when (status) {
            "All" -> allOrders
            "Pending" -> allOrders.filter { it.getOrderStatus() == OrderStatus.PENDING }
            "Processing" -> allOrders.filter { it.getOrderStatus() == OrderStatus.PROCESSING }
            "Ready for Pickup" -> allOrders.filter { it.getOrderStatus() == OrderStatus.READY_FOR_PICKUP }
            "Out for Delivery" -> allOrders.filter { it.getOrderStatus() == OrderStatus.OUT_FOR_DELIVERY }
            "Delivered" -> allOrders.filter { it.getOrderStatus() == OrderStatus.DELIVERED }
            "Cancelled" -> allOrders.filter { it.getOrderStatus() == OrderStatus.CANCELLED }
            "Return and Refund" -> allOrders.filter { it.getOrderStatus() == OrderStatus.RETURN_AND_REFUND }
            else -> allOrders
        }
        
        orderAdapter.submitList(filteredOrders)
        
        // Update filter button states
        updateFilterButtons(status)
    }

    private fun updateFilterButtons(selectedStatus: String) {
        binding.apply {
            btnAllOrders.isSelected = selectedStatus == "All"
            btnPendingOrders.isSelected = selectedStatus == "Pending"
            btnProcessingOrders.isSelected = selectedStatus == "Processing"
            btnReadyPickupOrders.isSelected = selectedStatus == "Ready for Pickup"
            btnOutDeliveryOrders.isSelected = selectedStatus == "Out for Delivery"
            btnDeliveredOrders.isSelected = selectedStatus == "Delivered"
            btnCancelledOrders.isSelected = selectedStatus == "Cancelled"
            btnReturnRefundOrders.isSelected = selectedStatus == "Return and Refund"
        }
    }

    private fun updateOrderStats() {
        val orders = DataManager.getOrders()
        val totalOrders = orders.size
        val pendingOrders = orders.count { it.getOrderStatus() == OrderStatus.PENDING }
        val deliveredOrders = orders.count { it.getOrderStatus() == OrderStatus.DELIVERED }
        val cancelledOrders = orders.count { 
            it.getOrderStatus() == OrderStatus.CANCELLED || 
            it.getOrderStatus() == OrderStatus.RETURN_AND_REFUND 
        }
        
        binding.apply {
            tvTotalOrders.text = totalOrders.toString()
            tvPendingOrders.text = pendingOrders.toString()
            tvCompletedOrders.text = deliveredOrders.toString()
        }
    }

    private fun updateCartBadge() {
        val cartItemCount = DataManager.getCartItemCount()
        val badge = binding.tvNavCartBadge
        
        if (cartItemCount > 0) {
            badge.visibility = android.view.View.VISIBLE
            badge.text = cartItemCount.toString()
            
            // Add pulse animation when badge updates
            val animation = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.cart_badge_pulse)
            badge.startAnimation(animation)
        } else {
            badge.visibility = android.view.View.GONE
        }
    }

    private fun showCancelOrderDialog(order: com.example.hiddencapp.ui.models.Order) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_cancel_order, null)
        
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()
        
        // Set order number
        dialogView.findViewById<TextView>(R.id.tvOrderNumber).text = "#${order.orderNumber}"
        
        // Get UI elements
        val radioGroupReasons = dialogView.findViewById<RadioGroup>(R.id.radioGroupReasons)
        val tilCustomReason = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilCustomReason)
        val etCustomReason = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etCustomReason)
        val btnKeepOrder = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnKeepOrder)
        val btnConfirmCancel = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnConfirmCancel)
        
        // Handle "Other" reason selection
        radioGroupReasons.setOnCheckedChangeListener { _, checkedId ->
            tilCustomReason.visibility = if (checkedId == R.id.rbOther) {
                android.view.View.VISIBLE
            } else {
                android.view.View.GONE
            }
        }
        
        // Keep Order button
        btnKeepOrder.setOnClickListener {
            dialog.dismiss()
        }
        
        // Confirm Cancel button
        btnConfirmCancel.setOnClickListener {
            val selectedReason = when (radioGroupReasons.checkedRadioButtonId) {
                R.id.rbChangeMind -> "Changed my mind"
                R.id.rbWrongOrder -> "Wrong order placed"
                R.id.rbFoundAlternative -> "Found alternative elsewhere"
                R.id.rbDeliveryIssue -> "Delivery address issue"
                R.id.rbPaymentIssue -> "Payment method issue"
                R.id.rbOther -> etCustomReason.text?.toString()?.takeIf { it.isNotBlank() } ?: "Other reason"
                else -> "No reason specified"
            }
            
            dialog.dismiss()
            cancelOrder(order, selectedReason)
        }
        
        dialog.show()
    }

    private fun showOrderDetailsDialog(order: com.example.hiddencapp.ui.models.Order) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_order_details, null)
        
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()
        
        // Set rounded corners for dialog
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.decorView?.background = getDrawable(R.drawable.dialog_order_rounded_background)
        dialog.window?.decorView?.clipToOutline = true
        
        // Set dialog size
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.95).toInt(),
            (resources.displayMetrics.heightPixels * 0.90).toInt()
        )
        
        // Get UI elements
        val tvOrderNumber = dialogView.findViewById<TextView>(R.id.tvOrderNumber)
        val tvOrderDate = dialogView.findViewById<TextView>(R.id.tvOrderDate)
        val tvOrderStatus = dialogView.findViewById<TextView>(R.id.tvOrderStatus)
        val tvItemCount = dialogView.findViewById<TextView>(R.id.tvItemCount)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tvTotalAmount)
        val tvSubtotal = dialogView.findViewById<TextView>(R.id.tvSubtotal)
        val tvDeliveryFee = dialogView.findViewById<TextView>(R.id.tvDeliveryFee)
        val tvDeliveryAddress = dialogView.findViewById<TextView>(R.id.tvDeliveryAddress)
        val tvPaymentMethod = dialogView.findViewById<TextView>(R.id.tvPaymentMethod)
        val rvOrderItems = dialogView.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvOrderItems)
        val btnCloseHeader = dialogView.findViewById<ImageView>(R.id.btnCloseHeader)
        val btnClose = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnClose)
        val btnCancelOrder = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCancelOrder)
        
        // Populate order data
        tvOrderNumber.text = "#${order.orderNumber}"
        tvOrderDate.text = "${order.orderDate} at ${order.orderTime}"
        tvOrderStatus.text = order.statusDisplayName
        tvItemCount.text = "${order.itemCount} items"
        tvTotalAmount.text = order.totalAmount
        tvDeliveryAddress.text = order.deliveryAddress
        tvPaymentMethod.text = order.paymentMethod
        
        // Calculate and display subtotal and delivery fee
        val totalAmount = order.totalAmount.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
        
        // Fetch delivery fee from Firebase (async)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                val (deliveryFee, _) = firebaseHelper.getDeliverySettings()
                val subtotal = totalAmount - deliveryFee
                
                withContext(Dispatchers.Main) {
                    tvSubtotal.text = "₱${String.format("%.2f", subtotal)}"
                    tvDeliveryFee.text = "₱${String.format("%.2f", deliveryFee)}"
                }
            } catch (e: Exception) {
                android.util.Log.e("OrdersActivity", "Error loading delivery fee: ${e.message}", e)
                // Use default delivery fee on error
                val defaultDeliveryFee = 50.0
                val subtotal = totalAmount - defaultDeliveryFee
                withContext(Dispatchers.Main) {
                    tvSubtotal.text = "₱${String.format("%.2f", subtotal)}"
                    tvDeliveryFee.text = "₱${String.format("%.2f", defaultDeliveryFee)}"
                }
            }
        }
        
        // Initial display with default values (will be updated when Firebase loads)
        val defaultDeliveryFee = 50.0
        val initialSubtotal = totalAmount - defaultDeliveryFee
        tvSubtotal.text = "₱${String.format("%.2f", initialSubtotal)}"
        tvDeliveryFee.text = "₱${String.format("%.2f", defaultDeliveryFee)}"
        
        // Setup RecyclerView for order items
        if (order.cartItems.isNotEmpty()) {
            val orderItemAdapter = com.example.hiddencapp.ui.adapters.OrderItemAdapter()
            rvOrderItems.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
            rvOrderItems.adapter = orderItemAdapter
            orderItemAdapter.submitList(order.cartItems)
        } else {
            rvOrderItems.visibility = android.view.View.GONE
        }
        
        // Set status background
        val orderStatus = order.getOrderStatus()
        val statusBackground = when (orderStatus) {
            OrderStatus.PENDING -> R.drawable.status_pending_background
            OrderStatus.PROCESSING -> R.drawable.status_processing_background
            OrderStatus.READY_FOR_PICKUP -> R.drawable.status_ready_pickup_background
            OrderStatus.OUT_FOR_DELIVERY -> R.drawable.status_out_delivery_background
            OrderStatus.DELIVERED -> R.drawable.status_delivered_background
            OrderStatus.CANCELLED -> R.drawable.status_cancelled_background
            OrderStatus.RETURN_AND_REFUND -> R.drawable.status_return_refund_background
        }
        tvOrderStatus.setBackgroundResource(statusBackground)
        
        // Show cancel button only for cancellable orders
        if (order.canBeCancelled()) {
            btnCancelOrder.visibility = android.view.View.VISIBLE
            val remainingTime = order.getRemainingCancellationTime()
            val minutes = (remainingTime / (1000 * 60)).toInt()
            val seconds = ((remainingTime % (1000 * 60)) / 1000).toInt()
            btnCancelOrder.text = "Cancel Order (${minutes}:${String.format("%02d", seconds)})"
        } else {
            btnCancelOrder.visibility = android.view.View.GONE
        }
        
        // Button click handlers
        btnCloseHeader.setOnClickListener {
            dialog.dismiss()
        }
        
        btnClose.setOnClickListener {
            dialog.dismiss()
        }
        
        btnCancelOrder.setOnClickListener {
            dialog.dismiss()
            showCancelOrderDialog(order)
        }
        
        dialog.show()
    }

    private fun cancelOrder(order: com.example.hiddencapp.ui.models.Order, reason: String) {
        // Update order status to cancelled (updates both local and Firebase)
        DataManager.cancelOrder(order.orderNumber)
        
        // Immediately update UI with local change (optimistic update)
        val orders = DataManager.getOrders()
        orderAdapter.submitList(orders)
        updateOrderStats()
        
        // Show success message
        Toast.makeText(this, "Order #${order.orderNumber} has been cancelled\nReason: $reason", Toast.LENGTH_LONG).show()
        
        // Refresh from Firebase in background to ensure sync
        CoroutineScope(Dispatchers.Main).launch {
            kotlinx.coroutines.delay(1000) // Small delay to allow Firebase update
            
            try {
                val success = withContext(Dispatchers.IO) {
                    DataManager.loadOrdersFromFirebase()
                }
                
                // Refresh UI with latest data from Firebase
                val refreshedOrders = DataManager.getOrders()
                orderAdapter.submitList(refreshedOrders)
                updateOrderStats()
                
                android.util.Log.d("OrdersActivity", "Orders refreshed from Firebase after cancellation")
            } catch (e: Exception) {
                android.util.Log.e("OrdersActivity", "Error refreshing orders from Firebase after cancellation: ${e.message}", e)
                // UI already updated with local change, so this is just a background sync
            }
        }
    }

    private fun startTimer() {
        stopTimer() // Stop any existing timer
        
        timerRunnable = object : Runnable {
            override fun run() {
                // Update only cancel button texts without rebinding images
                // This prevents image blinking while timer is running
                updateCancelButtonTexts()
                
                // Schedule next update in 1 second
                timerHandler.postDelayed(this, 1000)
            }
        }
        
        timerHandler.post(timerRunnable!!)
    }
    
    private fun updateCancelButtonTexts() {
        // Update cancel button texts directly without rebinding entire items
        val layoutManager = binding.rvOrders.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager
        if (layoutManager != null) {
            val firstVisible = layoutManager.findFirstVisibleItemPosition()
            val lastVisible = layoutManager.findLastVisibleItemPosition()
            
            if (firstVisible != androidx.recyclerview.widget.RecyclerView.NO_POSITION && 
                lastVisible != androidx.recyclerview.widget.RecyclerView.NO_POSITION) {
                
                val orders = orderAdapter.currentList
                for (i in firstVisible..lastVisible) {
                    if (i < orders.size) {
                        val order = orders[i]
                        val viewHolder = binding.rvOrders.findViewHolderForAdapterPosition(i) as? OrderAdapter.OrderViewHolder
                        
                        viewHolder?.updateCancelButtonText(order)
                    }
                }
            }
        }
    }

    private fun stopTimer() {
        timerRunnable?.let {
            timerHandler.removeCallbacks(it)
            timerRunnable = null
        }
    }
}
