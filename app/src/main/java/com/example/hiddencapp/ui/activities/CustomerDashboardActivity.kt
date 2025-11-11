package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.hiddencapp.databinding.ActivityCustomerDashboardBinding
import com.example.hiddencapp.utils.FirebaseDatabaseHelper
import com.example.hiddencapp.ui.adapters.PromoAdapter
import com.example.hiddencapp.models.Promo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

class CustomerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerDashboardBinding
    private var firebaseHelper: FirebaseDatabaseHelper? = null
    private lateinit var promoAdapter: PromoAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupRecyclerView()
        setupSwipeRefresh()
        
        // Load cart and orders from Firebase for current user
        loadUserCart()
        loadUserOrders()
        
        // Try to initialize Firebase and load promos
        initializeFirebaseAndLoadPromos()
    }
    
    private fun loadUserCart() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val success = com.example.hiddencapp.data.managers.DataManager.loadCartFromFirebase()
                withContext(Dispatchers.Main) {
                    if (success) {
                        android.util.Log.d("CustomerDashboard", "Cart loaded from Firebase successfully")
                    } else {
                        android.util.Log.w("CustomerDashboard", "Failed to load cart from Firebase")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("CustomerDashboard", "Error loading cart: ${e.message}", e)
            }
        }
    }
    
    private fun loadUserOrders() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val success = com.example.hiddencapp.data.managers.DataManager.loadOrdersFromFirebase()
                withContext(Dispatchers.Main) {
                    if (success) {
                        android.util.Log.d("CustomerDashboard", "Orders loaded from Firebase successfully")
                    } else {
                        android.util.Log.w("CustomerDashboard", "Failed to load orders from Firebase")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("CustomerDashboard", "Error loading orders: ${e.message}", e)
            }
        }
    }
    
    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            // Refresh data when user pulls down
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
        CoroutineScope(Dispatchers.Main).launch {
            try {
                android.util.Log.d("CustomerDashboard", "Refreshing data...")
                
                // Ensure Firebase is initialized
                withContext(Dispatchers.IO) {
                    try {
                        com.example.hiddencapp.utils.FirebaseInitializer.initializeFirebase(this@CustomerDashboardActivity)
                        firebaseHelper = FirebaseDatabaseHelper()
                    } catch (e: Exception) {
                        android.util.Log.w("CustomerDashboard", "Firebase initialization during refresh: ${e.message}")
                    }
                }
                
                // Reload promos
                loadPromosAndDiscounts()
                
                // Reload cart and orders from Firebase
                loadUserCart()
                loadUserOrders()
                
                // Wait a bit to ensure data is loaded
                delay(1500)
                
                // Stop refreshing
                binding.swipeRefreshLayout.isRefreshing = false
                
                // Show success message
                Toast.makeText(
                    this@CustomerDashboardActivity,
                    "Data refreshed successfully",
                    Toast.LENGTH_SHORT
                ).show()
                
            } catch (e: Exception) {
                android.util.Log.e("CustomerDashboard", "Error refreshing data: ${e.message}", e)
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(
                    this@CustomerDashboardActivity,
                    "Failed to refresh data",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun setupUI() {
        // Navigation bar clicks
        binding.navHome.setOnClickListener {
            // Already on home
        }

        binding.navMenu.setOnClickListener {
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
        }

        binding.navCart.setOnClickListener {
            val intent = Intent(this, CartActivity::class.java)
            startActivity(intent)
        }

        binding.navOrders.setOnClickListener {
            val intent = Intent(this, OrdersActivity::class.java)
            startActivity(intent)
        }

        binding.navProfile.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java)
            startActivity(intent)
        }

        // Order Now button
        binding.btnOrderNow.setOnClickListener {
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
        }
    }

    private fun setupRecyclerView() {
        promoAdapter = PromoAdapter(this)
        binding.rvPromos.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvPromos.adapter = promoAdapter
    }
    
    private fun initializeFirebaseAndLoadPromos() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                android.util.Log.d("CustomerDashboard", "Attempting to initialize Firebase...")
                
                // Try to initialize Firebase
                withContext(Dispatchers.IO) {
                    try {
                        com.example.hiddencapp.utils.FirebaseInitializer.initializeFirebase(this@CustomerDashboardActivity)
                        android.util.Log.d("CustomerDashboard", "Firebase initialized successfully")
                    } catch (e: Exception) {
                        android.util.Log.w("CustomerDashboard", "Firebase initialization failed, but continuing: ${e.message}")
                        // Don't throw - continue anyway
                    }
                }
                
                // Create Firebase helper
                try {
                    firebaseHelper = FirebaseDatabaseHelper()
                    android.util.Log.d("CustomerDashboard", "FirebaseDatabaseHelper created successfully")
                } catch (e: Exception) {
                    android.util.Log.e("CustomerDashboard", "Failed to create FirebaseDatabaseHelper: ${e.message}", e)
                    binding.tvPromos.visibility = android.view.View.VISIBLE
                    binding.rvPromos.visibility = android.view.View.GONE
                    return@launch
                }
                
                // Load promos
                loadPromosAndDiscounts()
                
            } catch (e: Exception) {
                android.util.Log.e("CustomerDashboard", "Error in initializeFirebaseAndLoadPromos: ${e.message}", e)
                e.printStackTrace()
                binding.tvPromos.visibility = android.view.View.VISIBLE
                binding.rvPromos.visibility = android.view.View.GONE
            }
        }
    }

    private fun loadPromosAndDiscounts() {
        // Always show promo section title
        binding.tvPromos.visibility = android.view.View.VISIBLE
        
        if (firebaseHelper == null) {
            android.util.Log.w("CustomerDashboard", "FirebaseHelper is null, skipping promo load")
            binding.rvPromos.visibility = android.view.View.GONE
            return
        }
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                // Show loading indicator
                binding.progressBarPromos.visibility = android.view.View.VISIBLE
                binding.rvPromos.visibility = android.view.View.GONE
                
                android.util.Log.d("CustomerDashboard", "Starting to load promos...")
                val promos = withContext(Dispatchers.IO) {
                    firebaseHelper?.getPromos() ?: emptyList()
                }
                
                android.util.Log.d("CustomerDashboard", "Loaded ${promos.size} promos from Firebase")
                
                // Log each promo for debugging
                promos.forEach { promo ->
                    android.util.Log.d("CustomerDashboard", "Promo: ${promo.name}, type: ${promo.promo_type}, status: ${promo.status}")
                }
                
                // Hide loading indicator
                binding.progressBarPromos.visibility = android.view.View.GONE
                
                // Note: getPromos() already filters for active promos, but we can filter again if needed
                promoAdapter.submitList(promos)
                
                if (promos.isEmpty()) {
                    android.util.Log.w("CustomerDashboard", "No promos to display - list is empty")
                    // Show title but hide RecyclerView if no promos
                    binding.rvPromos.visibility = android.view.View.GONE
                } else {
                    android.util.Log.d("CustomerDashboard", "Displaying ${promos.size} promos in RecyclerView")
                    // Show both title and RecyclerView if there are promos
                    binding.rvPromos.visibility = android.view.View.VISIBLE
                }
            } catch (e: Exception) {
                android.util.Log.e("CustomerDashboard", "Error loading promos: ${e.message}", e)
                e.printStackTrace()
                // Hide loading indicator on error
                binding.progressBarPromos.visibility = android.view.View.GONE
                // Show title but hide RecyclerView on error
                binding.rvPromos.visibility = android.view.View.GONE
            }
        }
    }
}















