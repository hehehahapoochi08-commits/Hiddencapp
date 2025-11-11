package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.databinding.ItemPromoBinding
import com.example.hiddencapp.models.Promo
import com.example.hiddencapp.ui.dialogs.PromoDetailsDialog
import java.text.SimpleDateFormat
import java.util.*

class PromoAdapter(
    private val activity: FragmentActivity? = null
) : ListAdapter<Promo, PromoAdapter.PromoViewHolder>(PromoDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PromoViewHolder {
        val binding = ItemPromoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PromoViewHolder(binding, activity)
    }

    override fun onBindViewHolder(holder: PromoViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PromoViewHolder(
        private val binding: ItemPromoBinding,
        private val activity: FragmentActivity?
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(promo: Promo) {
            binding.apply {
                // Check promo type
                val promoTypeLower = promo.promo_type.lowercase()
                val isBuy1Get1 = promoTypeLower == "buy1get1"
                val isFreeDelivery = promoTypeLower == "free_delivery"
                
                if (isBuy1Get1) {
                    // Show Buy 1 Get 1 special layout
                    regularPromoLayout.visibility = android.view.View.GONE
                    freeDeliveryLayout.visibility = android.view.View.GONE
                    buy1get1Layout.visibility = android.view.View.VISIBLE
                    
                    // Set card background to white since we have custom background
                    root.setCardBackgroundColor(android.graphics.Color.WHITE)
                    root.cardElevation = 8f
                    
                    // Text is already set in XML layout, no need to set programmatically
                } else if (isFreeDelivery) {
                    // Show Free Delivery special layout
                    regularPromoLayout.visibility = android.view.View.GONE
                    buy1get1Layout.visibility = android.view.View.GONE
                    freeDeliveryLayout.visibility = android.view.View.VISIBLE
                    
                    // Set card background to white since we have custom background
                    root.setCardBackgroundColor(android.graphics.Color.WHITE)
                    root.cardElevation = 8f
                    
                    // Set valid until text
                    val validUntil = if (promo.end_date.isNotEmpty()) {
                        try {
                            val formats = listOf(
                                "yyyy-MM-dd'T'HH:mm:ss",
                                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                                "yyyy-MM-dd HH:mm:ss",
                                "yyyy-MM-dd",
                                "MM/dd/yyyy",
                                "dd/MM/yyyy"
                            )
                            
                            var endDate: Date? = null
                            for (format in formats) {
                                try {
                                    val dateFormat = SimpleDateFormat(format, Locale.getDefault())
                                    endDate = dateFormat.parse(promo.end_date)
                                    if (endDate != null) break
                                } catch (e: Exception) {}
                            }
                            
                            if (endDate != null) {
                                val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                                "Until ${timeFormat.format(endDate)}"
                            } else {
                                "Ongoing"
                            }
                        } catch (e: Exception) {
                            "Ongoing"
                        }
                    } else {
                        "Ongoing"
                    }
                    freeDeliveryValidUntil.text = validUntil
                } else {
                    // Show regular layout
                    regularPromoLayout.visibility = android.view.View.VISIBLE
                    buy1get1Layout.visibility = android.view.View.GONE
                    freeDeliveryLayout.visibility = android.view.View.GONE
                    
                    // Only show promo type badge
                    promoType.text = promo.getPromoTypeDisplay()

                    // Set colors based on promo type
                    val (chipColor, discountColor, cardColor) = when (promoTypeLower) {
                        "percentage_off" -> Triple(
                            android.graphics.Color.parseColor("#F44336"), // Red
                            android.graphics.Color.parseColor("#F44336"),
                            android.graphics.Color.parseColor("#FFEBEE") // Light red background
                        )
                        "fixed_discount" -> Triple(
                            android.graphics.Color.parseColor("#2196F3"), // Blue
                            android.graphics.Color.parseColor("#2196F3"),
                            android.graphics.Color.parseColor("#E3F2FD") // Light blue background
                        )
                        "minimum_purchase" -> Triple(
                            android.graphics.Color.parseColor("#9C27B0"), // Purple
                            android.graphics.Color.parseColor("#9C27B0"),
                            android.graphics.Color.parseColor("#F3E5F5") // Light purple background
                        )
                        else -> Triple(
                            android.graphics.Color.parseColor("#4CAF50"), // Default green
                            android.graphics.Color.parseColor("#4CAF50"),
                            android.graphics.Color.parseColor("#FFFFFF") // White background
                        )
                    }

                    // Apply colors
                    promoType.setChipBackgroundColorResource(android.R.color.transparent)
                    promoType.chipBackgroundColor = android.content.res.ColorStateList.valueOf(chipColor)
                    promoDiscount.setTextColor(discountColor)
                    // Set card background color - CardView uses setCardBackgroundColor with int
                    root.setCardBackgroundColor(cardColor)

                    // Discount value
                    val discountText = when (promoTypeLower) {
                        "percentage_off" -> "${promo.discount_value.toInt()}% OFF"
                        "fixed_discount" -> "₱${String.format("%.2f", promo.discount_value)} OFF"
                        "minimum_purchase" -> "Min: ₱${String.format("%.2f", promo.min_purchase)}"
                        else -> promo.getPromoTypeDisplay()
                    }
                    promoDiscount.text = discountText

                    // Valid until
                    val validUntil = if (promo.end_date.isNotEmpty()) {
                        try {
                            val formats = listOf(
                                "yyyy-MM-dd'T'HH:mm:ss",
                                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                                "yyyy-MM-dd HH:mm:ss",
                                "yyyy-MM-dd",
                                "MM/dd/yyyy",
                                "dd/MM/yyyy"
                            )
                            
                            var endDate: Date? = null
                            for (format in formats) {
                                try {
                                    val dateFormat = SimpleDateFormat(format, Locale.getDefault())
                                    endDate = dateFormat.parse(promo.end_date)
                                    if (endDate != null) break
                                } catch (e: Exception) {}
                            }
                            
                            if (endDate != null) {
                                val displayFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
                                "Until ${displayFormat.format(endDate)}"
                            } else {
                                "Ongoing"
                            }
                        } catch (e: Exception) {
                            "Ongoing"
                        }
                    } else {
                        "Ongoing"
                    }
                    promoValidUntil.text = validUntil
                }

                // Click listener - entire card is clickable
                root.setOnClickListener {
                    activity?.let {
                        val dialog = PromoDetailsDialog.newInstance(promo)
                        dialog.setOnShopNowClickListener {
                            // Navigate to menu or handle shop now action
                            // You can add navigation logic here
                        }
                        dialog.show(it.supportFragmentManager, "PromoDetailsDialog")
                    }
                }
            }
        }
    }

    class PromoDiffCallback : DiffUtil.ItemCallback<Promo>() {
        override fun areItemsTheSame(oldItem: Promo, newItem: Promo): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Promo, newItem: Promo): Boolean {
            return oldItem == newItem
        }
    }
}
