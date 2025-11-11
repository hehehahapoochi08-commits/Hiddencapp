package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.R
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.databinding.ActivityProfileBinding
import com.example.hiddencapp.databinding.DialogAboutBinding
import com.example.hiddencapp.databinding.DialogAddAddressBinding
import com.example.hiddencapp.databinding.DialogChangeAvatarBinding
import com.example.hiddencapp.databinding.DialogChangePasswordBinding
import com.example.hiddencapp.databinding.DialogDeliveryAddressesBinding
import com.example.hiddencapp.databinding.DialogEditProfileBinding
import com.example.hiddencapp.databinding.DialogHelpSupportBinding
import com.example.hiddencapp.databinding.DialogLogoutBinding
import com.example.hiddencapp.databinding.DialogNotificationsBinding
import com.example.hiddencapp.databinding.DialogPaymentMethodsBinding
import com.example.hiddencapp.databinding.DialogProfileInfoBinding
import com.example.hiddencapp.utils.AddressDataHelper
import java.text.DecimalFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private val decimalFormat = DecimalFormat("#,##0.00")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupSwipeRefresh()
        loadDeliveryAddresses()
        loadUserProfile()
        updateCartBadge()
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
        // Force refresh profile data and UI
        CoroutineScope(Dispatchers.Main).launch {
            try {
                android.util.Log.d("ProfileActivity", "Refreshing profile data...")
                
                // Show loading indicator
                binding.progressBarProfile.visibility = android.view.View.VISIBLE
                
                // Reload profile data
                loadUserProfile()
                updateCartBadge()
                
                // Wait a bit to ensure UI is updated
                delay(500)
                
                // Hide loading indicator
                binding.progressBarProfile.visibility = android.view.View.GONE
                
                // Stop refreshing
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(this@ProfileActivity, "Profile refreshed successfully", Toast.LENGTH_SHORT).show()
                
            } catch (e: Exception) {
                android.util.Log.e("ProfileActivity", "Error refreshing profile: ${e.message}", e)
                binding.progressBarProfile.visibility = android.view.View.GONE
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(this@ProfileActivity, "Failed to refresh profile", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateCartBadge()
        loadDeliveryAddresses() // Load delivery addresses from Firebase
        loadUserProfile() // Refresh profile data when returning to the page
    }
    
    private fun loadDeliveryAddresses() {
        val uid = DataManager.getCurrentUserId()
        val user = DataManager.getCurrentUser()
        if (uid != null && user != null && user.id > 0) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Sync from both Firebase and MySQL
                    DataManager.syncDeliveryAddressesFromBothSources(uid, user.id)
                    android.util.Log.d("ProfileActivity", "Delivery addresses loaded from both sources")
                } catch (e: Exception) {
                    android.util.Log.e("ProfileActivity", "Error loading delivery addresses: ${e.message}", e)
                }
            }
        } else if (uid != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Fallback to Firebase only
                    DataManager.loadDeliveryAddressesFromFirebase(uid)
                    android.util.Log.d("ProfileActivity", "Delivery addresses loaded from Firebase only")
                } catch (e: Exception) {
                    android.util.Log.e("ProfileActivity", "Error loading delivery addresses: ${e.message}", e)
                }
            }
        }
    }

    private fun setupUI() {
        // Navigation bar clicks
        binding.navHome.setOnClickListener {
            finish() // Go back to home
        }

        binding.navMenu.setOnClickListener {
            val intent = Intent(this@ProfileActivity, MenuActivity::class.java)
            startActivity(intent)
        }

        binding.navCart.setOnClickListener {
            val intent = Intent(this@ProfileActivity, CartActivity::class.java)
            startActivity(intent)
        }

        binding.navOrders.setOnClickListener {
            val intent = Intent(this@ProfileActivity, OrdersActivity::class.java)
            startActivity(intent)
        }

        binding.navProfile.setOnClickListener {
            Toast.makeText(this, "You're already on Profile!", Toast.LENGTH_SHORT).show()
        }

        // Profile actions
        binding.cardEditProfile.setOnClickListener {
            showEditProfileDialog()
        }

        binding.cardChangePassword.setOnClickListener {
            showChangePasswordDialog()
        }

        binding.cardDeliveryAddresses.setOnClickListener {
            showDeliveryAddressesDialog()
        }

        binding.cardPaymentMethods.setOnClickListener {
            showPaymentMethodsDialog()
        }

        binding.cardOrderHistory.setOnClickListener {
            val intent = Intent(this@ProfileActivity, OrdersActivity::class.java)
            startActivity(intent)
        }

        binding.cardNotifications.setOnClickListener {
            showNotificationsDialog()
        }

        binding.cardHelpSupport.setOnClickListener {
            showHelpSupportDialog()
        }

        binding.cardAbout.setOnClickListener {
            showAboutDialog()
        }

        binding.btnLogout.setOnClickListener {
            showLogoutConfirmation()
        }

        // Profile picture click for avatar change
        binding.ivProfilePicture.setOnClickListener {
            showChangeAvatarDialog()
        }
    }

    private fun loadUserProfile() {
        val user = DataManager.getCurrentUser()
        val (totalOrders, totalSpent, memberSince) = DataManager.getUserStats()
        
        binding.apply {
            // Display full name if available, otherwise username, otherwise fallback
            val displayName = user?.getFullName()?.ifEmpty { user?.username } ?: user?.email?.split("@")?.firstOrNull() ?: "Customer"
            tvUserName.text = displayName
            tvUserEmail.text = user?.email ?: "customer@hiddencuisine.com"
            tvUserPhone.text = user?.phone ?: "Not provided"
            tvUserRole.text = user?.role?.uppercase() ?: "CUSTOMER"
            
            // Set user avatar
            ivProfilePicture.setImageResource(user?.avatarRes ?: R.drawable.logo)
            
            // Set user stats
            tvTotalOrders.text = totalOrders.toString()
            tvTotalSpent.text = "₱${decimalFormat.format(totalSpent)}"
            tvMemberSince.text = memberSince
        }
        
        android.util.Log.d("ProfileActivity", "Profile loaded - Email: ${user?.email}, Name: ${user?.getFullName()}, Phone: ${user?.phone}")
    }

    private fun updateCartBadge() {
        val cartItemCount = DataManager.getCartItemCount()
        binding.tvNavCartBadge.visibility = android.view.View.VISIBLE
        binding.tvNavCartBadge.text = cartItemCount.toString()
    }

    // Profile Action Dialogs
    private fun showEditProfileDialog() {
        val user = DataManager.getCurrentUser()
        val dialogBinding = DialogEditProfileBinding.inflate(LayoutInflater.from(this))
        
        // Set current user data
        dialogBinding.etFullName.setText(user?.username ?: "")
        dialogBinding.etEmail.setText(user?.email ?: "")
        dialogBinding.etPhone.setText(user?.phone ?: "")
        dialogBinding.etRole.setText(user?.role?.uppercase() ?: "CUSTOMER")
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        dialogBinding.btnSaveProfile.setOnClickListener {
            val newName = dialogBinding.etFullName.text.toString().trim()
            val newEmail = dialogBinding.etEmail.text.toString().trim()
            val newPhone = dialogBinding.etPhone.text.toString().trim()
            
            if (newName.isEmpty() || newEmail.isEmpty() || newPhone.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            DataManager.updateUserProfile(newName, newEmail, newPhone)
            loadUserProfile() // Refresh profile display
            Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        
        dialogBinding.btnCancelProfile.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }

    private fun showChangeAvatarDialog() {
        val user = DataManager.getCurrentUser()
        val dialogBinding = DialogChangeAvatarBinding.inflate(LayoutInflater.from(this))
        
        // Set current avatar
        dialogBinding.ivCurrentAvatar.setImageResource(user?.avatarRes ?: R.drawable.logo)
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        // Avatar selection handlers
        val avatarOptions = listOf(
            R.drawable.logo,
            R.drawable.ic_profile,
            R.drawable.ic_person,
            R.drawable.ic_home,
            R.drawable.ic_star,
            R.drawable.ic_info
        )
        
        val avatarViews = listOf(
            dialogBinding.ivAvatar1,
            dialogBinding.ivAvatar2,
            dialogBinding.ivAvatar3,
            dialogBinding.ivAvatar4,
            dialogBinding.ivAvatar5,
            dialogBinding.ivAvatar6
        )
        
        var selectedAvatar = user?.avatarRes ?: R.drawable.logo
        
        // Set up avatar click listeners
        avatarViews.forEachIndexed { index, imageView ->
            imageView.setImageResource(avatarOptions[index])
            imageView.setOnClickListener {
                selectedAvatar = avatarOptions[index]
                dialogBinding.ivCurrentAvatar.setImageResource(selectedAvatar)
                
                // Visual feedback
                avatarViews.forEach { it.alpha = 0.6f }
                imageView.alpha = 1.0f
            }
        }
        
        dialogBinding.btnApplyAvatar.setOnClickListener {
            DataManager.updateUserAvatar(selectedAvatar)
            loadUserProfile() // Refresh profile display
            Toast.makeText(this, "Avatar updated successfully!", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        
        dialogBinding.btnCancelAvatar.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }

    private fun showChangePasswordDialog() {
        val dialogBinding = DialogChangePasswordBinding.inflate(LayoutInflater.from(this))
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        // Use new IDs from dialog_change_password.xml
        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }
        
        dialogBinding.btnChange.setOnClickListener {
            val current = dialogBinding.etCurrentPassword.text?.toString()?.trim() ?: ""
            val newPass = dialogBinding.etNewPassword.text?.toString()?.trim() ?: ""
            val confirm = dialogBinding.etConfirmPassword.text?.toString()?.trim() ?: ""
            
            if (current.isEmpty()) {
                dialogBinding.etCurrentPassword.error = "Enter current password"
                return@setOnClickListener
            }
            if (newPass.length < 6) {
                dialogBinding.etNewPassword.error = "Minimum 6 characters"
                return@setOnClickListener
            }
            if (newPass != confirm) {
                dialogBinding.etConfirmPassword.error = "Passwords do not match"
                return@setOnClickListener
            }
            
            // Re-auth + update password
            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
            val user = auth.currentUser
            val email = user?.email
            if (user == null || email.isNullOrEmpty()) {
                Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            dialogBinding.btnChange.isEnabled = false
            dialogBinding.btnChange.text = "Changing..."
            
            val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, current)
            user.reauthenticate(credential)
                .addOnSuccessListener {
                    user.updatePassword(newPass)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Password updated", Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Failed to update: ${e.message}", Toast.LENGTH_LONG).show()
                            dialogBinding.btnChange.isEnabled = true
                            dialogBinding.btnChange.text = "Change"
                        }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Re-authentication failed: ${e.message}", Toast.LENGTH_LONG).show()
                    dialogBinding.btnChange.isEnabled = true
                    dialogBinding.btnChange.text = "Change"
                }
        }
        
        dialog.show()
    }

    private fun showDeliveryAddressesDialog() {
        val addresses = DataManager.getDeliveryAddresses()
        
        // Sort addresses: default first, then alphabetically by label
        val sortedAddresses = addresses.sortedWith(compareBy(
            { !it.isDefault },
            { it.label }
        ))
        
        // Create dialog with RecyclerView to show ALL addresses
        val recyclerView = RecyclerView(this)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.setPadding(32, 16, 32, 16)
        
        val adapter = AddressListAdapter(sortedAddresses, null) { address ->
            // Address clicked - edit it
            showEditAddressDialog(address)
        }
        
        recyclerView.adapter = adapter
        
        val dialog = AlertDialog.Builder(this)
            .setTitle("My Delivery Addresses (${addresses.size})")
            .setView(recyclerView as View)
            .setNegativeButton("Close", null)
            .setNeutralButton("Add New Address") { _, _ ->
                showAddAddressDialog()
            }
            .create()
        
        // Update adapter with dialog reference
        adapter.parentDialog = dialog
        dialog.show()
    }
    
    private inner class AddressListAdapter(
        private val addresses: List<DataManager.DeliveryAddress>,
        var parentDialog: AlertDialog?,
        private val onAddressSelected: (DataManager.DeliveryAddress) -> Unit
    ) : RecyclerView.Adapter<AddressListAdapter.AddressViewHolder>() {
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AddressViewHolder {
            val binding = com.example.hiddencapp.databinding.ItemSavedAddressBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return AddressViewHolder(binding)
        }
        
        override fun onBindViewHolder(holder: AddressViewHolder, position: Int) {
            val address = addresses[position]
            holder.bind(address)
        }
        
        override fun getItemCount() = addresses.size
        
        inner class AddressViewHolder(
            private val binding: com.example.hiddencapp.databinding.ItemSavedAddressBinding
        ) : RecyclerView.ViewHolder(binding.root) {
            
            fun bind(address: DataManager.DeliveryAddress) {
                // Show label with default badge if applicable
                val labelText = if (address.isDefault) {
                    "${address.label} (Default)"
                } else {
                    address.label
                }
                binding.tvAddressLabel.text = labelText
                binding.tvAddressDetails.text = address.getFullAddress()
                
                // Click to edit
                binding.root.setOnClickListener {
                    @Suppress("UNCHECKED_CAST")
                    val adapter = this@AddressListAdapter
                    adapter.parentDialog?.dismiss()
                    onAddressSelected(address)
                }
                
                // Long click to delete
                binding.root.setOnLongClickListener {
                    @Suppress("UNCHECKED_CAST")
                    val adapter = this@AddressListAdapter
                    adapter.parentDialog?.dismiss()
                    showDeleteAddressConfirmation(address)
                    true
                }
            }
        }
    }
    
    private fun showDeleteAddressConfirmation(address: DataManager.DeliveryAddress) {
        AlertDialog.Builder(this)
            .setTitle("Delete Address")
            .setMessage("Are you sure you want to delete '${address.label}'?\n\n${address.getFullAddress()}")
            .setPositiveButton("Delete") { _, _ ->
                deleteAddress(address)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun deleteAddress(address: DataManager.DeliveryAddress) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DataManager.deleteDeliveryAddress(address.id)
                withContext(Dispatchers.Main) {
                    loadDeliveryAddresses()
                    Toast.makeText(this@ProfileActivity, "Address deleted successfully", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.util.Log.e("ProfileActivity", "Error deleting address: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ProfileActivity, "Error deleting address: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showAddAddressDialog() {
        val dialogBinding = DialogAddAddressBinding.inflate(LayoutInflater.from(this))
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        // Set up municipality dropdown using AddressDataHelper (shared data)
        val municipalities: List<String> = AddressDataHelper.getMunicipalitiesList()
        
        val municipalityAdapter = android.widget.ArrayAdapter<String>(
            this, 
            android.R.layout.simple_dropdown_item_1line, 
            municipalities
        )
        dialogBinding.actvMunicipality.setAdapter(municipalityAdapter)
        
        dialogBinding.actvMunicipality.setOnItemClickListener { _, _, position, _ ->
            val selectedMunicipality = municipalities[position]
            updateBarangayList(dialogBinding, selectedMunicipality)
        }
        
        dialogBinding.btnSaveAddress.setOnClickListener {
            val label = dialogBinding.etAddressLabel.text.toString().trim()
            val municipality = dialogBinding.actvMunicipality.text.toString().trim()
            val barangay = dialogBinding.actvBarangay.text.toString().trim()
            val specificAddress = dialogBinding.etSpecificAddress.text.toString().trim()
            val isDefault = dialogBinding.cbSetAsDefault.isChecked
            
            if (label.isEmpty() || municipality.isEmpty() || barangay.isEmpty() || specificAddress.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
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
                        Toast.makeText(this@ProfileActivity, "Address saved successfully!", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        
                        // Reload addresses to refresh UI
                        loadDeliveryAddresses()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ProfileActivity", "Error saving address: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        dialogBinding.btnSaveAddress.isEnabled = true
                        dialogBinding.btnSaveAddress.text = "Save Address"
                        Toast.makeText(this@ProfileActivity, "Error saving address: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        
        dialogBinding.btnCancelAddress.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    private fun showEditAddressDialog(address: DataManager.DeliveryAddress) {
        val dialogBinding = DialogAddAddressBinding.inflate(LayoutInflater.from(this))
        
        // Pre-fill form with existing address data
        dialogBinding.etAddressLabel.setText(address.label)
        dialogBinding.actvMunicipality.setText(address.municipality)
        dialogBinding.actvBarangay.setText(address.barangay)
        dialogBinding.etSpecificAddress.setText(address.specificAddress)
        dialogBinding.cbSetAsDefault.isChecked = address.isDefault
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        // Set up municipality dropdown using AddressDataHelper (shared data)
        val municipalities: List<String> = AddressDataHelper.getMunicipalitiesList()
        
        val municipalityAdapter = android.widget.ArrayAdapter<String>(
            this, 
            android.R.layout.simple_dropdown_item_1line, 
            municipalities
        )
        dialogBinding.actvMunicipality.setAdapter(municipalityAdapter)
        
        // Set click listener to show dropdown
        dialogBinding.actvMunicipality.setOnClickListener {
            dialogBinding.actvMunicipality.showDropDown()
        }
        
        // Set up barangay dropdown for current municipality
        updateBarangayList(dialogBinding, address.municipality)
        
        // When municipality is selected, update barangay list
        dialogBinding.actvMunicipality.setOnItemClickListener { _, _, position, _ ->
            val selectedMunicipality = municipalities[position]
            android.util.Log.d("ProfileActivity", "Municipality selected in edit dialog: $selectedMunicipality")
            updateBarangayList(dialogBinding, selectedMunicipality)
        }
        
        // Set up barangay dropdown click listener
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
            
            if (label.isEmpty() || municipality.isEmpty() || barangay.isEmpty() || specificAddress.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            val updatedAddress = address.copy(
                label = label,
                municipality = municipality,
                barangay = barangay,
                specificAddress = specificAddress,
                isDefault = isDefault
            )
            
            DataManager.updateDeliveryAddress(address.id, updatedAddress)
            Toast.makeText(this, "Address updated successfully!", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        
        dialogBinding.btnCancelAddress.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    private fun updateBarangayList(dialogBinding: DialogAddAddressBinding, municipality: String) {
        val barangays: List<String> = getBarangaysForMunicipality(municipality)
        val barangayAdapter = android.widget.ArrayAdapter<String>(
            this, 
            android.R.layout.simple_dropdown_item_1line, 
            barangays
        )
        dialogBinding.actvBarangay.setAdapter(barangayAdapter)
    }
    
    private fun getBarangaysForMunicipality(municipality: String): List<String> {
        return AddressDataHelper.getBarangaysForMunicipality(municipality)
    }
    
    private fun getMunicipalitiesList(): List<String> {
        return AddressDataHelper.getMunicipalitiesList()
    }

    private fun showPaymentMethodsDialog() {
        val dialogBinding = DialogPaymentMethodsBinding.inflate(LayoutInflater.from(this))
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        dialogBinding.btnClosePayment.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }

    private fun showNotificationsDialog() {
        val dialogBinding = DialogNotificationsBinding.inflate(LayoutInflater.from(this))
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        dialogBinding.btnDeviceSettings.setOnClickListener {
            Toast.makeText(this, "Opening device notification settings...", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        
        dialogBinding.btnCloseNotifications.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }

    private fun showHelpSupportDialog() {
        val dialogBinding = DialogHelpSupportBinding.inflate(LayoutInflater.from(this))
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        dialogBinding.btnContactUs.setOnClickListener {
            Toast.makeText(this, "Opening contact options...", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        
        dialogBinding.btnCloseHelp.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }

    private fun showAboutDialog() {
        val dialogBinding = DialogAboutBinding.inflate(LayoutInflater.from(this))
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        dialogBinding.btnCloseAbout.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }

    private fun showLogoutConfirmation() {
        val dialogBinding = DialogLogoutBinding.inflate(LayoutInflater.from(this))
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()
        
        dialogBinding.btnConfirmLogout.setOnClickListener {
            // Save user cart to Firebase and switch to guest cart
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                try {
                    // IMPORTANT: Save cart BEFORE signing out from Firebase
                    // Get UID before signing out
                    val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                    val currentUser = auth.currentUser
                    val uid = currentUser?.uid
                    
                    if (uid != null) {
                        android.util.Log.d("ProfileActivity", "Saving cart for user: $uid before logout")
                        // Force sync current cart to Firebase before logout
                        com.example.hiddencapp.data.managers.DataManager.syncCartBeforeLogout(uid)
                    }
                    
                    // Call onUserLogout which will save cart and switch to guest cart
                    com.example.hiddencapp.data.managers.DataManager.onUserLogout()
                    android.util.Log.d("ProfileActivity", "User cart saved and switched to guest cart")
                } catch (e: Exception) {
                    android.util.Log.e("ProfileActivity", "Error during logout cart save: ${e.message}", e)
                }
                
                // Small delay to ensure cart is saved before signing out
                kotlinx.coroutines.delay(500)
                
                // Sign out from Firebase (but keep data in Firebase - don't clear)
                try {
                    com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                    android.util.Log.d("ProfileActivity", "User signed out from Firebase")
                } catch (e: Exception) {
                    android.util.Log.e("ProfileActivity", "Error signing out: ${e.message}", e)
                }
                
                // Clear only user-specific local data (cart is handled by onUserLogout)
                com.example.hiddencapp.data.managers.DataManager.clearAllData()
                
                // Navigate to login screen on main thread
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    val intent = Intent(this@ProfileActivity, SimpleLoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                    
                    Toast.makeText(this@ProfileActivity, "Logged out successfully!", Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        dialogBinding.btnCancelLogout.setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }
}
