package com.example.hiddencapp.ui.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.view.View
import android.widget.Toast
import com.example.hiddencapp.ui.widgets.DeliveryConfirmationDialog
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.databinding.ActivityRiderListBinding
import com.example.hiddencapp.ui.adapters.RiderOrderAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RiderMyOrdersActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRiderListBinding
    private lateinit var adapter: RiderOrderAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiderListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvTitle.text = "My Active Deliveries"

        adapter = RiderOrderAdapter(
            onPrimaryAction = { order ->
                if (order.status.equals("Out for Delivery", true)) {
                    // Show delivery confirmation modal with camera
                    showDeliveryConfirmationDialog(order.orderNumber)
                } else {
                    DataManager.markPickedUp(order.orderNumber)
                    Toast.makeText(this, "Order ${order.orderNumber} picked up", Toast.LENGTH_SHORT).show()
                    loadData()
                }
            },
            providePrimaryText = { order -> 
                when {
                    order.status.equals("Out for Delivery", true) -> "Mark Delivered"
                    else -> "Mark Picked Up"
                }
            }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        loadData()
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        // Load data in coroutine scope since getMyActiveDeliveries is a suspend function
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val activeOrders = DataManager.getMyActiveDeliveries()
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    adapter.submitList(activeOrders)
                    
                    // Show/hide empty state
                    if (activeOrders.isEmpty()) {
                        binding.emptyState.visibility = View.VISIBLE
                        binding.recyclerView.visibility = View.GONE
                    } else {
                        binding.emptyState.visibility = View.GONE
                        binding.recyclerView.visibility = View.VISIBLE
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("RiderMyOrdersActivity", "Error loading active deliveries: ${e.message}", e)
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    binding.emptyState.visibility = View.VISIBLE
                    binding.recyclerView.visibility = View.GONE
                }
            }
        }
    }

    private fun showDeliveryConfirmationDialog(orderNumber: String) {
        val dialog = DeliveryConfirmationDialog(
            context = this,
            orderNumber = orderNumber,
            onDeliveryConfirmed = { orderNum, imageData ->
                // Mark as delivered with photo
                DataManager.markDelivered(orderNum)
                Toast.makeText(this, "Order $orderNum delivered successfully!", Toast.LENGTH_SHORT).show()
                loadData() // Refresh the list
            }
        )
        dialog.show()
    }
}


