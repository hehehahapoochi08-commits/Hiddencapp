package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.databinding.ItemMenuItemBinding
import com.example.hiddencapp.ui.models.MenuItem
import com.example.hiddencapp.ui.animations.SpaceshipAnimation
import android.animation.ObjectAnimator
import android.animation.AnimatorSet
import android.view.animation.OvershootInterpolator
import android.view.animation.DecelerateInterpolator
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.load.DataSource
import com.example.hiddencapp.R

class MenuItemAdapter(
    private val onAddToCartClick: (MenuItem) -> Unit,
    private val cartButtonView: android.view.View? = null,
    private val onCartUpdated: () -> Unit = {},
    private val onBuyNowClick: (MenuItem) -> Unit
) : ListAdapter<MenuItem, MenuItemAdapter.MenuItemViewHolder>(MenuItemDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MenuItemViewHolder {
        val binding = ItemMenuItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MenuItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MenuItemViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MenuItemViewHolder(private val binding: ItemMenuItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(menuItem: MenuItem) {
            binding.apply {
                tvItemName.text = menuItem.name
                tvItemDescription.text = menuItem.description
                tvItemPrice.text = menuItem.price
                
                // Set category chip
                if (menuItem.category.isNotEmpty() && menuItem.category.isNotBlank()) {
                    chipCategory.text = menuItem.category
                    chipCategory.visibility = android.view.View.VISIBLE
                    android.util.Log.d("MenuItemAdapter", "Setting category for ${menuItem.name}: ${menuItem.category}")
                } else {
                    chipCategory.visibility = android.view.View.GONE
                    android.util.Log.d("MenuItemAdapter", "No category for ${menuItem.name}, hiding chip")
                }
                
                // Load image - supports base64 strings, URLs, and relative paths
                if (menuItem.imageUrl.isNotEmpty() && menuItem.imageUrl.isNotBlank()) {
                    var imageSource = menuItem.imageUrl.trim()
                    
                    // Check if it's already a data URI (data:image/...)
                    if (imageSource.startsWith("data:image/")) {
                        android.util.Log.d("MenuItemAdapter", "Loading base64 image (data URI) for item: ${menuItem.name}")
                    } 
                    // Check if it's a full URL (http/https)
                    else if (imageSource.startsWith("http://") || imageSource.startsWith("https://")) {
                        android.util.Log.d("MenuItemAdapter", "Loading image from URL: $imageSource for item: ${menuItem.name}")
                    }
                    // Check if it's a raw base64 string (long alphanumeric string without prefix)
                    else if (isRawBase64String(imageSource)) {
                        // Add data URI prefix for raw base64 strings
                        // Try to detect image type, default to jpeg
                        val imageType = detectImageType(imageSource)
                        imageSource = "data:image/$imageType;base64,$imageSource"
                        android.util.Log.d("MenuItemAdapter", "Converted raw base64 to data URI for item: ${menuItem.name}")
                        android.util.Log.d("MenuItemAdapter", "Base64 length: ${menuItem.imageUrl.length}, Image type: $imageType")
                    } else {
                        android.util.Log.w("MenuItemAdapter", "Unknown image format for item: ${menuItem.name}, imageUrl: ${imageSource.take(50)}...")
                    }
                    
                    // Glide can handle base64 strings, URLs, and relative paths directly
                    Glide.with(binding.root.context)
                        .load(imageSource) // Pass base64 string or URL directly
                        .placeholder(R.drawable.restaurant_placeholder) // Show placeholder while loading
                        .error(R.drawable.restaurant_placeholder) // Show placeholder if error
                        .diskCacheStrategy(
                            if (imageSource.startsWith("data:image/")) {
                                // Don't cache base64 strings (they're already in memory)
                                DiskCacheStrategy.NONE
                            } else {
                                // Cache URLs and file paths
                                DiskCacheStrategy.ALL
                            }
                        )
                        .apply(RequestOptions()
                            .centerCrop()
                            .skipMemoryCache(imageSource.startsWith("data:image/")) // Skip memory cache for base64
                        )
                        .listener(object : RequestListener<android.graphics.drawable.Drawable> {
                            override fun onLoadFailed(
                                e: GlideException?,
                                model: Any?,
                                target: Target<android.graphics.drawable.Drawable>,
                                isFirstResource: Boolean
                            ): Boolean {
                                val imageType = if (imageSource.startsWith("data:image/")) "base64 string" else "URL"
                                android.util.Log.e("MenuItemAdapter", "Failed to load image from $imageType: ${imageSource.take(100)}...")
                                android.util.Log.e("MenuItemAdapter", "Error: ${e?.message}")
                                if (e != null) {
                                    android.util.Log.e("MenuItemAdapter", "Exception type: ${e.javaClass.simpleName}")
                                }
                                return false
                            }

                            override fun onResourceReady(
                                resource: android.graphics.drawable.Drawable,
                                model: Any,
                                target: Target<android.graphics.drawable.Drawable>,
                                dataSource: DataSource,
                                isFirstResource: Boolean
                            ): Boolean {
                                val imageType = if (imageSource.startsWith("data:image/")) "base64 string" else "URL"
                                android.util.Log.d("MenuItemAdapter", "Successfully loaded image from $imageType for: ${menuItem.name}")
                                return false
                            }
                        })
                        .into(ivItemImage)
                } else {
                    android.util.Log.w("MenuItemAdapter", "No image URL for item: ${menuItem.name}, using placeholder")
                    // Default placeholder
                    ivItemImage.setImageResource(R.drawable.restaurant_placeholder)
                }
                
                btnAddToCart.setOnClickListener {
                    // Add bounce animation to button
                    animateButtonBounce(btnAddToCart) {
                        // Start spaceship animation after bounce
                        cartButtonView?.let { cartButton ->
                            SpaceshipAnimation.animateSpaceshipToCart(
                                sourceView = btnAddToCart,
                                targetView = cartButton
                            ) {
                                // Animation complete, add to cart
                                onAddToCartClick(menuItem)
                                // Update cart badge immediately
                                onCartUpdated()
                            }
                        } ?: run {
                            // Fallback if cart button not available
                            onAddToCartClick(menuItem)
                            onCartUpdated()
                        }
                    }
                }

                btnBuyNow.setOnClickListener {
                    // Add bounce animation to button
                    animateButtonBounce(btnBuyNow) {
                        // Direct buy now action
                        onBuyNowClick(menuItem)
                    }
                }

                // Rating click listener - show feedback dialog
                llRating.setOnClickListener {
                    try {
                        val context = binding.root.context
                        if (context is android.app.Activity) {
                            val feedbackDialog = com.example.hiddencapp.ui.dialogs.FeedbackDialog(context, menuItem)
                            feedbackDialog.show()
                        } else {
                            android.util.Log.w("MenuItemAdapter", "Context is not an Activity, cannot show dialog")
                            android.widget.Toast.makeText(context, "Unable to show reviews", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("MenuItemAdapter", "Error showing feedback dialog: ${e.message}", e)
                    }
                }
            }
        }
    }

    class MenuItemDiffCallback : DiffUtil.ItemCallback<MenuItem>() {
        override fun areItemsTheSame(oldItem: MenuItem, newItem: MenuItem): Boolean {
            return oldItem.name == newItem.name
        }

        override fun areContentsTheSame(oldItem: MenuItem, newItem: MenuItem): Boolean {
            return oldItem == newItem
        }
    }

    /**
     * Check if a string is a raw base64 encoded image string
     * Base64 strings are typically long alphanumeric strings (with +, /, = characters)
     * and don't start with http://, https://, or data:image/
     */
    private fun isRawBase64String(str: String): Boolean {
        if (str.isEmpty()) return false
        
        // Already has data URI prefix
        if (str.startsWith("data:image/")) return false
        
        // Is a URL
        if (str.startsWith("http://") || str.startsWith("https://")) return false
        
        // Is a file path
        if (str.startsWith("/") || str.contains(".")) {
            // Might be a file path, not base64
            if (str.contains("/") && (str.endsWith(".jpg") || str.endsWith(".png") || 
                str.endsWith(".jpeg") || str.endsWith(".gif") || str.endsWith(".webp"))) {
                return false
            }
        }
        
        // Base64 strings are typically long (at least 100 characters for a small image)
        // and contain only base64 characters: A-Z, a-z, 0-9, +, /, =
        if (str.length < 50) return false
        
        // Check if string contains mostly base64 characters
        val base64Regex = "^[A-Za-z0-9+/=]+$".toRegex()
        val isValidBase64 = base64Regex.matches(str)
        
        // Also check if it's a reasonable length for an image (base64 images are typically 100+ chars)
        return isValidBase64 && str.length >= 50
    }
    
    /**
     * Try to detect image type from base64 string
     * This is a best-guess approach since we can't always determine the exact type
     * Returns "jpeg" by default as most images are JPEG
     */
    private fun detectImageType(base64String: String): String {
        // Try to decode and check magic bytes (first few bytes of decoded data)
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
            
            // Check WebP signature: RIFF...WEBP
            if (decoded.size >= 12 && decoded[0] == 0x52.toByte() && decoded[1] == 0x49.toByte() &&
                decoded[2] == 0x46.toByte() && decoded[3] == 0x46.toByte()) {
                // Check for WEBP in bytes 8-11
                if (decoded[8] == 0x57.toByte() && decoded[9] == 0x45.toByte() &&
                    decoded[10] == 0x42.toByte() && decoded[11] == 0x50.toByte()) {
                    return "webp"
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("MenuItemAdapter", "Error detecting image type: ${e.message}")
        }
        
        // Default to jpeg (most common format)
        return "jpeg"
    }

    private fun animateButtonBounce(button: android.view.View, onComplete: () -> Unit) {
        // Create bounce animation sequence
        val scaleDown = ObjectAnimator.ofFloat(button, "scaleX", 1f, 0.8f)
        val scaleUp = ObjectAnimator.ofFloat(button, "scaleX", 0.8f, 1.1f)
        val scaleNormal = ObjectAnimator.ofFloat(button, "scaleX", 1.1f, 1f)
        
        val scaleDownY = ObjectAnimator.ofFloat(button, "scaleY", 1f, 0.8f)
        val scaleUpY = ObjectAnimator.ofFloat(button, "scaleY", 0.8f, 1.1f)
        val scaleNormalY = ObjectAnimator.ofFloat(button, "scaleY", 1.1f, 1f)
        
        // Set durations
        scaleDown.duration = 100
        scaleUp.duration = 150
        scaleNormal.duration = 100
        
        scaleDownY.duration = 100
        scaleUpY.duration = 150
        scaleNormalY.duration = 100
        
        // Set interpolators
        scaleDown.interpolator = DecelerateInterpolator()
        scaleUp.interpolator = OvershootInterpolator(1.5f)
        scaleNormal.interpolator = DecelerateInterpolator()
        
        scaleDownY.interpolator = DecelerateInterpolator()
        scaleUpY.interpolator = OvershootInterpolator(1.5f)
        scaleNormalY.interpolator = DecelerateInterpolator()
        
        // Create animator set
        val animatorSet = AnimatorSet()
        animatorSet.playTogether(
            scaleDown, scaleUp, scaleNormal,
            scaleDownY, scaleUpY, scaleNormalY
        )
        
        // Add completion listener
        animatorSet.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
                onComplete()
            }
        })
        
        // Start animation
        animatorSet.start()
    }
}
