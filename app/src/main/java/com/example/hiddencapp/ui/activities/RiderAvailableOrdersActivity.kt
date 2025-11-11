package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.databinding.ActivityRiderListBinding
import com.example.hiddencapp.models.Order as FirebaseOrder
import com.example.hiddencapp.ui.adapters.RiderOrderAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RiderAvailableOrdersActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRiderListBinding
    private lateinit var adapter: RiderOrderAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiderListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvTitle.text = "Available Orders"

        adapter = RiderOrderAdapter(
            onPrimaryAction = { order ->
                // Accept the order
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        DataManager.assignOrderToCurrentRider(order.orderNumber)
                        DataManager.markPickedUp(order.orderNumber)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@RiderAvailableOrdersActivity, "Successfully accepted order ${order.orderNumber}", Toast.LENGTH_SHORT).show()
                            loadData()
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@RiderAvailableOrdersActivity, "Error accepting order: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            onSecondaryAction = { order ->
                // Mark as delivered with camera
                openDeliveryConfirmation(order)
            },
            providePrimaryText = { _ -> "Accept" },
            provideSecondaryText = { _ -> "Mark Delivered" }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        loadData()
    }

    private fun loadData() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val list = DataManager.getAvailablePickupOrders()
                withContext(Dispatchers.Main) {
                    adapter.submitList(list)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    adapter.submitList(emptyList())
                    Toast.makeText(this@RiderAvailableOrdersActivity, "Failed to load orders: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun openDeliveryConfirmation(order: com.example.hiddencapp.ui.models.Order) {
        // Convert UI order to Firebase order format
        val firebaseOrder = FirebaseOrder(
            id = order.orderNumber,
            customerId = "customer_${order.orderNumber}",
            customerName = "Customer", // UI Order model doesn't have customerName field
            items = emptyList(), // You can populate this from cart data
            totalAmount = order.totalAmount.toDoubleOrNull() ?: 0.0,
            status = "out_for_delivery",
            orderType = "delivery",
            deliveryAddress = order.deliveryAddress,
            riderId = "current_rider",
            riderName = "Current Rider"
        )
        
        val intent = Intent(this, DeliveryConfirmationActivity::class.java)
        intent.putExtra("order", firebaseOrder as android.os.Parcelable)
        startActivity(intent)
    }
}
























