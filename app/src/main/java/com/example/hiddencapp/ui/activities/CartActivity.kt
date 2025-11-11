package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ActivityCartBinding
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.ui.adapters.CartItemAdapter
import com.example.hiddencapp.ui.models.CartItem
import java.text.DecimalFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class CartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCartBinding
    private lateinit var cartItemAdapter: CartItemAdapter
    private val decimalFormat = DecimalFormat("#,##0.00")
    private var defaultDeliveryFee = 50.0
    private var freeDeliveryThreshold = 200.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupRecyclerView()
        setupSwipeRefresh()
        loadUserCart()
        loadCartData()
        // Initial update with default values
        updateCartSummary()
        updateCartBadge()
        // Load delivery settings from Firebase (will update cart summary when loaded)
        loadDeliverySettings()
    }
    
    override fun onResume() {
        super.onResume()
        loadUserCart()
        loadCartData()
        updateCartBadge()
        // Refresh delivery settings in case they were updated in admin panel
        loadDeliverySettings()
    }
    
    private fun loadUserCart() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val success = com.example.hiddencapp.data.managers.DataManager.loadCartFromFirebase()
                withContext(Dispatchers.Main) {
                    if (success) {
                        android.util.Log.d("CartActivity", "Cart loaded from Firebase successfully")
                    } else {
                        android.util.Log.w("CartActivity", "Cart loading from Firebase failed, using local cart")
                    }
                    loadCartData() // Reload UI after cart is loaded (from Firebase or local)
                }
            } catch (e: Exception) {
                android.util.Log.e("CartActivity", "Error loading cart from Firebase: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    // Still load local cart data even if Firebase fails
                    loadCartData()
                }
            }
        }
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
        // Force refresh cart data and UI
        CoroutineScope(Dispatchers.Main).launch {
            try {
                android.util.Log.d("CartActivity", "Refreshing cart data...")
                
                // Show loading indicator
                binding.progressBarCart.visibility = android.view.View.VISIBLE
                
                // Reload delivery settings from Firebase
                withContext(Dispatchers.IO) {
                    try {
                        val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                        val (fee, threshold) = firebaseHelper.getDeliverySettings()
                        defaultDeliveryFee = fee
                        freeDeliveryThreshold = threshold
                        android.util.Log.d("CartActivity", "Delivery settings refreshed: fee=$fee, threshold=$threshold")
                    } catch (e: Exception) {
                        android.util.Log.e("CartActivity", "Error refreshing delivery settings: ${e.message}", e)
                    }
                }
                
                // Reload cart data
                loadCartData()
                
                // Reload delivery settings to get latest from Firebase
                withContext(Dispatchers.IO) {
                    try {
                        val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                        val (fee, threshold) = firebaseHelper.getDeliverySettings()
                        defaultDeliveryFee = fee
                        freeDeliveryThreshold = threshold
                        android.util.Log.d("CartActivity", "Delivery settings refreshed: fee=$fee, threshold=$threshold")
                    } catch (e: Exception) {
                        android.util.Log.e("CartActivity", "Error refreshing delivery settings: ${e.message}", e)
                    }
                }
                
                // Update cart summary with latest delivery fee
                updateCartSummary()
                updateCartBadge()
                
                // Wait a bit to ensure UI is updated
                delay(500)
                
                // Hide loading indicator
                binding.progressBarCart.visibility = android.view.View.GONE
                
                // Stop refreshing
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(this@CartActivity, "Cart refreshed successfully", Toast.LENGTH_SHORT).show()
                
            } catch (e: Exception) {
                android.util.Log.e("CartActivity", "Error refreshing cart: ${e.message}", e)
                binding.progressBarCart.visibility = android.view.View.GONE
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(this@CartActivity, "Failed to refresh cart", Toast.LENGTH_SHORT).show()
            }
        }
    }


    private fun setupUI() {
        // Navigation bar clicks
        binding.navHome.setOnClickListener {
            finish() // Go back to home
        }

        binding.navMenu.setOnClickListener {
            val intent = Intent(this@CartActivity, MenuActivity::class.java)
            startActivity(intent)
        }

        binding.navCart.setOnClickListener {
            Toast.makeText(this, "You're already on Cart!", Toast.LENGTH_SHORT).show()
        }

        binding.navOrders.setOnClickListener {
            val intent = Intent(this@CartActivity, OrdersActivity::class.java)
            startActivity(intent)
        }

        binding.navProfile.setOnClickListener {
            val intent = Intent(this@CartActivity, ProfileActivity::class.java)
            startActivity(intent)
        }

        // Checkout button click
        binding.btnCheckout.setOnClickListener {
            val cartItems = DataManager.getCartItems()
            if (cartItems.isNotEmpty()) {
                val intent = Intent(this@CartActivity, CheckoutActivity::class.java)
                startActivity(intent)
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            } else {
                Toast.makeText(this, "Your cart is empty!", Toast.LENGTH_SHORT).show()
            }
        }

            // Clear cart button click
            binding.btnClearCart.setOnClickListener {
                val cartItems = DataManager.getCartItems()
                if (cartItems.isNotEmpty()) {
                    DataManager.clearCart()
                    loadCartData() // Reload cart data to update adapter
                    updateCartSummary()
                    updateCartBadge() // Update cart badge when cart is cleared
                    Toast.makeText(this, "Cart cleared!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Cart is already empty!", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun setupRecyclerView() {
        cartItemAdapter = CartItemAdapter(
            onQuantityChanged = { cartItem, newQuantity ->
                if (newQuantity <= 0) {
                    // Remove item if quantity becomes 0
                    DataManager.removeFromCart(cartItem)
                    Toast.makeText(this, "${cartItem.name} removed from cart", Toast.LENGTH_SHORT).show()
                } else {
                    DataManager.updateCartItemQuantity(cartItem, newQuantity)
                }
                loadCartData() // Reload cart data to update adapter
                updateCartSummary()
                updateCartBadge() // Update cart badge when quantity changes
            },
            onRemoveItem = { cartItem ->
                DataManager.removeFromCart(cartItem)
                loadCartData() // Reload cart data to update adapter
                updateCartSummary()
                updateCartBadge() // Update cart badge when item is removed
                Toast.makeText(this, "${cartItem.name} removed from cart", Toast.LENGTH_SHORT).show()
            }
        )
        
        binding.rvCartItems.layoutManager = LinearLayoutManager(this)
        binding.rvCartItems.adapter = cartItemAdapter
    }

    private fun loadCartData() {
        val cartItems = DataManager.getCartItems()
        cartItemAdapter.submitList(cartItems)
    }

    private fun loadDeliverySettings() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("CartActivity", "Starting to load delivery settings from Firebase...")
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                val (fee, threshold) = firebaseHelper.getDeliverySettings()
                
                android.util.Log.d("CartActivity", "Received delivery settings: fee=$fee, threshold=$threshold")
                android.util.Log.d("CartActivity", "Previous values: defaultDeliveryFee=$defaultDeliveryFee, freeDeliveryThreshold=$freeDeliveryThreshold")
                
                defaultDeliveryFee = fee
                freeDeliveryThreshold = threshold
                
                android.util.Log.d("CartActivity", "Updated delivery settings: defaultDeliveryFee=$defaultDeliveryFee, freeDeliveryThreshold=$freeDeliveryThreshold")
                
                // Update UI on main thread
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    android.util.Log.d("CartActivity", "Updating cart summary with new delivery fee: $defaultDeliveryFee")
                    updateCartSummary()
                }
            } catch (e: Exception) {
                android.util.Log.e("CartActivity", "Error loading delivery settings: ${e.message}", e)
                e.printStackTrace()
                // Use default values on error
            }
        }
    }
    
    private fun updateCartSummary() {
        val cartItems = DataManager.getCartItems()
        val totalItems = DataManager.getCartItemCount()
        val subtotal = DataManager.getCartTotal()
        
        android.util.Log.d("CartActivity", "updateCartSummary() called")
        android.util.Log.d("CartActivity", "Current values: defaultDeliveryFee=$defaultDeliveryFee, freeDeliveryThreshold=$freeDeliveryThreshold, subtotal=$subtotal")
        
        val deliveryFee = if (subtotal >= freeDeliveryThreshold) 0.0 else defaultDeliveryFee
        val total = subtotal + deliveryFee
        
        android.util.Log.d("CartActivity", "Calculated deliveryFee=$deliveryFee, total=$total")

        binding.apply {
            // Update item count with better formatting
            tvItemCount.text = if (totalItems == 1) "1 item" else "$totalItems items"
            
            // Update prices with better formatting
            tvSubtotal.text = "₱${decimalFormat.format(subtotal)}"
            tvDeliveryFee.text = if (deliveryFee > 0) "₱${decimalFormat.format(deliveryFee)}" else "FREE"
            tvTotal.text = "₱${decimalFormat.format(total)}"
            
            // Enable/disable buttons with visual feedback
            btnCheckout.isEnabled = cartItems.isNotEmpty()
            btnClearCart.isEnabled = cartItems.isNotEmpty()
            
            // Update button appearance based on state
            if (cartItems.isNotEmpty()) {
                btnCheckout.alpha = 1f
                btnClearCart.alpha = 1f
            } else {
                btnCheckout.alpha = 0.6f
                btnClearCart.alpha = 0.6f
            }
        }
    }

    private fun updateCartBadge() {
        val cartItemCount = DataManager.getCartItemCount()
        binding.tvNavCartBadge.visibility = android.view.View.VISIBLE
        binding.tvNavCartBadge.text = cartItemCount.toString()
    }
}
