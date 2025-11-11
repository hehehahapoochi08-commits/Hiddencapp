package com.example.hiddencapp.ui.dialogs

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.fragment.app.DialogFragment
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.DialogPromoDetailsBinding
import com.example.hiddencapp.models.Promo
import java.text.SimpleDateFormat
import java.util.*

class PromoDetailsDialog : DialogFragment() {

    private var _binding: DialogPromoDetailsBinding? = null
    private val binding get() = _binding!!
    
    private var promo: Promo? = null
    private var onShopNowClickListener: (() -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogPromoDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        promo?.let { displayPromo(it) }

        binding.btnClosePromo.setOnClickListener {
            dismiss()
        }

        binding.btnClosePromoDetails.setOnClickListener {
            dismiss()
        }

        binding.btnShopNowPromo.setOnClickListener {
            onShopNowClickListener?.invoke()
            dismiss()
        }
    }

    private fun displayPromo(promo: Promo) {
        binding.apply {
            // Get colors based on promo type (matching card colors)
            val colors = when (promo.promo_type.lowercase()) {
                "buy1get1" -> listOf(
                    android.graphics.Color.parseColor("#FF9800"), // Orange - chip
                    android.graphics.Color.parseColor("#FF9800"), // Orange - discount
                    android.graphics.Color.parseColor("#FFF3E0"), // Light orange - background
                    android.graphics.Color.parseColor("#FF9800")  // Orange - button
                )
                "free_delivery" -> listOf(
                    android.graphics.Color.parseColor("#4CAF50"), // Green - chip
                    android.graphics.Color.parseColor("#4CAF50"), // Green - discount
                    android.graphics.Color.parseColor("#E8F5E9"), // Light green - background
                    android.graphics.Color.parseColor("#4CAF50")  // Green - button
                )
                "percentage_off" -> listOf(
                    android.graphics.Color.parseColor("#F44336"), // Red - chip
                    android.graphics.Color.parseColor("#F44336"), // Red - discount
                    android.graphics.Color.parseColor("#FFEBEE"), // Light red - background
                    android.graphics.Color.parseColor("#F44336")  // Red - button
                )
                "fixed_discount" -> listOf(
                    android.graphics.Color.parseColor("#2196F3"), // Blue - chip
                    android.graphics.Color.parseColor("#2196F3"), // Blue - discount
                    android.graphics.Color.parseColor("#E3F2FD"), // Light blue - background
                    android.graphics.Color.parseColor("#2196F3")  // Blue - button
                )
                "minimum_purchase" -> listOf(
                    android.graphics.Color.parseColor("#9C27B0"), // Purple - chip
                    android.graphics.Color.parseColor("#9C27B0"), // Purple - discount
                    android.graphics.Color.parseColor("#F3E5F5"), // Light purple - background
                    android.graphics.Color.parseColor("#9C27B0")  // Purple - button
                )
                else -> listOf(
                    android.graphics.Color.parseColor("#4CAF50"), // Default green - chip
                    android.graphics.Color.parseColor("#4CAF50"), // Default green - discount
                    android.graphics.Color.parseColor("#FFFFFF"), // White - background
                    android.graphics.Color.parseColor("#4CAF50")  // Default green - button
                )
            }

            val chipColor = colors[0]
            val discountColor = colors[1]
            val cardColor = colors[2]
            val buttonColor = colors[3]

            // Apply colors to modal
            dialogRoot.setBackgroundColor(cardColor)
            chipPromoType.setChipBackgroundColorResource(android.R.color.transparent)
            chipPromoType.chipBackgroundColor = android.content.res.ColorStateList.valueOf(chipColor)
            tvDiscountValue.setTextColor(discountColor)
            btnShopNowPromo.setBackgroundTintList(android.content.res.ColorStateList.valueOf(buttonColor))

            // Title - use promo name
            tvPromoTitle.text = promo.name

            // Type badge
            chipPromoType.text = promo.getPromoTypeDisplay()

            // Description - hide it for cleaner UI
            tvPromoDescription.visibility = android.view.View.GONE

            // Discount value
            val discountText = when (promo.promo_type.lowercase()) {
                "buy1get1" -> "Buy 1 Get 1 FREE"
                "free_delivery" -> "FREE Delivery"
                "percentage_off" -> "${promo.discount_value.toInt()}% OFF"
                "fixed_discount" -> "₱${String.format("%.2f", promo.discount_value)} OFF"
                "minimum_purchase" -> "Min: ₱${String.format("%.2f", promo.min_purchase)}"
                else -> promo.getPromoTypeDisplay()
            }
            tvDiscountValue.text = discountText

            // Minimum purchase
            if (promo.min_purchase > 0) {
                (tvMinPurchase.parent as? android.view.ViewGroup)?.visibility = android.view.View.VISIBLE
                tvMinPurchase.text = "₱${String.format("%.2f", promo.min_purchase)}"
            } else {
                (tvMinPurchase.parent as? android.view.ViewGroup)?.visibility = android.view.View.GONE
            }

            // Valid period
            val validPeriod = if (promo.start_date.isNotEmpty() && promo.end_date.isNotEmpty()) {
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
                    
                    var startDate: Date? = null
                    var endDate: Date? = null
                    
                    for (format in formats) {
                        try {
                            val dateFormat = SimpleDateFormat(format, Locale.getDefault())
                            if (startDate == null) {
                                startDate = dateFormat.parse(promo.start_date)
                            }
                            if (endDate == null) {
                                endDate = dateFormat.parse(promo.end_date)
                            }
                            if (startDate != null && endDate != null) break
                        } catch (e: Exception) {
                            // Try next format
                        }
                    }
                    
                    if (startDate != null && endDate != null) {
                        val displayFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        "${displayFormat.format(startDate)} - ${displayFormat.format(endDate)}"
                    } else {
                        "Always valid"
                    }
                } catch (e: Exception) {
                    "Always valid"
                }
            } else {
                "Always valid"
            }
            tvValidPeriod.text = validPeriod

            // Applicable items
            if (promo.applicable_items.isNotEmpty()) {
                tvApplicableItems.text = promo.applicable_items.joinToString("\n• ", "• ")
            } else {
                tvApplicableItems.text = "All menu items"
            }

            // How to use
            val howToUse = when (promo.promo_type.lowercase()) {
                "buy1get1" -> "1. Add any eligible item to your cart\n2. Add the same item again\n3. The second item will be automatically FREE\n4. Checkout and enjoy!"
                "free_delivery" -> "1. Add items to your cart\n2. Reach the minimum purchase amount\n3. Free delivery will be applied automatically at checkout"
                "percentage_off" -> "1. Add eligible items to your cart\n2. The ${promo.discount_value.toInt()}% discount will be applied automatically\n3. Checkout and save!"
                "fixed_discount" -> "1. Add eligible items to your cart\n2. The ₱${String.format("%.2f", promo.discount_value)} discount will be applied automatically\n3. Checkout and save!"
                else -> "Add eligible items to your cart and the discount will be applied automatically at checkout."
            }
            tvHowToUse.text = howToUse

            // Terms
            val terms = buildString {
                append("• Valid on selected items only")
                if (promo.min_purchase > 0) {
                    append("\n• Minimum purchase of ₱${String.format("%.2f", promo.min_purchase)} required")
                }
                append("\n• Cannot be combined with other discounts")
                append("\n• Limited time offer")
                append("\n• Subject to availability")
                if (promo.end_date.isNotEmpty()) {
                    try {
                        val formats = listOf("yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss.SSS", "yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "MM/dd/yyyy", "dd/MM/yyyy")
                        var endDate: Date? = null
                        for (format in formats) {
                            try {
                                val dateFormat = SimpleDateFormat(format, Locale.getDefault())
                                endDate = dateFormat.parse(promo.end_date)
                                if (endDate != null) break
                            } catch (e: Exception) {}
                        }
                        if (endDate != null) {
                            val displayFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                            append("\n• Valid until ${displayFormat.format(endDate!!)}")
                        }
                    } catch (e: Exception) {}
                }
            }
            tvTerms.text = terms
        }
    }

    fun setPromo(promo: Promo) {
        this.promo = promo
    }

    fun setOnShopNowClickListener(listener: () -> Unit) {
        onShopNowClickListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.requestFeature(Window.FEATURE_NO_TITLE)
        return dialog
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(promo: Promo): PromoDetailsDialog {
            return PromoDetailsDialog().apply {
                setPromo(promo)
            }
        }
    }
}

