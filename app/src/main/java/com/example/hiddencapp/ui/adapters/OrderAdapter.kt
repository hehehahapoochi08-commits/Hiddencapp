package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ItemOrderBinding
import com.example.hiddencapp.ui.models.Order
import com.example.hiddencapp.data.enums.OrderStatus

class OrderAdapter(
    private val onOrderClick: (Order) -> Unit,
    private val onCancelOrder: (Order) -> Unit = {}
) : ListAdapter<Order, OrderAdapter.OrderViewHolder>(OrderDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    override fun onBindViewHolder(holder: OrderViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads[0] == "status_changed") {
            // Status changed - rebind to update status display
            android.util.Log.d("OrderAdapter", "Status changed for position $position, rebinding...")
            holder.bind(getItem(position))
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    inner class OrderViewHolder(private val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root) {
        private var imageAdapter: OrderImageAdapter? = null
        
        fun updateCancelButtonText(order: Order) {
            // Update only the cancel button text without rebinding the entire item
            // This prevents image reloading and blinking
            if (order.canBeCancelled()) {
                binding.btnCancelOrder.visibility = android.view.View.VISIBLE
                val remainingTime = order.getRemainingCancellationTime()
                val minutes = (remainingTime / (1000 * 60)).toInt()
                val seconds = ((remainingTime % (1000 * 60)) / 1000).toInt()
                binding.btnCancelOrder.text = "Cancel (${minutes}:${String.format("%02d", seconds)})"
            } else {
                binding.btnCancelOrder.visibility = android.view.View.GONE
            }
        }
        
        fun bind(order: Order) {
            binding.apply {
                // Order ID
                tvOrderNumber.text = order.orderNumber
                
                // Date and Time
                tvOrderDate.text = order.orderDate
                tvOrderTime.text = order.orderTime
                
                // Status
                tvOrderStatus.text = order.statusDisplayName
                
                // Get order status enum
                val orderStatus = order.getOrderStatus()
                
                // Set status background based on status
                val statusBackground = when (orderStatus) {
                    OrderStatus.PENDING -> R.drawable.status_pending_background
                    OrderStatus.PROCESSING -> R.drawable.status_processing_background
                    OrderStatus.READY_FOR_PICKUP -> R.drawable.status_ready_pickup_background
                    OrderStatus.OUT_FOR_DELIVERY -> R.drawable.status_out_delivery_background
                    OrderStatus.DELIVERED -> R.drawable.status_delivered_background
                    OrderStatus.CANCELLED -> R.drawable.status_cancelled_background
                    OrderStatus.RETURN_AND_REFUND -> R.drawable.status_return_refund_background
                }
                
                tvOrderStatus.setBackgroundResource(statusBackground)
                
                // Set status text color to blue
                tvOrderStatus.setTextColor(ContextCompat.getColor(root.context, R.color.info))
                
                // Quantity - show total item count
                tvItemCount.text = "${order.itemCount}"
                
                // Price - show total amount
                tvTotalAmount.text = order.totalAmount
                
                // Setup order item images RecyclerView - reuse adapter to prevent image reloading
                if (order.cartItems.isNotEmpty()) {
                    rvOrderItemImages.visibility = android.view.View.VISIBLE
                    
                    // Only create adapter and layout manager once
                    if (imageAdapter == null) {
                        imageAdapter = OrderImageAdapter()
                        rvOrderItemImages.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(
                            root.context,
                            androidx.recyclerview.widget.LinearLayoutManager.HORIZONTAL,
                            false
                        )
                        rvOrderItemImages.adapter = imageAdapter
                    }
                    
                    // Only update list if cart items changed (prevent unnecessary reloads)
                    val currentList = imageAdapter?.currentList ?: emptyList()
                    val newList = order.cartItems
                    if (currentList != newList) {
                        imageAdapter?.submitList(newList)
                    }
                } else {
                    rvOrderItemImages.visibility = android.view.View.GONE
                }
                
                // Show/hide cancel button based on 5-minute timer and pending status
                if (order.canBeCancelled()) {
                    btnCancelOrder.visibility = android.view.View.VISIBLE
                    val remainingTime = order.getRemainingCancellationTime()
                    val minutes = (remainingTime / (1000 * 60)).toInt()
                    val seconds = ((remainingTime % (1000 * 60)) / 1000).toInt()
                    btnCancelOrder.text = "Cancel (${minutes}:${String.format("%02d", seconds)})"
                } else {
                    btnCancelOrder.visibility = android.view.View.GONE
                }
                
                // Set click listeners
                root.setOnClickListener {
                    onOrderClick(order)
                }
                
                btnCancelOrder.setOnClickListener {
                    onCancelOrder(order)
                }
            }
        }
    }

    class OrderDiffCallback : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(oldItem: Order, newItem: Order): Boolean {
            return oldItem.orderNumber == newItem.orderNumber
        }

        override fun areContentsTheSame(oldItem: Order, newItem: Order): Boolean {
            // Compare all fields except createdAt (which changes over time for timer)
            // This prevents unnecessary rebinding when only timer changes
            return oldItem.orderNumber == newItem.orderNumber &&
                   oldItem.status == newItem.status &&
                   oldItem.totalAmount == newItem.totalAmount &&
                   oldItem.orderDate == newItem.orderDate &&
                   oldItem.orderTime == newItem.orderTime &&
                   oldItem.itemCount == newItem.itemCount &&
                   oldItem.deliveryAddress == newItem.deliveryAddress &&
                   oldItem.paymentMethod == newItem.paymentMethod &&
                   oldItem.cartItems == newItem.cartItems &&
                   oldItem.municipality == newItem.municipality &&
                   oldItem.barangay == newItem.barangay &&
                   oldItem.specificAddress == newItem.specificAddress &&
                   oldItem.customerName == newItem.customerName &&
                   oldItem.customerPhone == newItem.customerPhone &&
                   oldItem.customerEmail == newItem.customerEmail
        }
    }
}
