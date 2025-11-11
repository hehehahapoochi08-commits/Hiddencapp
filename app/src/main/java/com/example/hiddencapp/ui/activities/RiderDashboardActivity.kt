package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.databinding.ActivityRiderDashboardBinding
import com.example.hiddencapp.ui.adapters.RiderOrderAdapter
import com.example.hiddencapp.ui.adapters.ReadyPickupOrderAdapter
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RiderDashboardActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {
    
    private lateinit var binding: ActivityRiderDashboardBinding
    private lateinit var recentOrdersAdapter: RiderOrderAdapter
    private lateinit var readyPickupAdapter: ReadyPickupOrderAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiderDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupNavigationDrawer()
        setupRecyclerView()
        setupClickListeners()
        setupSwipeRefresh()
        
        loadDashboardData()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        // Set rider name from current user
        val currentUser = DataManager.getCurrentUser()
        binding.tvRiderName.text = currentUser?.name?.ifEmpty { currentUser?.username } ?: "Rider"
    }
    
    private fun setupNavigationDrawer() {
        val toggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.toolbar,
            0,
            0
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        
        binding.navigationView.setNavigationItemSelectedListener(this)
    }
    
    private fun setupRecyclerView() {
        // Recent Orders Adapter
        recentOrdersAdapter = RiderOrderAdapter(
            onPrimaryAction = { order ->
                // Handle order action
                Toast.makeText(this, "Order ${order.orderNumber} clicked", Toast.LENGTH_SHORT).show()
            },
            providePrimaryText = { order -> "View Details" }
        )
        binding.recyclerViewRecentOrders.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewRecentOrders.adapter = recentOrdersAdapter
        
        // Ready for Pickup Adapter
        readyPickupAdapter = ReadyPickupOrderAdapter(
            onAccept = { order ->
                acceptOrder(order)
            }
        )
        binding.recyclerViewReadyPickup.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewReadyPickup.adapter = readyPickupAdapter
    }
    
    private fun acceptOrder(order: com.example.hiddencapp.ui.models.Order) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Assign order to current rider and update status to out_for_delivery
                DataManager.assignOrderToCurrentRider(order.orderNumber)
                DataManager.markPickedUp(order.orderNumber)
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RiderDashboardActivity, "Order ${order.orderNumber} accepted successfully!", Toast.LENGTH_SHORT).show()
                    // Reload dashboard data to update lists
                    loadDashboardData()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    android.util.Log.e("RiderDashboard", "Error accepting order: ${e.message}", e)
                    Toast.makeText(this@RiderDashboardActivity, "Error accepting order: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun setupClickListeners() {
        // My Orders button
        binding.btnMyOrders.setOnClickListener {
            val intent = Intent(this, RiderMyOrdersActivity::class.java)
            startActivity(intent)
        }
        
        // Toggle status button
        binding.btnToggleStatus.setOnClickListener {
            val isOnline = binding.tvRiderStatus.text.contains("Online")
            if (isOnline) {
                binding.tvRiderStatus.text = "ðŸ”´ Offline"
                binding.btnToggleStatus.text = "Go Online"
            } else {
                binding.tvRiderStatus.text = "ðŸŸ¢ Online"
                binding.btnToggleStatus.text = "Go Offline"
            }
        }
        
        // Logout button
        binding.btnLogout.setOnClickListener {
            logout()
        }
    }
    
    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            loadDashboardData()
        }
    }
    
    private fun loadDashboardData() {
        binding.progressBarDashboard.visibility = View.VISIBLE
        binding.recyclerViewRecentOrders.visibility = View.GONE
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Load stats
                val earningsPair = DataManager.getRiderEarnings()
                val earnings = earningsPair.second // Get the earnings amount (Double)
                val availableOrders = DataManager.getAvailablePickupOrders()
                val activeDeliveries = DataManager.getMyActiveDeliveries()
                val recentOrders = DataManager.getRecentDeliveredOrders(limit = 5)
                
                withContext(Dispatchers.Main) {
                    // Update stats
                    updateStats(earnings, availableOrders.size, activeDeliveries.size)
                    
                    // Update ready for pickup orders
                    if (availableOrders.isNotEmpty()) {
                        binding.recyclerViewReadyPickup.visibility = View.VISIBLE
                        binding.tvNoReadyPickup.visibility = View.GONE
                        readyPickupAdapter.submitList(availableOrders)
                    } else {
                        binding.recyclerViewReadyPickup.visibility = View.GONE
                        binding.tvNoReadyPickup.visibility = View.VISIBLE
                    }
                    
                    // Update recent orders
                    if (recentOrders.isNotEmpty()) {
                        binding.progressBarDashboard.visibility = View.GONE
                        binding.recyclerViewRecentOrders.visibility = View.VISIBLE
                        recentOrdersAdapter.submitList(recentOrders.take(5)) // Show last 5 orders
                    } else {
                        binding.progressBarDashboard.visibility = View.GONE
                    }
                    
                    binding.swipeRefreshLayout.isRefreshing = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    android.util.Log.e("RiderDashboard", "Error loading dashboard data: ${e.message}", e)
                    binding.progressBarDashboard.visibility = View.GONE
                    binding.swipeRefreshLayout.isRefreshing = false
                    Toast.makeText(this@RiderDashboardActivity, "Error loading data: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun updateStats(earnings: Double, availableCount: Int, activeCount: Int) {
        // Update today's deliveries (using active count as proxy)
        binding.tvTodayDeliveries.text = activeCount.toString()
        
        // Update today's earnings
        binding.tvTodayEarnings.text = "₱${String.format("%.2f", earnings)}"
        
        // Update active orders count
        binding.tvActiveCount.text = if (activeCount > 0) {
            "$activeCount ${if (activeCount == 1) "order" else "orders"} in progress"
        } else {
            "No active orders"
        }
    }
    
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            com.example.hiddencapp.R.id.nav_dashboard -> {
                // Already on dashboard
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            }
            com.example.hiddencapp.R.id.nav_available_orders -> {
                val intent = Intent(this, RiderAvailableOrdersActivity::class.java)
                startActivity(intent)
            }
            com.example.hiddencapp.R.id.nav_my_orders -> {
                val intent = Intent(this, RiderMyOrdersActivity::class.java)
                startActivity(intent)
            }
            com.example.hiddencapp.R.id.nav_delivery_history -> {
                val intent = Intent(this, RiderHistoryActivity::class.java)
                startActivity(intent)
            }
            com.example.hiddencapp.R.id.nav_earnings -> {
                val intent = Intent(this, RiderEarningsActivity::class.java)
                startActivity(intent)
            }
            com.example.hiddencapp.R.id.nav_profile -> {
                val intent = Intent(this, ProfileActivity::class.java)
                startActivity(intent)
            }
            com.example.hiddencapp.R.id.nav_settings -> {
                val intent = Intent(this, RiderSettingsActivity::class.java)
                startActivity(intent)
            }
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }
    
    private fun showChangePasswordDialog() {
        try {
            val view = layoutInflater.inflate(com.example.hiddencapp.R.layout.dialog_change_password, null)
            val etCurrent = view.findViewById<android.widget.EditText>(com.example.hiddencapp.R.id.etCurrentPassword)
            val etNew = view.findViewById<android.widget.EditText>(com.example.hiddencapp.R.id.etNewPassword)
            val etConfirm = view.findViewById<android.widget.EditText>(com.example.hiddencapp.R.id.etConfirmPassword)
            val btnCancel = view.findViewById<android.widget.Button>(com.example.hiddencapp.R.id.btnCancel)
            val btnChange = view.findViewById<android.widget.Button>(com.example.hiddencapp.R.id.btnChange)

            val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(view)
                .setCancelable(false)
                .create()

            btnCancel.setOnClickListener { dialog.dismiss() }
            btnChange.setOnClickListener {
                val current = etCurrent.text?.toString()?.trim() ?: ""
                val newPass = etNew.text?.toString()?.trim() ?: ""
                val confirm = etConfirm.text?.toString()?.trim() ?: ""

                if (current.isEmpty()) {
                    etCurrent.error = "Enter current password"
                    return@setOnClickListener
                }
                if (newPass.length < 6) {
                    etNew.error = "Minimum 6 characters"
                    return@setOnClickListener
                }
                if (newPass != confirm) {
                    etConfirm.error = "Passwords do not match"
                    return@setOnClickListener
                }

                btnChange.isEnabled = false
                btnChange.text = "Changing..."

                // Re-authenticate and change password in Firebase Auth
                val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                val user = auth.currentUser
                val email = user?.email
                if (user == null || email.isNullOrEmpty()) {
                    Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show()
                    btnChange.isEnabled = true
                    btnChange.text = "Change"
                    return@setOnClickListener
                }

                val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, current)
                user.reauthenticate(credential)
                    .addOnSuccessListener {
                        user.updatePassword(newPass)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Password updated", Toast.LENGTH_SHORT).show()
                                dialog.dismiss()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Failed to update password: ${e.message}", Toast.LENGTH_LONG).show()
                                btnChange.isEnabled = true
                                btnChange.text = "Change"
                            }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Re-authentication failed: ${e.message}", Toast.LENGTH_LONG).show()
                        btnChange.isEnabled = true
                        btnChange.text = "Change"
                    }
            }

            dialog.show()
        } catch (e: Exception) {
            android.util.Log.e("RiderDashboard", "Error showing change password dialog: ${e.message}", e)
            Toast.makeText(this, "Unable to open change password dialog", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }
    
    private fun logout() {
        val uid = DataManager.getCurrentUserId()
        if (uid != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Sync cart before logout
                    DataManager.syncCartBeforeLogout(uid)
                    DataManager.onUserLogout()
                    
                    withContext(Dispatchers.Main) {
                        // Sign out from Firebase
                        com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                        
                        // Navigate to login
                        val intent = Intent(this@RiderDashboardActivity, SimpleLoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        android.util.Log.e("RiderDashboard", "Error during logout: ${e.message}", e)
                        Toast.makeText(this@RiderDashboardActivity, "Error during logout: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else {
            // No user logged in, just navigate to login
            val intent = Intent(this, SimpleLoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
    
    private var readyPickupListener: com.google.firebase.database.ValueEventListener? = null
    
    override fun onResume() {
        super.onResume()
        // Refresh data when returning to dashboard
        loadDashboardData()
        setupRealtimeListener()
    }
    
    override fun onPause() {
        super.onPause()
        removeRealtimeListener()
    }
    
    private fun setupRealtimeListener() {
        // Remove existing listener if any
        removeRealtimeListener()
        
        val database = com.example.hiddencapp.utils.FirebaseInitializer.getDatabase()
        val ordersRef = database.getReference("order")
        
        readyPickupListener = object : com.google.firebase.database.ValueEventListener {
            override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val readyOrders = mutableListOf<com.example.hiddencapp.ui.models.Order>()
                        
                        for (child in snapshot.children) {
                            try {
                                val data = child.value as? Map<*, *>
                                data?.let {
                                    val status = it["status"]?.toString()?.lowercase() ?: ""
                                    val riderId = it["riderId"]?.toString() ?: ""
                                    
                                    // Check for ready_for_pickup or ready status and no rider assigned
                                    if ((status == "ready_for_pickup" || status == "ready") && riderId.isEmpty()) {
                                        val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                                        // Use reflection or create a helper function to access parseOrderFromData
                                        // For now, create Order directly from data
                                        val orderId = child.key ?: ""
                                        val items = (it["items"] as? List<*>)?.mapNotNull { itemData ->
                                            val itemMap = itemData as? Map<*, *>
                                            itemMap?.let {
                                                com.example.hiddencapp.models.OrderItem(
                                                    menuItemId = it["menuItemId"]?.toString() ?: "",
                                                    menuItemName = it["menuItemName"]?.toString() ?: "",
                                                    quantity = (it["quantity"] as? Number)?.toInt() ?: 1,
                                                    price = (it["price"] as? Number)?.toDouble() ?: 0.0,
                                                    specialInstructions = it["specialInstructions"]?.toString() ?: ""
                                                )
                                            }
                                        } ?: emptyList()
                                        
                                        val firebaseOrder = com.example.hiddencapp.models.Order(
                                            id = orderId,
                                            customerId = it["customerId"]?.toString() ?: "",
                                            customerName = it["customerName"]?.toString() ?: "",
                                            items = items,
                                            totalAmount = (it["totalAmount"] as? Number)?.toDouble() ?: 0.0,
                                            status = status,
                                            orderType = it["orderType"]?.toString() ?: "dine_in",
                                            tableNumber = it["tableNumber"]?.toString() ?: "",
                                            deliveryAddress = it["deliveryAddress"]?.toString() ?: "",
                                            riderId = riderId,
                                            riderName = it["riderName"]?.toString() ?: "",
                                            deliveryPhotoUrl = it["deliveryPhotoUrl"]?.toString() ?: "",
                                            notes = it["notes"]?.toString() ?: "",
                                            createdAt = (it["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                                            updatedAt = (it["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                                        )
                                        val uiOrder = DataManager.convertFirebaseOrderToUIOrder(firebaseOrder)
                                        readyOrders.add(uiOrder)
                                    }
                                }
                            } catch (e: Exception) {
                                android.util.Log.e("RiderDashboard", "Error parsing order: ${e.message}", e)
                            }
                        }
                        
                        withContext(Dispatchers.Main) {
                            if (readyOrders.isNotEmpty()) {
                                binding.recyclerViewReadyPickup.visibility = View.VISIBLE
                                binding.tvNoReadyPickup.visibility = View.GONE
                                readyPickupAdapter.submitList(readyOrders)
                            } else {
                                binding.recyclerViewReadyPickup.visibility = View.GONE
                                binding.tvNoReadyPickup.visibility = View.VISIBLE
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("RiderDashboard", "Error in real-time listener: ${e.message}", e)
                    }
                }
            }
            
            override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                android.util.Log.e("RiderDashboard", "Real-time listener cancelled: ${error.message}")
            }
        }
        
        ordersRef.addValueEventListener(readyPickupListener!!)
        android.util.Log.d("RiderDashboard", "Real-time listener for ready pickup orders started")
    }
    
    private fun removeRealtimeListener() {
        readyPickupListener?.let {
            val database = com.example.hiddencapp.utils.FirebaseInitializer.getDatabase()
            val ordersRef = database.getReference("order")
            ordersRef.removeEventListener(it)
            readyPickupListener = null
            android.util.Log.d("RiderDashboard", "Real-time listener removed")
        }
    }
}
