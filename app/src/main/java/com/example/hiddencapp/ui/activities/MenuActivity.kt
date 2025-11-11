package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ActivityMenuBinding
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.ui.adapters.CategoryAdapter
import com.example.hiddencapp.ui.adapters.MenuItemAdapter
import com.example.hiddencapp.ui.models.Category
import com.example.hiddencapp.ui.models.MenuItem

class MenuActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMenuBinding
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var menuItemAdapter: MenuItemAdapter
    private var selectedCategory = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupRecyclerViews()
        loadMenuData()
        updateCartBadge()
    }

    override fun onResume() {
        super.onResume()
        updateCartBadge()
    }

    private fun setupUI() {
        // Navigation bar clicks
        binding.navHome.setOnClickListener {
            finish() // Go back to home
        }

        binding.navMenu.setOnClickListener {
            Toast.makeText(this, "You're already on Menu!", Toast.LENGTH_SHORT).show()
        }

        binding.navCart.setOnClickListener {
            val intent = Intent(this@MenuActivity, CartActivity::class.java)
            startActivity(intent)
        }

        binding.navOrders.setOnClickListener {
            val intent = Intent(this@MenuActivity, OrdersActivity::class.java)
            startActivity(intent)
        }

        binding.navProfile.setOnClickListener {
            val intent = Intent(this@MenuActivity, ProfileActivity::class.java)
            startActivity(intent)
        }

        // Search bar click
        binding.cardSearch.setOnClickListener {
            Toast.makeText(this, "Search feature coming soon!", Toast.LENGTH_SHORT).show()
            // TODO: Navigate to SearchActivity
        }

        // Cart button click
        binding.btnCart.setOnClickListener {
            val intent = Intent(this@MenuActivity, CartActivity::class.java)
            startActivity(intent)
        }
    }

    private fun setupRecyclerViews() {
        // Categories RecyclerView
        categoryAdapter = CategoryAdapter { category ->
            selectedCategory = category.name
            categoryAdapter.setSelectedCategory(category.name)
            filterMenuItems(category.name)
        }
        
        binding.rvCategories.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvCategories.adapter = categoryAdapter

        // Menu Items RecyclerView
        menuItemAdapter = MenuItemAdapter(
            onAddToCartClick = { menuItem ->
                val cartItems = DataManager.getCartItems()
                val existingItem = cartItems.find { it.name == menuItem.name }
                
                if (existingItem != null) {
                    // Item already in cart
                    if (existingItem.quantity >= 2) {
                        Toast.makeText(this, "Maximum 2 items per product!", Toast.LENGTH_SHORT).show()
                    } else {
                        DataManager.addToCart(menuItem, 1)
                        Toast.makeText(this, "Added ${menuItem.name} to cart!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    // New item
                    if (cartItems.size >= 2) {
                        Toast.makeText(this, "Cart is full! Maximum 2 different items allowed.", Toast.LENGTH_SHORT).show()
                    } else {
                        DataManager.addToCart(menuItem, 1)
                        Toast.makeText(this, "Added ${menuItem.name} to cart!", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            cartButtonView = binding.navCart,
            onCartUpdated = {
                updateCartBadge()
            },
            onBuyNowClick = { menuItem ->
                // Clear cart and add single item for immediate purchase
                DataManager.clearCart()
                DataManager.addToCart(menuItem, 1)
                
                // Navigate directly to checkout page
                val intent = Intent(this@MenuActivity, CheckoutActivity::class.java)
                intent.putExtra("buy_now", true)
                intent.putExtra("item_name", menuItem.name)
                startActivity(intent)
                Toast.makeText(this, "Proceeding to checkout for ${menuItem.name}!", Toast.LENGTH_SHORT).show()
            }
        )
        
        binding.rvMenuItems.layoutManager = LinearLayoutManager(this)
        binding.rvMenuItems.adapter = menuItemAdapter
    }

    private fun loadMenuData() {
        // Load categories
        val categories = listOf(
            Category("All", R.drawable.ic_menu),
            Category("Fast Food", R.drawable.ic_fast_food),
            Category("Pizza", R.drawable.ic_pizza),
            Category("Asian", R.drawable.ic_asian),
            Category("Desserts", R.drawable.ic_dessert),
            Category("Beverages", R.drawable.ic_beverage)
        )
        categoryAdapter.submitList(categories)

        // Load menu items from DataManager
        val menuItems = DataManager.getMenuItems()
        menuItemAdapter.submitList(menuItems)
    }

    private fun filterMenuItems(category: String) {
        val filteredItems = DataManager.getMenuItemsByCategory(category)
        menuItemAdapter.submitList(filteredItems)
    }

    private fun updateCartBadge() {
        val cartItemCount = DataManager.getCartItemCount()
        binding.tvNavCartBadge.visibility = android.view.View.VISIBLE
        binding.tvNavCartBadge.text = cartItemCount.toString()
    }
}
