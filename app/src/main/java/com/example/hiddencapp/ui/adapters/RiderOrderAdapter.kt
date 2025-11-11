package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.databinding.ItemRiderOrderBinding
import com.example.hiddencapp.ui.models.Order

class RiderOrderAdapter(
    private val onPrimaryAction: (Order) -> Unit,
    private val onSecondaryAction: ((Order) -> Unit)? = null,
    private val providePrimaryText: (Order) -> String,
    private val provideSecondaryText: ((Order) -> String)? = null
) : ListAdapter<Order, RiderOrderAdapter.ViewHolder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRiderOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemRiderOrderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(order: Order) {
            // Order Number
            binding.tvOrderNumber.text = order.orderNumber
            
            // Status
            binding.tvStatus.text = order.statusDisplayName
            
            // Status Badge
            val statusLower = order.status.lowercase()
            binding.tvStatusBadge.text = when {
                statusLower.contains("pending") -> "PENDING"
                statusLower.contains("processing") || statusLower.contains("preparing") -> "PROCESSING"
                statusLower.contains("ready") -> "READY"
                statusLower.contains("out_for_delivery") || statusLower.contains("out for delivery") -> "IN TRANSIT"
                statusLower.contains("delivered") -> "DELIVERED"
                statusLower.contains("cancelled") -> "CANCELLED"
                else -> order.status.uppercase()
            }
            
            // Set status badge background color and text color
            val (statusBgRes, statusTextColor) = when {
                statusLower.contains("pending") -> Pair(
                    com.example.hiddencapp.R.drawable.status_pending_background,
                    binding.root.context.getColor(com.example.hiddencapp.R.color.warning)
                )
                statusLower.contains("processing") || statusLower.contains("preparing") -> Pair(
                    com.example.hiddencapp.R.drawable.status_processing_background,
                    binding.root.context.getColor(com.example.hiddencapp.R.color.info)
                )
                statusLower.contains("ready") -> Pair(
                    com.example.hiddencapp.R.drawable.status_ready_pickup_background,
                    binding.root.context.getColor(com.example.hiddencapp.R.color.info)
                )
                statusLower.contains("out_for_delivery") || statusLower.contains("out for delivery") -> Pair(
                    com.example.hiddencapp.R.drawable.status_out_delivery_background,
                    binding.root.context.getColor(com.example.hiddencapp.R.color.info)
                )
                statusLower.contains("delivered") -> Pair(
                    com.example.hiddencapp.R.drawable.status_delivered_background,
                    binding.root.context.getColor(com.example.hiddencapp.R.color.success)
                )
                statusLower.contains("cancelled") -> Pair(
                    com.example.hiddencapp.R.drawable.status_cancelled_background,
                    binding.root.context.getColor(com.example.hiddencapp.R.color.error)
                )
                else -> Pair(
                    com.example.hiddencapp.R.drawable.status_pending_background,
                    binding.root.context.getColor(com.example.hiddencapp.R.color.text_secondary)
                )
            }
            binding.tvStatusBadge.setBackgroundResource(statusBgRes)
            binding.tvStatusBadge.setTextColor(statusTextColor)
            
            // Delivery Address
            val fullAddress = if (order.deliveryAddress.isNotEmpty()) {
                order.deliveryAddress
            } else {
                "${order.municipality}, ${order.barangay}, ${order.specificAddress}".trim(',', ' ')
            }
            binding.tvAddress.text = fullAddress.ifEmpty { "No address provided" }
            
            // Customer Name
            binding.tvCustomerName.text = order.customerName.ifEmpty { "Customer" }
            
            // Total Amount
            binding.tvTotalAmount.text = order.totalAmount
            
            // Item Count
            val itemCount = order.itemCount
            binding.tvItemCount.text = "${if (itemCount == 1) "Item" else "Items"}: $itemCount"
            
            // Primary button
            binding.btnPrimary.text = providePrimaryText(order)
            binding.btnPrimary.setOnClickListener { onPrimaryAction(order) }
            
            // Update button color based on action
            when {
                providePrimaryText(order).contains("Delivered", ignoreCase = true) -> {
                    binding.btnPrimary.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        binding.root.context.getColor(com.example.hiddencapp.R.color.success)
                    ))
                }
                providePrimaryText(order).contains("Picked Up", ignoreCase = true) -> {
                    binding.btnPrimary.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        binding.root.context.getColor(com.example.hiddencapp.R.color.info)
                    ))
                }
                else -> {
                    binding.btnPrimary.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        binding.root.context.getColor(com.example.hiddencapp.R.color.success)
                    ))
                }
            }
            
            // Secondary button (if provided)
            onSecondaryAction?.let { action ->
                provideSecondaryText?.let { textProvider ->
                    binding.btnSecondary.visibility = android.view.View.VISIBLE
                    binding.btnSecondary.text = textProvider(order)
                    binding.btnSecondary.setOnClickListener { action(order) }
                } ?: run {
                    binding.btnSecondary.visibility = android.view.View.GONE
                }
            } ?: run {
                binding.btnSecondary.visibility = android.view.View.GONE
            }
        }
    }

    class Diff : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(oldItem: Order, newItem: Order): Boolean = oldItem.orderNumber == newItem.orderNumber
        override fun areContentsTheSame(oldItem: Order, newItem: Order): Boolean = oldItem == newItem
    }
}





















