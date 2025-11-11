package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ItemCartItemBinding
import com.example.hiddencapp.ui.models.CartItem
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions

class CartItemAdapter(
    private val onQuantityChanged: (CartItem, Int) -> Unit,
    private val onRemoveItem: (CartItem) -> Unit
) : ListAdapter<CartItem, CartItemAdapter.CartItemViewHolder>(CartItemDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartItemViewHolder {
        val binding = ItemCartItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CartItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartItemViewHolder, position: Int) {
        holder.bind(getItem(position))
        
        // Add entrance animation
        val animation = AnimationUtils.loadAnimation(holder.itemView.context, R.anim.slide_in_right)
        holder.itemView.startAnimation(animation)
    }

    inner class CartItemViewHolder(private val binding: ItemCartItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(cartItem: CartItem) {
            binding.apply {
                tvItemName.text = cartItem.name
                tvItemDescription.text = cartItem.description
                tvItemPrice.text = cartItem.price
                tvItemCategory.text = cartItem.category
                
                // Load image from URL using Glide - supports raw base64 strings
                if (cartItem.imageUrl.isNotEmpty() && cartItem.imageUrl.isNotBlank()) {
                    try {
                        var imageSource = cartItem.imageUrl.trim()
                        
                        // Convert raw base64 to data URI if needed
                        if (!imageSource.startsWith("data:image/") && 
                            !imageSource.startsWith("http://") && 
                            !imageSource.startsWith("https://") &&
                            isRawBase64String(imageSource)) {
                            val imageType = detectImageType(imageSource)
                            imageSource = "data:image/$imageType;base64,$imageSource"
                        }
                        
                        Glide.with(binding.root.context)
                            .load(imageSource)
                            .placeholder(R.drawable.restaurant_placeholder)
                            .error(R.drawable.restaurant_placeholder)
                            .diskCacheStrategy(
                                if (imageSource.startsWith("data:image/")) {
                                    DiskCacheStrategy.NONE
                                } else {
                                    DiskCacheStrategy.ALL
                                }
                            )
                            .apply(RequestOptions()
                                .centerCrop()
                                .skipMemoryCache(imageSource.startsWith("data:image/"))
                            )
                            .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                                override fun onLoadFailed(
                                    e: com.bumptech.glide.load.engine.GlideException?,
                                    model: Any?,
                                    target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                                    isFirstResource: Boolean
                                ): Boolean {
                                    // Silently fail and show placeholder - don't log warnings
                                    android.util.Log.d("CartItemAdapter", "Image load failed for: ${cartItem.imageUrl.take(50)}..., showing placeholder")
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
                        android.util.Log.e("CartItemAdapter", "Error loading image: ${e.message}", e)
                        ivItemImage.setImageResource(R.drawable.restaurant_placeholder)
                    }
                } else if (cartItem.imageRes != 0) {
                    ivItemImage.setImageResource(cartItem.imageRes)
                } else {
                    ivItemImage.setImageResource(R.drawable.restaurant_placeholder)
                }
                
                // Update quantity
                tvQuantity.text = cartItem.quantity.toString()
                
                // Calculate total price for this item
                val price = cartItem.price.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
                val totalPrice = price * cartItem.quantity
                tvTotalPrice.text = "₱${String.format("%.2f", totalPrice)}"
                
                // Quantity controls with animations - Allow infinite decrease
                btnDecrease.setOnClickListener {
                    // Add button press animation
                    btnDecrease.animate()
                        .scaleX(0.9f)
                        .scaleY(0.9f)
                        .setDuration(100)
                        .withEndAction {
                            btnDecrease.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100)
                                .start()
                        }
                        .start()
                    
                    // Always allow decrease - if quantity becomes 0, item will be removed
                    onQuantityChanged(cartItem, cartItem.quantity - 1)
                }
                
                btnIncrease.setOnClickListener {
                    // Add button press animation
                    btnIncrease.animate()
                        .scaleX(0.9f)
                        .scaleY(0.9f)
                        .setDuration(100)
                        .withEndAction {
                            btnIncrease.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100)
                                .start()
                        }
                        .start()
                    
                    // No limit - allow unlimited increase
                    onQuantityChanged(cartItem, cartItem.quantity + 1)
                }
                
                // Remove item with confirmation animation
                btnRemove.setOnClickListener {
                    // Add shake animation for confirmation
                    btnRemove.animate()
                        .translationX(-10f)
                        .setDuration(50)
                        .withEndAction {
                            btnRemove.animate()
                                .translationX(10f)
                                .setDuration(50)
                                .withEndAction {
                                    btnRemove.animate()
                                        .translationX(0f)
                                        .setDuration(50)
                                        .withEndAction {
                                            onRemoveItem(cartItem)
                                        }
                                        .start()
                                }
                                .start()
                        }
                        .start()
                }
                
                // Update button states - no limits, always enabled
                btnDecrease.isEnabled = true
                btnDecrease.alpha = 1.0f
                
                btnIncrease.isEnabled = true
                btnIncrease.alpha = 1.0f
            }
        }
    }

    class CartItemDiffCallback : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem.name == newItem.name
        }

        override fun areContentsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem == newItem
        }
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
            
            // Check PNG signature: 89 50 4E 47
            if (decoded[0] == 0x89.toByte() && decoded[1] == 0x50.toByte() && 
                decoded[2] == 0x4E.toByte() && decoded[3] == 0x47.toByte()) {
                return "png"
            }
            
            // Check JPEG signature: FF D8 FF
            if (decoded[0] == 0xFF.toByte() && decoded[1] == 0xD8.toByte() && 
                decoded[2] == 0xFF.toByte()) {
                return "jpeg"
            }
            
            // Check GIF signature: 47 49 46 38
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
            android.util.Log.w("CartItemAdapter", "Error detecting image type: ${e.message}")
        }
        return "jpeg"
    }
}
