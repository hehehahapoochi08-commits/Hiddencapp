package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ItemOrderImageBinding
import com.example.hiddencapp.ui.models.CartItem

class OrderImageAdapter : ListAdapter<CartItem, OrderImageAdapter.OrderImageViewHolder>(OrderImageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderImageViewHolder {
        val binding = ItemOrderImageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderImageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderImageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class OrderImageViewHolder(private val binding: ItemOrderImageBinding) : RecyclerView.ViewHolder(binding.root) {
        private var currentImageUrl: String? = null
        
        fun bind(cartItem: CartItem) {
            // Prevent reloading if same image URL is already loaded
            val imageUrl = if (cartItem.imageUrl.isNotEmpty() && cartItem.imageUrl.isNotBlank()) {
                cartItem.imageUrl
            } else {
                null
            }
            
            // Skip reload if same image is already loaded
            if (currentImageUrl == imageUrl && imageUrl != null) {
                return
            }
            
            currentImageUrl = imageUrl
            
            // Load image
            if (imageUrl != null && imageUrl.isNotBlank()) {
                var imageSource = cartItem.imageUrl.trim()
                
                // Check if it's already a data URI (data:image/...)
                if (imageSource.startsWith("data:image/")) {
                    // Already a data URI, use as-is
                    android.util.Log.d("OrderImageAdapter", "Loading base64 image (data URI) for item: ${cartItem.name}")
                } 
                // Check if it's a full URL (http/https)
                else if (imageSource.startsWith("http://") || imageSource.startsWith("https://")) {
                    android.util.Log.d("OrderImageAdapter", "Loading image from URL: $imageSource for item: ${cartItem.name}")
                }
                // Check if it's a raw base64 string (long alphanumeric string without prefix)
                else if (isRawBase64String(imageSource)) {
                    // Add data URI prefix for raw base64 strings
                    val imageType = detectImageType(imageSource)
                    imageSource = "data:image/$imageType;base64,$imageSource"
                    android.util.Log.d("OrderImageAdapter", "Converted raw base64 to data URI for item: ${cartItem.name}")
                }
                
                // Load image using Glide (supports data URIs, URLs, and file paths)
                try {
                    Glide.with(binding.root.context)
                        .load(imageSource)
                        .placeholder(R.drawable.restaurant_placeholder)
                        .error(R.drawable.restaurant_placeholder)
                        .diskCacheStrategy(
                            if (imageSource.startsWith("data:image/")) {
                                DiskCacheStrategy.NONE // Don't cache base64 strings
                            } else {
                                DiskCacheStrategy.ALL // Cache URLs and file paths
                            }
                        )
                        .skipMemoryCache(imageSource.startsWith("data:image/")) // Skip memory cache for base64
                        .dontAnimate() // Prevent animation that causes blinking
                        .into(binding.ivOrderItemImage)
                } catch (e: Exception) {
                    android.util.Log.e("OrderImageAdapter", "Error loading image: ${e.message}", e)
                    binding.ivOrderItemImage.setImageResource(cartItem.imageRes.takeIf { it != 0 } ?: R.drawable.restaurant_placeholder)
                }
            } else if (cartItem.imageRes != 0) {
                binding.ivOrderItemImage.setImageResource(cartItem.imageRes)
            } else {
                binding.ivOrderItemImage.setImageResource(R.drawable.restaurant_placeholder)
            }
        }
    }

    class OrderImageDiffCallback : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem.name == newItem.name
        }

        override fun areContentsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem == newItem
        }
    }
    
    /**
     * Check if a string is a raw base64 string (without data URI prefix)
     * Raw base64 strings are typically long alphanumeric strings
     */
    private fun isRawBase64String(str: String): Boolean {
        if (str.isEmpty() || str.length < 100) {
            return false // Base64 images are typically much longer
        }
        
        // Remove whitespace
        val cleaned = str.replace("\\s".toRegex(), "")
        
        // Check if it contains only base64 characters (A-Z, a-z, 0-9, +, /, =)
        val base64Pattern = "^[A-Za-z0-9+/=]+$".toRegex()
        if (!cleaned.matches(base64Pattern)) {
            return false
        }
        
        // Check if it doesn't start with common prefixes
        val lower = cleaned.lowercase()
        if (lower.startsWith("http://") || 
            lower.startsWith("https://") || 
            lower.startsWith("data:image/") ||
            lower.startsWith("/") ||
            lower.startsWith("file://")) {
            return false
        }
        
        // If it's a long string of base64 characters, it's likely a raw base64 image
        return cleaned.length > 100
    }
    
    /**
     * Detect image type from base64 string by checking for common image signatures
     * Returns: "jpeg", "png", "gif", "webp", or "jpeg" as default
     */
    private fun detectImageType(base64String: String): String {
        try {
            // Decode first few bytes to detect image type
            val bytes = android.util.Base64.decode(base64String.take(100), android.util.Base64.DEFAULT)
            
            // Check for PNG signature: 89 50 4E 47
            if (bytes.size >= 4 && bytes[0].toInt() == 0x89 && bytes[1].toInt() == 0x50 && 
                bytes[2].toInt() == 0x4E && bytes[3].toInt() == 0x47) {
                return "png"
            }
            
            // Check for JPEG signature: FF D8 FF
            if (bytes.size >= 3 && bytes[0].toInt() == 0xFF && bytes[1].toInt() == 0xD8 && bytes[2].toInt() == 0xFF) {
                return "jpeg"
            }
            
            // Check for GIF signature: 47 49 46 38
            if (bytes.size >= 4 && bytes[0].toInt() == 0x47 && bytes[1].toInt() == 0x49 && 
                bytes[2].toInt() == 0x46 && bytes[3].toInt() == 0x38) {
                return "gif"
            }
            
            // Check for WebP signature: RIFF...WEBP
            if (bytes.size >= 12 && 
                bytes[0].toInt() == 0x52 && bytes[1].toInt() == 0x49 && 
                bytes[2].toInt() == 0x46 && bytes[3].toInt() == 0x46 &&
                bytes[8].toInt() == 0x57 && bytes[9].toInt() == 0x45 && 
                bytes[10].toInt() == 0x42 && bytes[11].toInt() == 0x50) {
                return "webp"
            }
        } catch (e: Exception) {
            android.util.Log.w("OrderImageAdapter", "Error detecting image type: ${e.message}")
        }
        
        // Default to jpeg if detection fails
        return "jpeg"
    }
}

