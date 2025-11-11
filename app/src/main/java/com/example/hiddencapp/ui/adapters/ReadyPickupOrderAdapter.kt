package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.databinding.ItemReadyPickupOrderBinding
import com.example.hiddencapp.ui.models.Order

class ReadyPickupOrderAdapter(
    private val onAccept: (Order) -> Unit
) : ListAdapter<Order, ReadyPickupOrderAdapter.ViewHolder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemReadyPickupOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemReadyPickupOrderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(order: Order) {
            // Order ID
            binding.tvOrderNumber.text = order.orderNumber
            
            // Customer Name
            binding.tvCustomerName.text = order.customerName.ifEmpty { "Customer" }
            
            // Delivery Address
            val fullAddress = if (order.deliveryAddress.isNotEmpty()) {
                order.deliveryAddress
            } else {
                "${order.municipality}, ${order.barangay}, ${order.specificAddress}".trim(',', ' ')
            }
            binding.tvDeliveryAddress.text = fullAddress.ifEmpty { "No address" }
            
            // Item Count
            val itemCount = order.itemCount
            binding.tvItemCount.text = "${if (itemCount == 1) "Item" else "Items"}: $itemCount"
            
            // Total Price
            binding.tvTotalPrice.text = order.totalAmount
            
            // Commission (default ₱20.00, can be calculated from totalAmount if needed)
            val commission = calculateCommission(order.totalAmount)
            binding.tvCommission.text = "₱${String.format("%.2f", commission)}"
            
            // Accept Button
            binding.btnAccept.setOnClickListener {
                onAccept(order)
            }
        }
        
        private fun calculateCommission(totalAmount: String): Double {
            // Extract numeric value from totalAmount string (e.g., "₱1,240.00" -> 1240.0)
            val numericValue = totalAmount
                .replace("₱", "")
                .replace(",", "")
                .toDoubleOrNull() ?: 0.0
            
            // Calculate commission as 10% of order total (matching getRiderEarnings logic)
            val commission = numericValue * 0.10
            
            // Minimum commission is ₱20.00
            return maxOf(commission, 20.0)
        }
    }

    class Diff : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(oldItem: Order, newItem: Order): Boolean = 
            oldItem.orderNumber == newItem.orderNumber
        override fun areContentsTheSame(oldItem: Order, newItem: Order): Boolean = 
            oldItem == newItem
    }
}

