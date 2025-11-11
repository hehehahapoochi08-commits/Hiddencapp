package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.content.ClipData
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import android.graphics.Canvas
import com.example.hiddencapp.R
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.databinding.ActivityCheckoutBinding
import com.example.hiddencapp.databinding.DialogAddAddressBinding
import com.example.hiddencapp.databinding.DialogGcashPaymentBinding
import com.example.hiddencapp.databinding.ItemSavedAddressBinding
import com.example.hiddencapp.utils.AddressDataHelper
import com.example.hiddencapp.utils.FirebaseDatabaseHelper
import com.bumptech.glide.Glide
import java.text.DecimalFormat
import android.view.View
import android.view.ViewGroup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding
    private val decimalFormat = DecimalFormat("#,##0.00")
    private var defaultDeliveryFee = 50.0
    private var freeDeliveryThreshold = 200.0
    private var selectedSavedAddress: DataManager.DeliveryAddress? = null
    private var receiptImageUri: Uri? = null
    private var gcashPaymentDialog: AlertDialog? = null
    private var gcashPaymentDialogBinding: DialogGcashPaymentBinding? = null
    private var buyNowMenuItem: com.example.hiddencapp.ui.models.MenuItem? = null // Store Buy Now menu item to avoid re-fetching
    private var checkoutCartItemAdapter: com.example.hiddencapp.ui.adapters.CheckoutCartItemAdapter? = null
    
    // Barangays by Municipality data (using shared helper)
    private val barangaysByArea = AddressDataHelper.barangaysByArea
    
    companion object {
        private const val REQUEST_IMAGE_PICK = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupMunicipalityDropdown()
        setupBarangayDropdown()
        setupSwipeRefresh()
        
        // Load delivery settings first, then load checkout data
        loadDeliverySettings {
            // After delivery settings are loaded, load checkout data
            try {
                loadCheckoutData()
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error loading checkout data: ${e.message}", e)
                Toast.makeText(this@CheckoutActivity, "Error loading checkout data. Please try again.", Toast.LENGTH_SHORT).show()
            }
        }
        
        // Load addresses and setup address selection for both regular checkout and buy now
        loadDeliveryAddresses {
            // After addresses are loaded, setup address selection
            try {
                setupAddressSelection()
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error in setupAddressSelection: ${e.message}", e)
                e.printStackTrace()
                // Continue even if address selection setup fails - default to manual entry
                try {
                    binding.rbEnterNewAddress.isChecked = true
                    binding.rbUseSavedAddress.isChecked = false
                    handleEnterNewAddressSelection()
                } catch (e2: Exception) {
                    android.util.Log.e("CheckoutActivity", "Error in fallback address setup: ${e2.message}", e2)
                }
            }
        }
        
        updateCartBadge()
    } catch (e: Exception) {
            android.util.Log.e("CheckoutActivity", "Error in onCreate: ${e.message}", e)
            e.printStackTrace()
            Toast.makeText(this, "Error initializing checkout. Please try again.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        updateCartBadge()
        // Refresh delivery settings in case they were updated in admin panel
        loadDeliverySettings {
            // Refresh checkout data with updated delivery settings
            loadCheckoutData()
        }
        // Load delivery addresses from Firebase if user is logged in
        loadDeliveryAddresses {
            // Refresh saved addresses after loading
            try {
                refreshAddressSelection()
                // Update address selection display if "Use Saved Address" is selected
                if (binding.rbUseSavedAddress.isChecked) {
                    handleUseSavedAddressSelection()
                }
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error in onResume address refresh: ${e.message}", e)
            }
        }
    }
    
    private fun loadDeliveryAddresses(onComplete: (() -> Unit)? = null) {
        val uid = DataManager.getCurrentUserId()
        val user = DataManager.getCurrentUser()
        if (uid != null && user != null && user.id > 0) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Sync from both Firebase and MySQL
                    DataManager.syncDeliveryAddressesFromBothSources(uid, user.id)
                    android.util.Log.d("CheckoutActivity", "Loaded ${DataManager.getDeliveryAddresses().size} delivery addresses from both sources")
                    withContext(Dispatchers.Main) {
                        // Refresh address selection after loading
                        refreshAddressSelection()
                        onComplete?.invoke()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("CheckoutActivity", "Error loading delivery addresses: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        onComplete?.invoke()
                    }
                }
            }
        } else if (uid != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Fallback to Firebase only
                    DataManager.loadDeliveryAddressesFromFirebase(uid)
                    android.util.Log.d("CheckoutActivity", "Loaded ${DataManager.getDeliveryAddresses().size} delivery addresses from Firebase")
                    withContext(Dispatchers.Main) {
                        // Refresh address selection after loading
                        refreshAddressSelection()
                        onComplete?.invoke()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("CheckoutActivity", "Error loading delivery addresses: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        onComplete?.invoke()
                    }
                }
            }
        } else {
            // No user logged in - call onComplete immediately
            onComplete?.invoke()
        }
    }

    private fun setupUI() {
        // Navigation bar clicks
        binding.navHome.setOnClickListener {
            finish() // Go back to home
        }

        binding.navMenu.setOnClickListener {
            val intent = Intent(this@CheckoutActivity, MenuActivity::class.java)
            startActivity(intent)
        }

        binding.navCart.setOnClickListener {
            val intent = Intent(this@CheckoutActivity, CartActivity::class.java)
            startActivity(intent)
        }

        binding.navOrders.setOnClickListener {
            val intent = Intent(this@CheckoutActivity, OrdersActivity::class.java)
            startActivity(intent)
        }

        binding.navProfile.setOnClickListener {
            val intent = Intent(this@CheckoutActivity, ProfileActivity::class.java)
            startActivity(intent)
        }

        // Setup place order button
        setupPlaceOrderButton()
        
        // Setup payment method selection
        setupPaymentMethodSelection()
    }
    
    private fun setupAddressSelection() {
        try {
            val savedAddresses = DataManager.getDeliveryAddresses()
            android.util.Log.d("CheckoutActivity", "setupAddressSelection: Found ${savedAddresses.size} saved addresses")
            
            // Make sure radio buttons are enabled and clickable
            binding.rbUseSavedAddress.isEnabled = true
            binding.rbUseSavedAddress.isClickable = true
            binding.rbEnterNewAddress.isEnabled = true
            binding.rbEnterNewAddress.isClickable = true
            
            // Clear any existing listener first
            binding.rgAddressOption.setOnCheckedChangeListener(null)
            
            // Set initial state based on saved addresses (before setting listener)
            if (savedAddresses.isNotEmpty()) {
                // User has saved addresses - default to "Use Saved Address"
                android.util.Log.d("CheckoutActivity", "Setting initial state to 'Use Saved Address'")
                binding.rbUseSavedAddress.isChecked = true
                binding.rbEnterNewAddress.isChecked = false
                // Manually set visibility and select address
                handleUseSavedAddressSelection()
            } else {
                // No saved addresses - default to "Enter New Address"
                android.util.Log.d("CheckoutActivity", "Setting initial state to 'Enter New Address'")
                binding.rbEnterNewAddress.isChecked = true
                binding.rbUseSavedAddress.isChecked = false
                // Manually set visibility
                handleEnterNewAddressSelection()
            }
            
            // NOW setup the listener (after initial state is set)
            binding.rgAddressOption.setOnCheckedChangeListener { _, checkedId ->
                android.util.Log.d("CheckoutActivity", "RadioGroup checked changed to: $checkedId")
                when (checkedId) {
                    binding.rbUseSavedAddress.id -> {
                        // User selected "Use Saved Address"
                        android.util.Log.d("CheckoutActivity", "Use Saved Address selected")
                        // Reload addresses to ensure we have the latest data
                        loadDeliveryAddresses {
                            // After addresses are reloaded, show them
                            handleUseSavedAddressSelection()
                        }
                    }
                    binding.rbEnterNewAddress.id -> {
                        // User selected "Enter New Address"
                        android.util.Log.d("CheckoutActivity", "Enter New Address selected")
                        handleEnterNewAddressSelection()
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("CheckoutActivity", "Error in setupAddressSelection: ${e.message}", e)
            e.printStackTrace()
            // Default to manual address entry on error
            binding.rbEnterNewAddress.isChecked = true
            binding.rbUseSavedAddress.isChecked = false
            binding.layoutManualAddress.visibility = android.view.View.VISIBLE
            binding.cardSavedAddress.visibility = android.view.View.GONE
            
            // Still setup listener even on error
            binding.rgAddressOption.setOnCheckedChangeListener { _, checkedId ->
                when (checkedId) {
                    binding.rbUseSavedAddress.id -> {
                        // Reload addresses when user selects "Use Saved Address"
                        loadDeliveryAddresses {
                            handleUseSavedAddressSelection()
                        }
                    }
                    binding.rbEnterNewAddress.id -> handleEnterNewAddressSelection()
                }
            }
        }
        
        // Setup buttons and click listeners for saved address section
        binding.btnAddNewAddress.setOnClickListener {
            showAddAddressDialog {
                // After adding, refresh the address list
                if (binding.rbUseSavedAddress.isChecked) {
                    handleUseSavedAddressSelection()
                }
            }
        }
    }
    
    private inner class CheckoutAddressAdapter(
        private val addresses: List<DataManager.DeliveryAddress>,
        private val selectedAddress: DataManager.DeliveryAddress?,
        private val onAddressSelected: (DataManager.DeliveryAddress) -> Unit
    ) : RecyclerView.Adapter<CheckoutAddressAdapter.AddressViewHolder>() {
        
        private var onDeleteClickListener: ((DataManager.DeliveryAddress) -> Unit)? = null
        val swipedPositions = mutableSetOf<Int>() // Track which positions are swiped (accessible from outer class)
        
        fun setOnDeleteClickListener(listener: (DataManager.DeliveryAddress) -> Unit) {
            onDeleteClickListener = listener
        }
        
        fun resetSwipePosition(position: Int) {
            if (swipedPositions.remove(position)) {
                notifyItemChanged(position)
            }
        }
        
        fun isPositionSwiped(position: Int): Boolean {
            return swipedPositions.contains(position)
        }
        
        fun clearAllSwipedPositions() {
            swipedPositions.clear()
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AddressViewHolder {
            val binding = com.example.hiddencapp.databinding.ItemSavedAddressBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return AddressViewHolder(binding)
        }
        
        override fun onBindViewHolder(holder: AddressViewHolder, position: Int) {
            val address = addresses[position]
            val isSelected = selectedAddress?.id == address.id
            val isSwiped = swipedPositions.contains(position)
            holder.bind(address, isSelected, isSwiped)
        }
        
        override fun getItemCount() = addresses.size
        
        inner class AddressViewHolder(
            private val binding: com.example.hiddencapp.databinding.ItemSavedAddressBinding
        ) : RecyclerView.ViewHolder(binding.root) {
            
            fun bind(address: DataManager.DeliveryAddress, isSelected: Boolean, isSwiped: Boolean = false) {
                val context = binding.root.context
                
                // Set address label (without "Default" text since we have a badge)
                binding.tvAddressLabel.text = address.label
                
                // Set address details
                binding.tvAddressDetails.text = address.getFullAddress()
                
                // Show/hide default badge
                binding.tvDefaultBadge.visibility = if (address.isDefault) View.VISIBLE else View.GONE
                
                // Show/hide selected checkmark
                binding.ivSelectedCheck.visibility = if (isSelected) View.VISIBLE else View.GONE
                
                // Set icon based on label type
                val iconRes = when {
                    address.label.equals("Home", ignoreCase = true) -> R.drawable.ic_home
                    address.label.equals("Office", ignoreCase = true) -> R.drawable.ic_location
                    else -> R.drawable.ic_location
                }
                binding.ivAddressIcon.setImageResource(iconRes)
                
                // Set icon color - subtle colors
                val iconColor = when {
                    address.label.equals("Home", ignoreCase = true) -> ContextCompat.getColor(context, R.color.primary)
                    address.label.equals("Office", ignoreCase = true) -> ContextCompat.getColor(context, android.R.color.holo_blue_dark)
                    else -> ContextCompat.getColor(context, R.color.text_secondary)
                }
                binding.ivAddressIcon.setColorFilter(iconColor)
                
                // Highlight selected address - cleaner visual feedback
                val container = binding.root.findViewById<View>(R.id.containerAddress) ?: binding.root
                val deleteButton = binding.root.findViewById<View>(R.id.layoutDeleteButton)
                val deleteButtonWidth = 80f // Delete button width in dp (convert to pixels if needed)
                
                // Handle swiped state
                if (isSwiped) {
                    // Keep delete button visible and card swiped
                    container.translationX = -deleteButtonWidth * resources.displayMetrics.density
                    deleteButton.visibility = View.VISIBLE
                    deleteButton.alpha = 1.0f
                } else {
                    // Normal state
                    container.translationX = 0f
                    deleteButton.visibility = View.GONE
                    deleteButton.alpha = 0f
                }
                
                if (isSelected) {
                    // Selected address - subtle green background and border
                    container.setBackgroundResource(R.drawable.bg_selected_address)
                    container.alpha = 1.0f
                    
                    // Label in primary color
                    binding.tvAddressLabel.setTextColor(ContextCompat.getColor(context, R.color.primary))
                    binding.tvAddressLabel.textSize = 16f
                } else {
                    // Unselected address - clean white background
                    container.setBackgroundResource(R.drawable.bg_unselected_address)
                    container.alpha = 1.0f
                    
                    // Normal label color
                    binding.tvAddressLabel.setTextColor(ContextCompat.getColor(context, android.R.color.black))
                    binding.tvAddressLabel.textSize = 16f
                }
                
                // Address content click - always select address (even when swiped)
                val addressContent = binding.root.findViewById<View>(R.id.layoutAddressContent)
                addressContent?.setOnClickListener {
                    // Always allow address selection, even when swiped
                    onAddressSelected(address)
                    // Also reset swipe if it was swiped (optional - user might want to keep it swiped)
                    val adapter = this@CheckoutAddressAdapter
                    val position = adapterPosition
                    if (isSwiped) {
                        adapter.resetSwipePosition(position)
                    }
                }
                
                // Setup delete button click - this is the only way to delete
                val btnDelete = binding.root.findViewById<View>(R.id.btnDelete)
                btnDelete?.setOnClickListener {
                    val adapter = this@CheckoutAddressAdapter
                    adapter.onDeleteClickListener?.invoke(address)
                }
            }
        }
    }
    
    private fun setupSwipeRefresh() {
        binding.swipeRefreshAddresses.setOnRefreshListener {
            refreshAddresses()
        }
        
        // Configure refresh colors
        binding.swipeRefreshAddresses.setColorSchemeResources(
            android.R.color.holo_blue_bright,
            android.R.color.holo_green_light,
            android.R.color.holo_orange_light,
            android.R.color.holo_red_light
        )
    }
    
    private fun refreshAddresses() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val uid = DataManager.getCurrentUserId()
                val user = DataManager.getCurrentUser()
                
                if (uid != null && user != null && user.id > 0) {
                    // Sync from both Firebase and MySQL
                    DataManager.syncDeliveryAddressesFromBothSources(uid, user.id)
                } else if (uid != null) {
                    // Fallback to Firebase only
                    DataManager.loadDeliveryAddressesFromFirebase(uid)
                }
                
                withContext(Dispatchers.Main) {
                    // Refresh the address list
                    if (binding.rbUseSavedAddress.isChecked) {
                        handleUseSavedAddressSelection()
                    }
                    binding.swipeRefreshAddresses.isRefreshing = false
                    Toast.makeText(this@CheckoutActivity, "Addresses refreshed", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error refreshing addresses: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    binding.swipeRefreshAddresses.isRefreshing = false
                    Toast.makeText(this@CheckoutActivity, "Error refreshing addresses", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun handleUseSavedAddressSelection() {
        try {
            // Toggle views - show saved address section, hide manual input
            val addresses = DataManager.getDeliveryAddresses()
            android.util.Log.d("CheckoutActivity", "handleUseSavedAddressSelection called. Addresses count: ${addresses.size}")
            
            // Hide manual address input and show saved address section
            binding.layoutManualAddress.visibility = android.view.View.GONE
            binding.cardSavedAddress.visibility = android.view.View.VISIBLE
            
            // Update address count - cleaner format
            binding.tvAddressCount.text = "${addresses.size} saved"
            
            if (addresses.isEmpty()) {
                // No saved addresses - show info message
                android.util.Log.w("CheckoutActivity", "No saved addresses found")
                binding.swipeRefreshAddresses.visibility = android.view.View.GONE
                binding.rvSavedAddresses.visibility = android.view.View.GONE
                binding.layoutAddressInfo.visibility = android.view.View.VISIBLE
                binding.tvAddressInfo.text = "No saved addresses. Tap 'Add New Address' to create one."
                selectedSavedAddress = null
                return
            }
            
            // Show RecyclerView with all addresses - ensure it's visible and scrollable
            binding.swipeRefreshAddresses.visibility = android.view.View.VISIBLE
            binding.rvSavedAddresses.visibility = android.view.View.VISIBLE
            binding.layoutAddressInfo.visibility = android.view.View.GONE // Hide info initially
            
            // Show info message only if we have fewer than 3 addresses
            if (addresses.size < 3) {
                binding.layoutAddressInfo.visibility = android.view.View.VISIBLE
                binding.tvAddressInfo.text = "Showing ${addresses.size} address(es). Add more addresses for easier checkout."
            } else {
                // Hide info message when we have 3 or more addresses
                binding.layoutAddressInfo.visibility = android.view.View.GONE
            }
            
            // Sort addresses: default first, then alphabetically by label
            val sortedAddresses = addresses.sortedWith(compareBy(
                { !it.isDefault },
                { it.label }
            ))
            
            android.util.Log.d("CheckoutActivity", "Sorted ${sortedAddresses.size} addresses for display")
            
            // Auto-select default address if available, otherwise select first address (if nothing selected yet)
            if (selectedSavedAddress == null) {
                val defaultAddress = addresses.find { it.isDefault } ?: addresses.firstOrNull()
                defaultAddress?.let { 
                    selectedSavedAddress = it
                    android.util.Log.d("CheckoutActivity", "Auto-selected address: ${it.label} - ${it.getFullAddress()} (Default: ${it.isDefault})")
                }
            }
            
            // Setup RecyclerView with addresses
            setupAddressRecyclerView(sortedAddresses)
            
            android.util.Log.d("CheckoutActivity", "Address RecyclerView setup completed with ${sortedAddresses.size} addresses")
        } catch (e: Exception) {
            android.util.Log.e("CheckoutActivity", "Error in handleUseSavedAddressSelection: ${e.message}", e)
            e.printStackTrace()
            // Show error message to user
            Toast.makeText(this, "Error loading saved addresses. Please try again.", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun setupAddressRecyclerView(sortedAddresses: List<DataManager.DeliveryAddress>) {
        var adapter: CheckoutAddressAdapter? = null
        
        try {
            android.util.Log.d("CheckoutActivity", "setupAddressRecyclerView called with ${sortedAddresses.size} addresses")
            
            binding.rvSavedAddresses.layoutManager = LinearLayoutManager(this)
            adapter = CheckoutAddressAdapter(sortedAddresses, selectedSavedAddress) { address ->
                // Address selected
                selectedSavedAddress = address
                android.util.Log.d("CheckoutActivity", "Address selected: ${address.label} - ${address.getFullAddress()}")
                // Refresh adapter to highlight selected address
                setupAddressRecyclerView(sortedAddresses)
            }
            binding.rvSavedAddresses.adapter = adapter
            
            // Force RecyclerView to update
            adapter.notifyDataSetChanged()
            
            android.util.Log.d("CheckoutActivity", "RecyclerView adapter set with ${sortedAddresses.size} items")
        } catch (e: Exception) {
            android.util.Log.e("CheckoutActivity", "Error setting up address RecyclerView: ${e.message}", e)
            e.printStackTrace()
            return // Exit early if adapter setup failed
        }
        
        // Ensure adapter was created successfully
        if (adapter == null) {
            android.util.Log.e("CheckoutActivity", "Adapter is null, cannot setup swipe to delete")
            return
        }
        
        // Ensure RecyclerView shows all addresses (minimum 3 visible, scrollable if more)
        // Force layout to calculate proper height
        binding.rvSavedAddresses.post {
            val layoutManager = binding.rvSavedAddresses.layoutManager as? LinearLayoutManager
            if (layoutManager != null && sortedAddresses.isNotEmpty()) {
                // Ensure at least 3 items are visible
                val itemCount = sortedAddresses.size
                android.util.Log.d("CheckoutActivity", "Setting up RecyclerView with $itemCount addresses")
                
                // If we have addresses, ensure they're all visible/scrollable
                if (itemCount > 0) {
                    binding.rvSavedAddresses.visibility = android.view.View.VISIBLE
                    // Scroll to selected address if available
                    val selectedIndex = sortedAddresses.indexOfFirst { it.id == selectedSavedAddress?.id }
                    if (selectedIndex >= 0) {
                        layoutManager.scrollToPositionWithOffset(selectedIndex, 0)
                    }
                }
            }
        }
        
        // Setup swipe to delete
        setupSwipeToDelete(adapter, sortedAddresses)
    }
    
    private fun setupSwipeToDelete(
        adapter: CheckoutAddressAdapter,
        addresses: List<DataManager.DeliveryAddress>
    ) {
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                return false
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val adapter = binding.rvSavedAddresses.adapter as? CheckoutAddressAdapter
                val position = viewHolder.adapterPosition
                
                if (adapter != null && position != RecyclerView.NO_POSITION && position < addresses.size) {
                    if (direction == ItemTouchHelper.LEFT) {
                        // Swipe left - show delete button
                        adapter.swipedPositions.add(position)
                        adapter.notifyItemChanged(position)
                    } else if (direction == ItemTouchHelper.RIGHT) {
                        // Swipe right - reset swipe (hide delete button)
                        adapter.resetSwipePosition(position)
                    }
                }
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                    val itemView = viewHolder.itemView
                    val deleteButton = itemView.findViewById<View>(R.id.layoutDeleteButton)
                    val addressContainer = itemView.findViewById<View>(R.id.containerAddress)
                    
                    // Measure delete button if not measured yet
                    if (deleteButton.width == 0) {
                        deleteButton.measure(
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                            View.MeasureSpec.makeMeasureSpec(itemView.height, View.MeasureSpec.EXACTLY)
                        )
                        deleteButton.layout(0, 0, deleteButton.measuredWidth, deleteButton.measuredHeight)
                    }
                    
                    val deleteButtonWidth = deleteButton.width.toFloat()
                    
                    if (dX < 0) {
                        // Swiping left - show delete button
                        deleteButton.visibility = View.VISIBLE
                        val alpha = (-dX / deleteButtonWidth).coerceIn(0f, 1f)
                        deleteButton.alpha = alpha
                        
                        // Move address container to the left (reveal delete button)
                        val maxTranslation = -deleteButtonWidth
                        addressContainer.translationX = dX.coerceAtMost(maxTranslation)
                    } else if (dX > 0) {
                        // Swiping right - hide delete button and reset
                        val adapter = recyclerView.adapter as? CheckoutAddressAdapter
                        val position = viewHolder.adapterPosition
                        
                        // Calculate how much to move back (based on current swipe state)
                        val currentTranslation = if (adapter != null && adapter.swipedPositions.contains(position)) {
                            -deleteButtonWidth
                        } else {
                            0f
                        }
                        
                        // Move back towards center
                        val newTranslation = (currentTranslation + dX).coerceAtMost(0f)
                        addressContainer.translationX = newTranslation
                        
                        // Hide delete button as we swipe right
                        if (newTranslation >= -deleteButtonWidth * 0.2f) {
                            deleteButton.visibility = View.GONE
                            deleteButton.alpha = 0f
                        } else {
                            deleteButton.alpha = (-newTranslation / deleteButtonWidth).coerceIn(0f, 1f)
                        }
                    } else {
                        // No swipe - check if item is in swiped state
                        val adapter = recyclerView.adapter as? CheckoutAddressAdapter
                        val position = viewHolder.adapterPosition
                        
                        if (adapter != null && adapter.swipedPositions.contains(position)) {
                            // Keep delete button visible
                            addressContainer.translationX = -deleteButtonWidth
                            deleteButton.visibility = View.VISIBLE
                            deleteButton.alpha = 1.0f
                        } else {
                            // Hide delete button
                            addressContainer.translationX = 0f
                            deleteButton.visibility = View.GONE
                            deleteButton.alpha = 0f
                        }
                    }
                }
                
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }

            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                // Don't reset position here - let onSwiped handle it based on direction
                // This allows right swipe to reset and left swipe to show delete button
                super.clearView(recyclerView, viewHolder)
            }
            
            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
                // Lower threshold for easier swipe detection
                val deleteButton = viewHolder.itemView.findViewById<View>(R.id.layoutDeleteButton)
                return if (deleteButton.width > 0) {
                    (deleteButton.width * 0.5f) / viewHolder.itemView.width
                } else {
                    0.25f
                }
            }
            
            override fun getSwipeEscapeVelocity(defaultValue: Float): Float {
                // Higher velocity needed - prevents accidental swipes
                return defaultValue * 2f
            }
            
            override fun getSwipeVelocityThreshold(defaultValue: Float): Float {
                // Normal velocity threshold
                return defaultValue
            }
        })

        itemTouchHelper.attachToRecyclerView(binding.rvSavedAddresses)
        
        // Handle delete button click
        adapter.setOnDeleteClickListener { address ->
            showDeleteAddressConfirmation(address, addresses)
        }
    }
    
    private fun showDeleteAddressConfirmation(
        address: DataManager.DeliveryAddress,
        addresses: List<DataManager.DeliveryAddress>
    ) {
        AlertDialog.Builder(this)
            .setTitle("Delete Address")
            .setMessage("Are you sure you want to delete '${address.label}'?\n\n${address.getFullAddress()}")
            .setPositiveButton("Delete") { _, _ ->
                deleteAddress(address, addresses)
            }
            .setNegativeButton("Cancel") { _, _ ->
                // Reset swipe state - hide delete button
                resetSwipeState()
            }
            .setOnCancelListener {
                // Reset swipe state - hide delete button
                resetSwipeState()
            }
            .show()
    }
    
    private fun resetSwipeState() {
        // Reset all swiped items in the RecyclerView
        val adapter = binding.rvSavedAddresses.adapter as? CheckoutAddressAdapter
        if (adapter != null) {
            val swipedPositions = adapter.swipedPositions.toList()
            adapter.swipedPositions.clear()
            // Notify all previously swiped positions to reset
            swipedPositions.forEach { position ->
                adapter.notifyItemChanged(position)
            }
        }
    }
    
    private fun deleteAddress(
        address: DataManager.DeliveryAddress,
        addresses: List<DataManager.DeliveryAddress>
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DataManager.deleteDeliveryAddress(address.id)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@CheckoutActivity, "Address deleted successfully", Toast.LENGTH_SHORT).show()
                    
                    // If deleted address was selected, clear selection
                    if (selectedSavedAddress?.id == address.id) {
                        selectedSavedAddress = null
                    }
                    
                    // Clear all swiped positions since list is refreshing
                    val adapter = binding.rvSavedAddresses.adapter as? CheckoutAddressAdapter
                    adapter?.clearAllSwipedPositions()
                    
                    // Refresh address list
                    handleUseSavedAddressSelection()
                }
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error deleting address: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@CheckoutActivity, "Error deleting address: ${e.message}", Toast.LENGTH_LONG).show()
                    // Refresh to reset swipe state
                    handleUseSavedAddressSelection()
                }
            }
        }
    }
    
    private fun handleEnterNewAddressSelection() {
        try {
            // Toggle views - hide saved address section, show manual input
            binding.layoutManualAddress.visibility = android.view.View.VISIBLE
            binding.cardSavedAddress.visibility = android.view.View.GONE
            selectedSavedAddress = null
            
            // Clear manual address fields
            binding.actvDeliveryAddress.setText("")
            binding.actvBarangay.setText("")
            binding.etSpecificAddress.setText("")
        } catch (e: Exception) {
            android.util.Log.e("CheckoutActivity", "Error in handleEnterNewAddressSelection: ${e.message}", e)
            // Don't crash, just log the error
        }
    }
    
    private fun refreshAddressSelection() {
        val addresses = DataManager.getDeliveryAddresses()
        if (addresses.isNotEmpty() && binding.rbUseSavedAddress.isChecked) {
            // If "Use Saved Address" is selected, refresh the list
            handleUseSavedAddressSelection()
        } else if (addresses.isEmpty() && binding.rbUseSavedAddress.isChecked) {
            // No addresses, refresh to show empty state
            handleUseSavedAddressSelection()
        }
    }
    
    private fun updateSelectedAddressDisplay() {
        // Refresh the RecyclerView if "Use Saved Address" is selected
        if (binding.rbUseSavedAddress.isChecked) {
            handleUseSavedAddressSelection()
        }
    }
    
    
    private fun showAddAddressDialog(onAddressAdded: (() -> Unit)? = null) {
        val dialogBinding = DialogAddAddressBinding.inflate(LayoutInflater.from(this))
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        // Set up municipality dropdown using barangaysByArea map (same as manual input)
        val municipalities = barangaysByArea.keys.sorted()
        
        val municipalityAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, municipalities)
        dialogBinding.actvMunicipality.setAdapter(municipalityAdapter)
        
        // Set click listener to show dropdown
        dialogBinding.actvMunicipality.setOnClickListener {
            dialogBinding.actvMunicipality.showDropDown()
        }
        
        // When municipality is selected, update barangay list
        dialogBinding.actvMunicipality.setOnItemClickListener { _, _, position, _ ->
            val selectedMunicipality = municipalities[position]
            android.util.Log.d("CheckoutActivity", "Municipality selected in dialog: $selectedMunicipality")
            updateBarangayListInDialog(dialogBinding, selectedMunicipality)
        }
        
        // Set up barangay dropdown (initially empty, will be populated when municipality is selected)
        dialogBinding.actvBarangay.setOnClickListener {
            val municipality = dialogBinding.actvMunicipality.text.toString().trim()
            if (municipality.isEmpty()) {
                Toast.makeText(this, "Please select a municipality first", Toast.LENGTH_SHORT).show()
            } else {
                dialogBinding.actvBarangay.showDropDown()
            }
        }
        
        dialogBinding.btnSaveAddress.setOnClickListener {
            val label = dialogBinding.etAddressLabel.text.toString().trim()
            val municipality = dialogBinding.actvMunicipality.text.toString().trim()
            val barangay = dialogBinding.actvBarangay.text.toString().trim()
            val specificAddress = dialogBinding.etSpecificAddress.text.toString().trim()
            val isDefault = dialogBinding.cbSetAsDefault.isChecked
            
            // Validation
            if (label.isEmpty()) {
                Toast.makeText(this, "Please enter an address label", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (municipality.isEmpty()) {
                Toast.makeText(this, "Please select a municipality", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (barangay.isEmpty()) {
                Toast.makeText(this, "Please select a barangay", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (specificAddress.isEmpty()) {
                Toast.makeText(this, "Please enter a specific address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (specificAddress.length < 10) {
                Toast.makeText(this, "Please provide a complete address (at least 10 characters)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // Check if user is logged in
            val uid = DataManager.getCurrentUserId()
            if (uid == null) {
                Toast.makeText(this, "Please log in to save addresses", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            
            val newAddress = DataManager.DeliveryAddress(
                id = "addr_${System.currentTimeMillis()}",
                label = label,
                municipality = municipality,
                barangay = barangay,
                specificAddress = specificAddress,
                isDefault = isDefault
            )
            
            // Show loading
            dialogBinding.btnSaveAddress.isEnabled = false
            dialogBinding.btnSaveAddress.text = "Saving..."
            
            // Add address and save to Firebase/MySQL
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    DataManager.addDeliveryAddress(newAddress)
                    
                    // Wait a bit for Firebase save to complete
                    kotlinx.coroutines.delay(500)
                    
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@CheckoutActivity, "Address saved successfully!", Toast.LENGTH_SHORT).show()
                        
                        // Refresh address selection to show the new address
                        refreshAddressSelection()
                        
                        // If "Use Saved Address" is selected or if this is the default address, switch to it
                        if (binding.rbUseSavedAddress.isChecked || isDefault) {
                            // Switch to "Use Saved Address" if not already selected
                            if (!binding.rbUseSavedAddress.isChecked) {
                                binding.rbUseSavedAddress.isChecked = true
                                binding.rbEnterNewAddress.isChecked = false
                                handleUseSavedAddressSelection()
                            } else {
                                selectedSavedAddress = newAddress
                                updateSelectedAddressDisplay()
                            }
                        }
                        
                        dialog.dismiss()
                        onAddressAdded?.invoke()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("CheckoutActivity", "Error saving address: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        dialogBinding.btnSaveAddress.isEnabled = true
                        dialogBinding.btnSaveAddress.text = "Save Address"
                        Toast.makeText(this@CheckoutActivity, "Error saving address: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        
        dialogBinding.btnCancelAddress.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    private fun updateBarangayListInDialog(dialogBinding: DialogAddAddressBinding, municipality: String) {
        val barangays = getBarangaysForMunicipality(municipality)
        android.util.Log.d("CheckoutActivity", "Updating barangay list for $municipality: ${barangays.size} barangays")
        val barangayAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, barangays)
        dialogBinding.actvBarangay.setAdapter(barangayAdapter)
        dialogBinding.actvBarangay.setText("") // Clear previous selection when municipality changes
        android.util.Log.d("CheckoutActivity", "Barangay dropdown updated with ${barangays.size} options")
    }
    
    private fun setupPlaceOrderButton() {
        // Place order button
        binding.btnPlaceOrder.setOnClickListener {
            val paymentMethod = if (binding.rbCashOnDelivery.isChecked) "Cash on Delivery" else "GCash"
            
            // Check which address option is selected
            val municipality: String
            val barangay: String
            val specificAddress: String
            
            if (binding.rbUseSavedAddress.isChecked) {
                // Use saved address
                var selectedAddress = selectedSavedAddress
                
                // If no address is selected, try to use default address
                if (selectedAddress == null) {
                    val addresses = DataManager.getDeliveryAddresses()
                    selectedAddress = addresses.find { it.isDefault } ?: addresses.firstOrNull()
                    
                    if (selectedAddress == null) {
                        Toast.makeText(this, "Please select a saved address or add a new one", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    // Update selected address
                    selectedSavedAddress = selectedAddress
                    updateSelectedAddressDisplay()
                }
                
                municipality = selectedAddress.municipality
                barangay = selectedAddress.barangay
                specificAddress = selectedAddress.specificAddress
                
                android.util.Log.d("CheckoutActivity", "Using saved address: ${selectedAddress.label} - $municipality, $barangay, $specificAddress (Default: ${selectedAddress.isDefault})")
                
            } else {
                // Use manual input
                municipality = binding.actvDeliveryAddress.text.toString()
                barangay = binding.actvBarangay.text.toString()
                specificAddress = binding.etSpecificAddress.text.toString()
                
                if (!validateInput(municipality, barangay, specificAddress)) {
                    return@setOnClickListener
                }
            }
            
            val fullAddress = "$specificAddress, $barangay, $municipality, Laguna"
            // Get current user information
            val currentUser = DataManager.getCurrentUser()
            val customerName = currentUser?.getFullName() ?: currentUser?.username ?: "Customer"
            val customerPhone = currentUser?.phone ?: ""
            val customerEmail = currentUser?.email ?: ""
            
            // If GCash payment, show verification dialog first
            if (paymentMethod == "GCash") {
                showGCashPaymentVerificationDialog(
                    fullAddress, paymentMethod, municipality, barangay, specificAddress,
                    customerName, customerPhone, customerEmail
                )
            } else {
                // For COD, proceed directly
                placeOrder(fullAddress, paymentMethod, municipality, barangay, specificAddress, customerName, customerPhone, customerEmail)
            }
        }
    }
    
    private fun setupPaymentMethodSelection() {
        // Payment method selection
        binding.rbCashOnDelivery.setOnClickListener {
            binding.rbGCash.isChecked = false
            showPaymentInstructions("COD")
        }

        binding.rbGCash.setOnClickListener {
            binding.rbCashOnDelivery.isChecked = false
            showPaymentInstructions("GCash")
        }
    }

    private fun loadDeliverySettings(onComplete: (() -> Unit)? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                val (fee, threshold) = firebaseHelper.getDeliverySettings()
                defaultDeliveryFee = fee
                freeDeliveryThreshold = threshold
                android.util.Log.d("CheckoutActivity", "Delivery settings loaded: fee=$fee, threshold=$threshold")
                
                // Update UI on main thread
                withContext(Dispatchers.Main) {
                    onComplete?.invoke()
                }
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error loading delivery settings: ${e.message}", e)
                // Use default values on error (50.0, 200.0), still call onComplete
                withContext(Dispatchers.Main) {
                    onComplete?.invoke()
                }
            }
        }
    }
    
    private fun loadCheckoutData() {
        try {
            android.util.Log.d("CheckoutActivity", "loadCheckoutData called")
            
            // Check if this is a buy now flow
            val isBuyNow = intent.getBooleanExtra("buy_now", false)
            android.util.Log.d("CheckoutActivity", "isBuyNow: $isBuyNow")
            
            if (isBuyNow) {
                // Buy Now: Retrieve menu item from DataManager (stored to avoid Intent size limits)
                val itemName = intent.getStringExtra("item_name") ?: ""
                
                android.util.Log.d("CheckoutActivity", "Buy Now - Retrieving item from DataManager: $itemName")
                
                if (itemName.isEmpty()) {
                    android.util.Log.e("CheckoutActivity", "Buy Now: Missing item name")
                    Toast.makeText(this, "Error: Missing item information. Please try again.", Toast.LENGTH_LONG).show()
                    finish()
                    return
                }
                
                // Get menu item from DataManager and store it in class variable
                // Note: getBuyNowMenuItem() no longer clears the item automatically
                buyNowMenuItem = DataManager.getBuyNowMenuItem()
                
                if (buyNowMenuItem == null) {
                    android.util.Log.w("CheckoutActivity", "Buy Now: Menu item not found in DataManager for: $itemName, trying fallback...")
                    
                    // Try to find by name from menuItems list as fallback
                    val fallbackItem = DataManager.getMenuItemByName(itemName)
                    if (fallbackItem == null) {
                        android.util.Log.e("CheckoutActivity", "Buy Now: Item not found by name either: $itemName")
                        
                        // Last resort: Try to get from cart (if it was added to cart)
                        val cartItems = DataManager.getCartItems()
                        val cartItem = cartItems.firstOrNull { it.name == itemName }
                        if (cartItem != null) {
                            android.util.Log.d("CheckoutActivity", "Buy Now: Found item in cart, converting to MenuItem")
                            buyNowMenuItem = com.example.hiddencapp.ui.models.MenuItem(
                                name = cartItem.name,
                                description = cartItem.description,
                                price = cartItem.price,
                                imageUrl = cartItem.imageUrl,
                                imageRes = cartItem.imageRes,
                                category = cartItem.category
                            )
                        } else {
                            Toast.makeText(this, "Error: Item information not found. Please try again.", Toast.LENGTH_LONG).show()
                            finish()
                            return
                        }
                    } else {
                        // Use fallback item - convert to UI model
                        android.util.Log.d("CheckoutActivity", "Buy Now: Using fallback item from menu items list")
                        buyNowMenuItem = com.example.hiddencapp.ui.models.MenuItem(
                            name = fallbackItem.name,
                            description = fallbackItem.description,
                            price = "₱${String.format("%.2f", fallbackItem.price)}",
                            imageUrl = fallbackItem.imageUrl,
                            imageRes = 0,
                            category = fallbackItem.category
                        )
                    }
                } else {
                    android.util.Log.d("CheckoutActivity", "Buy Now: Successfully retrieved menu item from DataManager: ${buyNowMenuItem!!.name}")
                }
                
                val itemPrice = buyNowMenuItem!!.price
                android.util.Log.d("CheckoutActivity", "Buy Now - itemName: ${buyNowMenuItem!!.name}, itemPrice: $itemPrice")
                
                val price = itemPrice.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
                val subtotal = price // Single item, quantity = 1
                val deliveryFee = if (subtotal >= freeDeliveryThreshold) 0.0 else defaultDeliveryFee
                val total = subtotal + deliveryFee
                
                android.util.Log.d("CheckoutActivity", "Buy Now - subtotal: $subtotal, deliveryFee: $deliveryFee, total: $total")
                
                try {
                    binding.apply {
                        tvItemCount.text = "1 item"
                        tvSubtotal.text = "₱${decimalFormat.format(subtotal)}"
                        tvDeliveryFee.text = if (deliveryFee > 0) "₱${decimalFormat.format(deliveryFee)}" else "FREE"
                        tvTotal.text = "₱${decimalFormat.format(total)}"
                        
                        // Display Buy Now item details - hide cart items
                        cardBuyNowItem.visibility = android.view.View.VISIBLE
                        cardCartItems.visibility = android.view.View.GONE
                        
                        // Update constraint - delivery address should be below Buy Now item
                        val layoutParams = cardDelivery.layoutParams as androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                        layoutParams.topToBottom = cardBuyNowItem.id
                        layoutParams.topToTop = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.UNSET
                        cardDelivery.layoutParams = layoutParams
                        
                        tvBuyNowItemName.text = buyNowMenuItem!!.name
                        tvBuyNowItemDescription.text = buyNowMenuItem!!.description
                        tvBuyNowItemPrice.text = buyNowMenuItem!!.price
                        tvBuyNowQuantity.text = "x1"
                        
                        // Load item image - supports raw base64 strings
                        if (buyNowMenuItem!!.imageUrl.isNotEmpty() && buyNowMenuItem!!.imageUrl.isNotBlank()) {
                            try {
                                var imageSource = buyNowMenuItem!!.imageUrl.trim()
                                
                                // Convert raw base64 to data URI if needed (same logic as MenuItemAdapter)
                                if (!imageSource.startsWith("data:image/") && 
                                    !imageSource.startsWith("http://") && 
                                    !imageSource.startsWith("https://") &&
                                    isRawBase64String(imageSource)) {
                                    val imageType = detectImageType(imageSource)
                                    imageSource = "data:image/$imageType;base64,$imageSource"
                                    android.util.Log.d("CheckoutActivity", "Converted raw base64 to data URI for Buy Now item")
                                }
                                
                                com.bumptech.glide.Glide.with(this@CheckoutActivity)
                                    .load(imageSource)
                                    .placeholder(R.drawable.restaurant_placeholder)
                                    .error(R.drawable.restaurant_placeholder)
                                    .diskCacheStrategy(
                                        if (imageSource.startsWith("data:image/")) {
                                            com.bumptech.glide.load.engine.DiskCacheStrategy.NONE
                                        } else {
                                            com.bumptech.glide.load.engine.DiskCacheStrategy.ALL
                                        }
                                    )
                                    .centerCrop()
                                    .dontAnimate() // Prevent animation that causes blinking
                                    .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                                        override fun onLoadFailed(
                                            e: com.bumptech.glide.load.engine.GlideException?,
                                            model: Any?,
                                            target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                            isFirstResource: Boolean
                                        ): Boolean {
                                            android.util.Log.e("CheckoutActivity", "Error loading Buy Now item image: ${e?.message}")
                                            ivBuyNowItemImage.setImageResource(R.drawable.restaurant_placeholder)
                                            return true
                                        }

                                        override fun onResourceReady(
                                            resource: android.graphics.drawable.Drawable,
                                            model: Any,
                                            target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                            dataSource: com.bumptech.glide.load.DataSource,
                                            isFirstResource: Boolean
                                        ): Boolean {
                                            android.util.Log.d("CheckoutActivity", "Buy Now item image loaded successfully")
                                            return false
                                        }
                                    })
                                    .into(ivBuyNowItemImage)
                            } catch (e: Exception) {
                                android.util.Log.e("CheckoutActivity", "Error loading Buy Now item image: ${e.message}", e)
                                ivBuyNowItemImage.setImageResource(R.drawable.restaurant_placeholder)
                            }
                        } else if (buyNowMenuItem!!.imageRes != 0) {
                            // Use drawable resource if URL is empty
                            ivBuyNowItemImage.setImageResource(buyNowMenuItem!!.imageRes)
                        } else {
                            // Use default placeholder
                            ivBuyNowItemImage.setImageResource(R.drawable.restaurant_placeholder)
                        }
                        
                        // Set default payment method
                        rbCashOnDelivery.isChecked = true
                        showPaymentInstructions("COD")
                    }
                    android.util.Log.d("CheckoutActivity", "Buy Now checkout data loaded successfully")
                } catch (e: Exception) {
                    android.util.Log.e("CheckoutActivity", "Error setting buy now UI: ${e.message}", e)
                    throw e
                }
            } else {
                // Regular checkout from cart - hide Buy Now item card, show cart items
                binding.cardBuyNowItem.visibility = android.view.View.GONE
                binding.cardCartItems.visibility = android.view.View.VISIBLE
                
                // Update constraint - delivery address should be below cart items
                val layoutParams = binding.cardDelivery.layoutParams as androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                layoutParams.topToBottom = binding.cardCartItems.id
                layoutParams.topToTop = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.UNSET
                binding.cardDelivery.layoutParams = layoutParams
                
                android.util.Log.d("CheckoutActivity", "Regular checkout from cart")
                val cartItems = DataManager.getCartItems()
                val subtotal = DataManager.getCartTotal()
                val deliveryFee = if (subtotal >= freeDeliveryThreshold) 0.0 else defaultDeliveryFee
                val total = subtotal + deliveryFee

                binding.apply {
                    tvItemCount.text = "${DataManager.getCartItemCount()} items"
                    tvSubtotal.text = "₱${decimalFormat.format(subtotal)}"
                    tvDeliveryFee.text = if (deliveryFee > 0) "₱${decimalFormat.format(deliveryFee)}" else "FREE"
                    tvTotal.text = "₱${decimalFormat.format(total)}"
                    
                    // Setup RecyclerView for cart items
                    setupCheckoutCartItemsRecyclerView(cartItems)
                    
                    // Set default payment method
                    rbCashOnDelivery.isChecked = true
                    showPaymentInstructions("COD")
                }
                android.util.Log.d("CheckoutActivity", "Regular checkout data loaded successfully")
            }
        } catch (e: Exception) {
            android.util.Log.e("CheckoutActivity", "Error in loadCheckoutData: ${e.message}", e)
            e.printStackTrace()
            Toast.makeText(this, "Error loading checkout data: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupCheckoutCartItemsRecyclerView(cartItems: List<com.example.hiddencapp.ui.models.CartItem>) {
        try {
            if (cartItems.isEmpty()) {
                android.util.Log.w("CheckoutActivity", "No cart items to display")
                binding.cardCartItems.visibility = android.view.View.GONE
                return
            }
            
            binding.rvCheckoutCartItems.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
            checkoutCartItemAdapter = com.example.hiddencapp.ui.adapters.CheckoutCartItemAdapter()
            checkoutCartItemAdapter?.submitList(cartItems)
            binding.rvCheckoutCartItems.adapter = checkoutCartItemAdapter
            
            android.util.Log.d("CheckoutActivity", "Checkout cart items RecyclerView setup with ${cartItems.size} items")
        } catch (e: Exception) {
            android.util.Log.e("CheckoutActivity", "Error setting up checkout cart items RecyclerView: ${e.message}", e)
            e.printStackTrace()
        }
    }
    
    private fun showPaymentInstructions(paymentMethod: String) {
        when (paymentMethod) {
            "COD" -> {
                binding.codInstructions.visibility = android.view.View.VISIBLE
                binding.gcashInstructions.visibility = android.view.View.GONE
            }
            "GCash" -> {
                binding.codInstructions.visibility = android.view.View.GONE
                binding.gcashInstructions.visibility = android.view.View.VISIBLE
            }
        }
    }

    private fun setupBarangayDropdown() {
        // Barangay data will be populated based on selected municipality
        val adapter = ArrayAdapter<String>(this, android.R.layout.simple_dropdown_item_1line, emptyList())
        binding.actvBarangay.setAdapter(adapter)
        
        binding.actvBarangay.setOnClickListener {
            binding.actvBarangay.showDropDown()
        }
    }

    private fun updateBarangayList(municipality: String) {
        val barangays = getBarangaysForMunicipality(municipality)
        val adapter = ArrayAdapter<String>(this, android.R.layout.simple_dropdown_item_1line, barangays)
        binding.actvBarangay.setAdapter(adapter)
        binding.actvBarangay.setText("") // Clear previous selection
    }

    private fun getBarangaysForMunicipality(municipality: String): List<String> {
        return barangaysByArea[municipality] ?: emptyList()
    }
    private fun setupMunicipalityDropdown() {
        // Get municipalities from barangaysByArea map (sorted alphabetically)
        val lagunaMunicipalities = barangaysByArea.keys.sorted()
        
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, lagunaMunicipalities)
        binding.actvDeliveryAddress.setAdapter(adapter)
        
        // Set click listener to show dropdown
        binding.actvDeliveryAddress.setOnClickListener {
            binding.actvDeliveryAddress.showDropDown()
        }
        
        // Also listen for text changes to handle manual typing
        binding.actvDeliveryAddress.setOnItemClickListener { _, _, position, _ ->
            val selectedMunicipality = binding.actvDeliveryAddress.adapter.getItem(position)?.toString() ?: ""
            if (selectedMunicipality.isNotEmpty()) {
                updateBarangayList(selectedMunicipality)
            }
        }
    }

    private fun validateInput(municipality: String, barangay: String, specificAddress: String): Boolean {
        if (municipality.isEmpty()) {
            binding.tilDeliveryAddress.error = "Please select a municipality"
            return false
        }
        
        if (barangay.isEmpty()) {
            binding.tilBarangay.error = "Please select a barangay"
            return false
        }
        
        if (specificAddress.isEmpty()) {
            binding.tilSpecificAddress.error = "Specific address is required"
            return false
        }
        
        if (specificAddress.length < 10) {
            binding.tilSpecificAddress.error = "Please provide a complete address"
            return false
        }
        
        return true
    }

    private fun placeOrder(
        deliveryAddress: String, 
        paymentMethod: String,
        municipality: String,
        barangay: String,
        specificAddress: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String
    ) {
        binding.btnPlaceOrder.isEnabled = false
        binding.btnPlaceOrder.text = "Placing Order..."
        
        val isBuyNow = intent.getBooleanExtra("buy_now", false)
        
        // Simulate order processing
        binding.btnPlaceOrder.postDelayed({
            try {
                val order = if (isBuyNow) {
                    // Buy Now: Use stored menu item from class variable, or try to retrieve from DataManager
                    var menuItem = buyNowMenuItem
                    
                    // If class variable is null, try to retrieve from DataManager
                    if (menuItem == null) {
                        android.util.Log.w("CheckoutActivity", "Buy Now menu item not found in class variable, trying DataManager...")
                        menuItem = DataManager.getBuyNowMenuItem()
                    }
                    
                    // If still null, try to get by name as last resort
                    if (menuItem == null) {
                        val itemName = intent.getStringExtra("item_name") ?: ""
                        if (itemName.isNotEmpty()) {
                            android.util.Log.w("CheckoutActivity", "Buy Now menu item not found in DataManager, trying by name: $itemName")
                            val fallbackItem = DataManager.getMenuItemByName(itemName)
                            if (fallbackItem != null) {
                                // Convert to UI model
                                menuItem = com.example.hiddencapp.ui.models.MenuItem(
                                    name = fallbackItem.name,
                                    description = fallbackItem.description,
                                    price = "₱${String.format("%.2f", fallbackItem.price)}",
                                    imageUrl = fallbackItem.imageUrl,
                                    imageRes = 0,
                                    category = fallbackItem.category
                                )
                            }
                        }
                    }
                    
                    if (menuItem == null) {
                        throw Exception("Menu item not found for Buy Now order. Please try again.")
                    }
                    
                    // Calculate delivery fee
                    val price = menuItem.price.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
                    val calculatedDeliveryFee = if (price >= freeDeliveryThreshold) 0.0 else defaultDeliveryFee
                    
                    val createdOrder = DataManager.createOrderFromMenuItem(
                        menuItem = menuItem,
                        quantity = 1,
                        deliveryAddress = deliveryAddress,
                        paymentMethod = paymentMethod,
                        municipality = municipality,
                        barangay = barangay,
                        specificAddress = specificAddress,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        customerEmail = customerEmail,
                        deliveryFee = calculatedDeliveryFee
                    )
                    
                    // Clear Buy Now menu item after successful order creation
                    buyNowMenuItem = null
                    DataManager.clearBuyNowMenuItem()
                    
                    createdOrder
                } else {
                    // Regular checkout: Create order from cart
                    val subtotal = DataManager.getCartTotal()
                    val calculatedDeliveryFee = if (subtotal >= freeDeliveryThreshold) 0.0 else defaultDeliveryFee
                    
                    DataManager.createOrderFromCart(
                        deliveryAddress = deliveryAddress,
                        paymentMethod = paymentMethod,
                        municipality = municipality,
                        barangay = barangay,
                        specificAddress = specificAddress,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        customerEmail = customerEmail,
                        deliveryFee = calculatedDeliveryFee
                    )
                }
                
                Toast.makeText(this, "Order placed successfully! Order #${order.orderNumber}", Toast.LENGTH_LONG).show()
                
                // Navigate directly to orders page
                val intent = Intent(this@CheckoutActivity, OrdersActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error placing order: ${e.message}", e)
                e.printStackTrace()
                binding.btnPlaceOrder.isEnabled = true
                binding.btnPlaceOrder.text = "Place Order"
                Toast.makeText(this, "Error placing order: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }, 2000)
    }

    private fun updateCartBadge() {
        try {
            val cartItemCount = DataManager.getCartItemCount()
            if (cartItemCount > 0) {
                binding.tvNavCartBadge.visibility = android.view.View.VISIBLE
                binding.tvNavCartBadge.text = cartItemCount.toString()
            } else {
                binding.tvNavCartBadge.visibility = android.view.View.GONE
            }
        } catch (e: Exception) {
            android.util.Log.e("CheckoutActivity", "Error updating cart badge: ${e.message}", e)
            // Don't crash if badge update fails
            binding.tvNavCartBadge.visibility = android.view.View.GONE
        }
    }
    
    private fun showGCashPaymentVerificationDialog(
        deliveryAddress: String,
        paymentMethod: String,
        municipality: String,
        barangay: String,
        specificAddress: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String
    ) {
        val dialogBinding = DialogGcashPaymentBinding.inflate(LayoutInflater.from(this))
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(false)
            .create()
        
        var referenceNumber: String? = null
        var qrCodeScanned: String? = null
        var currentReceiptUri: Uri? = null
        // Note: receiptImageUrl removed - using Realtime Database only, not Firebase Storage
        
        // Load GCash QR code from Firebase
        dialogBinding.progressQRCode.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val firebaseHelper = FirebaseDatabaseHelper()
                val qrCodeInfo = firebaseHelper.getGCashQRCode()
                withContext(Dispatchers.Main) {
                    dialogBinding.progressQRCode.visibility = View.GONE
                    qrCodeInfo?.let { (qrData, qrImageUrl) ->
                        if (qrImageUrl != null && qrImageUrl.isNotEmpty()) {
                            // Display QR code image
                            dialogBinding.ivQRCode.visibility = View.VISIBLE
                            dialogBinding.tvQRCodeNotAvailable.visibility = View.GONE
                            Glide.with(this@CheckoutActivity)
                                .load(qrImageUrl)
                                .placeholder(R.drawable.ic_location)
                                .error(R.drawable.ic_location)
                                .into(dialogBinding.ivQRCode)
                            qrCodeScanned = qrData
                        } else {
                            // Show not available message
                            dialogBinding.ivQRCode.visibility = View.GONE
                            dialogBinding.tvQRCodeNotAvailable.visibility = View.VISIBLE
                        }
                    } ?: run {
                        // No QR code found
                        dialogBinding.ivQRCode.visibility = View.GONE
                        dialogBinding.tvQRCodeNotAvailable.visibility = View.VISIBLE
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error loading GCash QR code: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    dialogBinding.progressQRCode.visibility = View.GONE
                    dialogBinding.ivQRCode.visibility = View.GONE
                    dialogBinding.tvQRCodeNotAvailable.visibility = View.VISIBLE
                }
            }
        }
        
        // Store dialog and binding references for image preview update
        gcashPaymentDialog = dialog
        gcashPaymentDialogBinding = dialogBinding
        
        // Upload Receipt button
        dialogBinding.btnUploadReceipt.setOnClickListener {
            try {
                // Use ACTION_GET_CONTENT for better compatibility with all gallery apps
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "image/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                    // Try to grant persistable permission if possible
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(Intent.createChooser(intent, "Select Receipt Image"), REQUEST_IMAGE_PICK)
            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error opening image picker: ${e.message}", e)
                Toast.makeText(this, "Error opening image picker. Please try again.", Toast.LENGTH_SHORT).show()
            }
        }
        
        val dialogRef = dialog
        
        // Confirm Payment button
        dialogBinding.btnConfirmPayment.setOnClickListener {
            val refNumber = dialogBinding.etReferenceNumber.text.toString().trim()
            referenceNumber = if (refNumber.isNotEmpty()) refNumber else null
            
            // Use receiptImageUri from class variable (updated in onActivityResult)
            currentReceiptUri = receiptImageUri
            
            if (currentReceiptUri == null && referenceNumber == null) {
                Toast.makeText(this, "Please upload receipt screenshot or enter reference number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // Disable button to prevent multiple clicks
            dialogBinding.btnConfirmPayment.isEnabled = false
            dialogBinding.btnConfirmPayment.text = "Processing..."
            
            // Save payment verification and proceed with order
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val uid = DataManager.getCurrentUserId()
                    if (uid == null) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@CheckoutActivity, "User not logged in", Toast.LENGTH_SHORT).show()
                            dialogRef.dismiss()
                        }
                        return@launch
                    }
                    
                    val isBuyNow = intent.getBooleanExtra("buy_now", false)
                    
                    // Create order first to get order ID
                    val order = if (isBuyNow) {
                        // Buy Now: Use stored menu item from class variable, or try to retrieve from DataManager
                        var menuItem = buyNowMenuItem
                        
                        // If class variable is null, try to retrieve from DataManager
                        if (menuItem == null) {
                            android.util.Log.w("CheckoutActivity", "Buy Now menu item not found in class variable (GCash), trying DataManager...")
                            menuItem = DataManager.getBuyNowMenuItem()
                        }
                        
                        // If still null, try to get by name as last resort
                        if (menuItem == null) {
                            val itemName = intent.getStringExtra("item_name") ?: ""
                            if (itemName.isNotEmpty()) {
                                android.util.Log.w("CheckoutActivity", "Buy Now menu item not found in DataManager (GCash), trying by name: $itemName")
                                val fallbackItem = DataManager.getMenuItemByName(itemName)
                                if (fallbackItem != null) {
                                    // Convert to UI model
                                    menuItem = com.example.hiddencapp.ui.models.MenuItem(
                                        name = fallbackItem.name,
                                        description = fallbackItem.description,
                                        price = "₱${String.format("%.2f", fallbackItem.price)}",
                                        imageUrl = fallbackItem.imageUrl,
                                        imageRes = 0,
                                        category = fallbackItem.category
                                    )
                                }
                            }
                        }
                        
                        if (menuItem == null) {
                            throw Exception("Menu item not found for Buy Now order. Please try again.")
                        }
                        
                        // Calculate delivery fee
                        val price = menuItem.price.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
                        val calculatedDeliveryFee = if (price >= freeDeliveryThreshold) 0.0 else defaultDeliveryFee
                        
                        val createdOrder = DataManager.createOrderFromMenuItem(
                            menuItem = menuItem,
                            quantity = 1,
                            deliveryAddress = deliveryAddress,
                            paymentMethod = paymentMethod,
                            municipality = municipality,
                            barangay = barangay,
                            specificAddress = specificAddress,
                            customerName = customerName,
                            customerPhone = customerPhone,
                            customerEmail = customerEmail,
                            deliveryFee = calculatedDeliveryFee
                        )
                        
                        // Clear Buy Now menu item after successful order creation
                        buyNowMenuItem = null
                        DataManager.clearBuyNowMenuItem()
                        
                        createdOrder
                    } else {
                        // Regular checkout: Create order from cart
                        val subtotal = DataManager.getCartTotal()
                        val calculatedDeliveryFee = if (subtotal >= freeDeliveryThreshold) 0.0 else defaultDeliveryFee
                        
                        DataManager.createOrderFromCart(
                            deliveryAddress = deliveryAddress,
                            paymentMethod = paymentMethod,
                            municipality = municipality,
                            barangay = barangay,
                            specificAddress = specificAddress,
                            customerName = customerName,
                            customerPhone = customerPhone,
                            customerEmail = customerEmail,
                            deliveryFee = calculatedDeliveryFee
                        )
                    }
                    
                    // Upload receipt if available
                    // Use orderNumber as orderId (Firebase uses orderNumber as the ID)
                    val orderId = order.orderNumber
                    
                    // Validate that we have either receipt or reference number
                    if (currentReceiptUri == null && referenceNumber == null) {
                        withContext(Dispatchers.Main) {
                            dialogBinding.btnConfirmPayment.isEnabled = true
                            dialogBinding.btnConfirmPayment.text = "Confirm Payment"
                            Toast.makeText(this@CheckoutActivity, "Please upload receipt or enter reference number", Toast.LENGTH_SHORT).show()
                        }
                        return@launch
                    }
                    
                    // Store receipt info in Realtime Database only (no Firebase Storage)
                    // Receipt image can be stored as base64 in Realtime Database if needed
                    // For now, we'll store just the reference number and note that receipt image is available locally
                    android.util.Log.d("CheckoutActivity", "Saving payment verification to Realtime Database only (no Storage): orderId=$orderId, refNumber=$referenceNumber")
                    
                    // Note: If you want to store receipt images, convert URI to base64 and store in Realtime Database
                    // For now, we'll just store the reference number
                    if (currentReceiptUri != null) {
                        android.util.Log.d("CheckoutActivity", "Receipt image URI available (not uploaded to Storage): $currentReceiptUri")
                        // Receipt image is available but not uploaded - store reference number only
                        // To store image: Convert URI to base64 string and save to Realtime Database
                    }
                    
                    // ALWAYS save payment verification to Firebase Realtime Database
                    // Save to user_verification_payment_receipt AND update the order node in user_order path
                    // Using Realtime Database only - no Firebase Storage
                    android.util.Log.d("CheckoutActivity", "Saving payment verification to Realtime Database: orderId=$orderId, refNumber=$referenceNumber")
                    try {
                        val firebaseHelper = FirebaseDatabaseHelper()
                        // This function saves to user_verification_payment_receipt AND updates the order node
                        // receiptImageUrl is null since we're not using Firebase Storage
                        firebaseHelper.savePaymentReceiptVerification(
                            uid = uid,
                            orderId = orderId,
                            referenceNumber = referenceNumber,
                            receiptImageUrl = null, // Not using Firebase Storage - store in Realtime Database only
                            qrCodeScanned = qrCodeScanned
                        )
                        android.util.Log.d("CheckoutActivity", "Payment verification saved successfully to Firebase Realtime Database, order node updated with receipt info")
                    } catch (e: Exception) {
                        android.util.Log.e("CheckoutActivity", "Error saving payment verification: ${e.message}", e)
                        e.printStackTrace()
                        // ALWAYS try to update order node directly, even if verification save failed
                        try {
                            val firebaseHelper = FirebaseDatabaseHelper()
                            // Update order node with receipt info (save reference number only, no image URL)
                            firebaseHelper.updateOrderWithPaymentReceipt(uid, orderId, null, referenceNumber)
                            android.util.Log.d("CheckoutActivity", "Order node updated directly in user_order path: $orderId")
                        } catch (e2: Exception) {
                            android.util.Log.e("CheckoutActivity", "Failed to update order node directly: ${e2.message}", e2)
                            e2.printStackTrace()
                        }
                    }
                    
                    // ALSO ensure order node is updated even if everything above failed
                    // This is a last resort to save receipt info to user_order path
                    if (referenceNumber != null || currentReceiptUri != null) {
                        try {
                            val firebaseHelper = FirebaseDatabaseHelper()
                            // Save receipt info to order node - this ensures it's in user_order path
                            // receiptImageUrl will be null since we're not using Storage
                            firebaseHelper.updateOrderWithPaymentReceipt(uid, orderId, null, referenceNumber)
                            android.util.Log.d("CheckoutActivity", "Receipt info saved to order node in user_order path as backup")
                        } catch (e: Exception) {
                            android.util.Log.e("CheckoutActivity", "Final attempt to save receipt info failed: ${e.message}", e)
                        }
                    }
                    
                    withContext(Dispatchers.Main) {
                        dialogRef.dismiss()
                        Toast.makeText(this@CheckoutActivity, "Order placed successfully! Order #${order.orderNumber}", Toast.LENGTH_LONG).show()
                        
                        // Navigate directly to orders page
                        val intent = Intent(this@CheckoutActivity, OrdersActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("CheckoutActivity", "Error processing GCash payment: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        dialogBinding.btnConfirmPayment.isEnabled = true
                        dialogBinding.btnConfirmPayment.text = "Confirm Payment"
                        Toast.makeText(this@CheckoutActivity, "Error processing payment: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        
        // Cancel button
        dialogBinding.btnCancelPayment.setOnClickListener {
            dialogRef.dismiss()
            receiptImageUri = null // Reset receipt URI when cancelled
        }
        
        // Update confirm button state based on input
        dialogBinding.etReferenceNumber.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                dialogBinding.btnConfirmPayment.isEnabled = s.toString().trim().isNotEmpty() || receiptImageUri != null
            }
        })
        
        dialog.show()
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == REQUEST_IMAGE_PICK && resultCode == RESULT_OK && data != null) {
            val selectedImageUri = data.data
            if (selectedImageUri != null) {
                // Take persistable URI permission for better access
                try {
                    contentResolver.takePersistableUriPermission(
                        selectedImageUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: Exception) {
                    android.util.Log.w("CheckoutActivity", "Could not take persistable permission: ${e.message}")
                }
                
                receiptImageUri = selectedImageUri
                
                // Update dialog preview if dialog is still showing
                gcashPaymentDialogBinding?.let { binding ->
                    // Hide placeholder and show preview
                    binding.layoutReceiptPlaceholder.visibility = View.GONE
                    binding.ivReceiptPreview.visibility = View.VISIBLE
                    
                    Glide.with(this)
                        .load(selectedImageUri)
                        .placeholder(R.drawable.ic_upload)
                        .error(R.drawable.ic_upload)
                        .into(binding.ivReceiptPreview)
                    
                    // Enable confirm button
                    binding.btnConfirmPayment.isEnabled = true
                }
                
                Toast.makeText(this, "Receipt image selected", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Failed to select image", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Clear dialog references
        gcashPaymentDialog = null
        gcashPaymentDialogBinding = null
        receiptImageUri = null
    }
    
    /**
     * Check if a string is a raw base64 encoded image string
     */
    private fun isRawBase64String(str: String): Boolean {
        if (str.isEmpty()) return false
        if (str.startsWith("data:image/")) return false
        if (str.startsWith("http://") || str.startsWith("https://")) return false
        if (str.startsWith("/") || (str.contains(".") && str.contains("/") && 
            (str.endsWith(".jpg") || str.endsWith(".png") || str.endsWith(".jpeg") || 
             str.endsWith(".gif") || str.endsWith(".webp")))) {
            return false
        }
        if (str.length < 50) return false
        val base64Regex = "^[A-Za-z0-9+/=]+$".toRegex()
        return base64Regex.matches(str) && str.length >= 50
    }
    
    /**
     * Try to detect image type from base64 string
     */
    private fun detectImageType(base64String: String): String {
        try {
            val decoded = android.util.Base64.decode(base64String, android.util.Base64.DEFAULT)
            if (decoded.size < 4) return "jpeg"
            
            // Check PNG signature
            if (decoded[0] == 0x89.toByte() && decoded[1] == 0x50.toByte() && 
                decoded[2] == 0x4E.toByte() && decoded[3] == 0x47.toByte()) {
                return "png"
            }
            
            // Check JPEG signature
            if (decoded[0] == 0xFF.toByte() && decoded[1] == 0xD8.toByte() && 
                decoded[2] == 0xFF.toByte()) {
                return "jpeg"
            }
            
            // Check GIF signature
            if (decoded[0] == 0x47.toByte() && decoded[1] == 0x49.toByte() && 
                decoded[2] == 0x46.toByte() && decoded[3] == 0x38.toByte()) {
                return "gif"
            }
            
            // Check WebP signature
            if (decoded.size >= 12 && decoded[0] == 0x52.toByte() && decoded[1] == 0x49.toByte() &&
                decoded[2] == 0x46.toByte() && decoded[3] == 0x46.toByte()) {
                if (decoded[8] == 0x57.toByte() && decoded[9] == 0x45.toByte() &&
                    decoded[10] == 0x42.toByte() && decoded[11] == 0x50.toByte()) {
                    return "webp"
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("CheckoutActivity", "Error detecting image type: ${e.message}")
        }
        return "jpeg"
    }
}
