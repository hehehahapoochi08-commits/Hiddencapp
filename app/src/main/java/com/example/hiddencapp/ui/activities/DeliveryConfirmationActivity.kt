package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.databinding.ActivityDeliveryConfirmationBinding
import com.example.hiddencapp.models.Order
import com.example.hiddencapp.ui.widgets.DeliveryConfirmationDialog

class DeliveryConfirmationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDeliveryConfirmationBinding
    private var order: Order? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeliveryConfirmationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get order from intent (Order is Parcelable)
        @Suppress("DEPRECATION")
        order = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("order", com.example.hiddencapp.models.Order::class.java)
        } else {
            intent.getParcelableExtra<com.example.hiddencapp.models.Order>("order")
        }

        if (order == null) {
            Toast.makeText(this, "Order not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupUI()
        setupClickListeners()
    }

    private fun setupUI() {
        order?.let { order ->
            binding.tvOrderId.text = "Order #${order.id}"
            binding.tvCustomerName.text = "Customer: ${order.customerName}"
            binding.tvDeliveryAddress.text = "Address: ${order.deliveryAddress}"
            binding.tvTotalAmount.text = "Total: ₱${String.format("%.2f", order.totalAmount)}"
            
            // Display order items
            val itemsText = order.items.joinToString("\n") { item ->
                "${item.quantity}x ${item.menuItemName} - ₱${String.format("%.2f", item.price)}"
            }
            binding.tvOrderItems.text = if (itemsText.isNotEmpty()) itemsText else "No items"
        }
    }

    private fun setupClickListeners() {
        binding.btnTakePhoto.setOnClickListener {
            order?.let { order ->
                showDeliveryConfirmationDialog(order.id)
            }
        }

        binding.btnCancel.setOnClickListener {
            finish()
        }

        binding.btnMarkDelivered.setOnClickListener {
            order?.let { order ->
                // Mark as delivered without photo for now
                DataManager.markDelivered(order.id)
                Toast.makeText(this, "Order ${order.id} marked as delivered", Toast.LENGTH_SHORT).show()
                
                // Navigate back to rider dashboard
                val intent = Intent(this, RiderDashboardActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
                finish()
            }
        }
    }

    private fun showDeliveryConfirmationDialog(orderNumber: String) {
        val dialog = DeliveryConfirmationDialog(
            context = this,
            orderNumber = orderNumber,
            onDeliveryConfirmed = { orderId, _ ->
                // Mark order as delivered with photo
                DataManager.markDelivered(orderId)
                Toast.makeText(this, "Order $orderId marked as delivered", Toast.LENGTH_SHORT).show()
                
                // Enable mark delivered button
                binding.btnMarkDelivered.isEnabled = true
            }
        )
        dialog.show()
    }
}
