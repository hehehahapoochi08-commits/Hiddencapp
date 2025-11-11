package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ItemOrderDetailItemBinding
import com.example.hiddencapp.ui.models.CartItem

class OrderItemAdapter : ListAdapter<CartItem, OrderItemAdapter.OrderItemViewHolder>(OrderItemDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderItemViewHolder {
        val binding = ItemOrderDetailItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderItemViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class OrderItemViewHolder(private val binding: ItemOrderDetailItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(cartItem: CartItem) {
            binding.apply {
                tvItemName.text = cartItem.name
                tvItemQuantity.text = "Qty: ${cartItem.quantity}"
                
                // Calculate total price for this item
                val price = cartItem.price.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
                val totalPrice = price * cartItem.quantity
                tvItemPrice.text = "₱${String.format("%.2f", totalPrice)}"
                
                // Load image
                if (cartItem.imageUrl.isNotEmpty() && cartItem.imageUrl.isNotBlank()) {
                    val imageSource = cartItem.imageUrl
                    
                    // Check if it's a base64 string
                    if (imageSource.startsWith("data:image/")) {
                        try {
                            val base64String = imageSource.substring(imageSource.indexOf(",") + 1)
                            val imageBytes = android.util.Base64.decode(base64String, android.util.Base64.DEFAULT)
                            Glide.with(root.context)
                                .load(imageBytes)
                                .diskCacheStrategy(DiskCacheStrategy.NONE)
                                .skipMemoryCache(true)
                                .placeholder(R.drawable.restaurant_placeholder)
                                .error(R.drawable.restaurant_placeholder)
                                .into(ivItemImage)
                        } catch (e: Exception) {
                            android.util.Log.e("OrderItemAdapter", "Error loading base64 image: ${e.message}", e)
                            ivItemImage.setImageResource(cartItem.imageRes.takeIf { it != 0 } ?: R.drawable.restaurant_placeholder)
                        }
                    } else if (imageSource.startsWith("http://") || imageSource.startsWith("https://")) {
                        // Full URL - add timeout and better error handling
                        try {
                            Glide.with(root.context)
                                .load(imageSource)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .placeholder(R.drawable.restaurant_placeholder)
                                .error(R.drawable.restaurant_placeholder)
                                .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                                    override fun onLoadFailed(
                                        e: com.bumptech.glide.load.engine.GlideException?,
                                        model: Any?,
                                        target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                        isFirstResource: Boolean
                                    ): Boolean {
                                        // Silently fail and show placeholder - don't log warnings
                                        android.util.Log.d("OrderItemAdapter", "Image load failed for: $imageSource, showing placeholder")
                                        return false // Let Glide handle the error image
                                    }

                                    override fun onResourceReady(
                                        resource: android.graphics.drawable.Drawable,
                                        model: Any,
                                        target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                        dataSource: com.bumptech.glide.load.DataSource,
                                        isFirstResource: Boolean
                                    ): Boolean {
                                        return false
                                    }
                                })
                                .into(ivItemImage)
                        } catch (e: Exception) {
                            android.util.Log.e("OrderItemAdapter", "Error loading image: ${e.message}", e)
                            ivItemImage.setImageResource(R.drawable.restaurant_placeholder)
                        }
                    } else if (imageSource.startsWith("/")) {
                        // Relative path - construct full URL
                        val baseUrl = "http://192.168.1.14:5000"
                        val fullUrl = "$baseUrl$imageSource"
                        try {
                            Glide.with(root.context)
                                .load(fullUrl)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .timeout(10000) // 10 second timeout
                                .placeholder(R.drawable.restaurant_placeholder)
                                .error(R.drawable.restaurant_placeholder)
                                .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                                    override fun onLoadFailed(
                                        e: com.bumptech.glide.load.engine.GlideException?,
                                        model: Any?,
                                        target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                        isFirstResource: Boolean
                                    ): Boolean {
                                        android.util.Log.d("OrderItemAdapter", "Image load failed for: $fullUrl, showing placeholder")
                                        return false
                                    }

                                    override fun onResourceReady(
                                        resource: android.graphics.drawable.Drawable,
                                        model: Any,
                                        target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                        dataSource: com.bumptech.glide.load.DataSource,
                                        isFirstResource: Boolean
                                    ): Boolean {
                                        return false
                                    }
                                })
                                .into(ivItemImage)
                        } catch (e: Exception) {
                            android.util.Log.e("OrderItemAdapter", "Error loading image: ${e.message}", e)
                            ivItemImage.setImageResource(R.drawable.restaurant_placeholder)
                        }
                    } else {
                        // Try as relative path
                        val baseUrl = "http://192.168.1.14:5000"
                        val fullUrl = "$baseUrl/$imageSource"
                        try {
                            Glide.with(root.context)
                                .load(fullUrl)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .timeout(10000) // 10 second timeout
                                .placeholder(R.drawable.restaurant_placeholder)
                                .error(R.drawable.restaurant_placeholder)
                                .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                                    override fun onLoadFailed(
                                        e: com.bumptech.glide.load.engine.GlideException?,
                                        model: Any?,
                                        target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                        isFirstResource: Boolean
                                    ): Boolean {
                                        android.util.Log.d("OrderItemAdapter", "Image load failed for: $fullUrl, showing placeholder")
                                        return false
                                    }

                                    override fun onResourceReady(
                                        resource: android.graphics.drawable.Drawable,
                                        model: Any,
                                        target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                        dataSource: com.bumptech.glide.load.DataSource,
                                        isFirstResource: Boolean
                                    ): Boolean {
                                        return false
                                    }
                                })
                                .into(ivItemImage)
                        } catch (e: Exception) {
                            android.util.Log.e("OrderItemAdapter", "Error loading image: ${e.message}", e)
                            ivItemImage.setImageResource(R.drawable.restaurant_placeholder)
                        }
                    }
                } else if (cartItem.imageRes != 0) {
                    ivItemImage.setImageResource(cartItem.imageRes)
                } else {
                    ivItemImage.setImageResource(R.drawable.restaurant_placeholder)
                }
            }
        }
    }

    class OrderItemDiffCallback : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem.name == newItem.name
        }

        override fun areContentsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem == newItem
        }
    }
}

