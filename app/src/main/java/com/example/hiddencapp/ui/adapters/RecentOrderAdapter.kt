package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.databinding.ItemRecentOrderBinding
import com.example.hiddencapp.ui.models.Order
import java.text.SimpleDateFormat
import java.util.*

class RecentOrderAdapter : ListAdapter<Order, RecentOrderAdapter.ViewHolder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecentOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemRecentOrderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(order: Order) {
            binding.apply {
                tvOrderNumber.text = order.orderNumber
                tvOrderAddress.text = order.deliveryAddress
                tvOrderAmount.text = order.totalAmount
                tvOrderStatus.text = order.statusDisplayName
                
                // Calculate time ago
                val timeAgo = getTimeAgo(order.createdAt)
                tvOrderTime.text = timeAgo
            }
        }
        
        private fun getTimeAgo(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp
            
            return when {
                diff < 60 * 1000 -> "Just now"
                diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)} minutes ago"
                diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)} hours ago"
                else -> "${diff / (24 * 60 * 60 * 1000)} days ago"
            }
        }
    }

    class Diff : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(oldItem: Order, newItem: Order): Boolean = oldItem.orderNumber == newItem.orderNumber
        override fun areContentsTheSame(oldItem: Order, newItem: Order): Boolean = oldItem == newItem
    }
}












