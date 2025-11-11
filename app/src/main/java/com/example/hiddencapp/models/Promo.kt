package com.example.hiddencapp.models

data class Promo(
    val id: Int = 0,
    val name: String = "",
    val description: String = "",
    val promo_type: String = "", // buy1get1, free_delivery, percentage_off, fixed_discount, minimum_purchase
    val discount_value: Double = 0.0,
    val min_purchase: Double = 0.0,
    val start_date: String = "", // ISO date string
    val end_date: String = "", // ISO date string
    val status: String = "active", // active, inactive
    val applicable_items: List<String> = emptyList(),
    val last_synced: String = ""
) {
    // Check if promo is currently active
    fun isActive(): Boolean {
        // If status is not active, return false
        if (status != "active") {
            android.util.Log.d("Promo", "Promo '$name' is not active: status='$status'")
            return false
        }
        
        // If dates are empty, consider it always active (no date restrictions)
        if (start_date.isEmpty() || end_date.isEmpty()) {
            android.util.Log.d("Promo", "Promo '$name' has empty dates, considering as always active")
            return true
        }
        
        try {
            val now = System.currentTimeMillis()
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
            
            var start: Long? = null
            var end: Long? = null
            
            for (format in formats) {
                try {
                    val dateFormat = java.text.SimpleDateFormat(format, java.util.Locale.getDefault())
                    dateFormat.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    
                    if (start == null) {
                        start = dateFormat.parse(start_date)?.time
                    }
                    if (end == null) {
                        end = dateFormat.parse(end_date)?.time
                    }
                    
                    if (start != null && end != null) break
                } catch (e: Exception) {
                    // Try next format
                }
            }
            
            if (start == null || end == null) {
                android.util.Log.w("Promo", "Could not parse dates: start_date=$start_date, end_date=$end_date. Considering as active.")
                // If we can't parse dates but status is active, show it anyway
                return true
            }
            
            val isInRange = now >= start && now <= end
            android.util.Log.d("Promo", "Promo '$name' date check: now=$now, start=$start, end=$end, inRange=$isInRange")
            return isInRange
        } catch (e: Exception) {
            android.util.Log.e("Promo", "Error parsing dates: ${e.message}. Considering as active.")
            // If there's an error parsing dates but status is active, show it anyway
            return true
        }
    }

    // Get display text for promo type
    fun getPromoTypeDisplay(): String {
        return when (promo_type.lowercase()) {
            "buy1get1" -> "Buy 1 Get 1"
            "free_delivery" -> "Free Delivery"
            "percentage_off" -> "$discount_value% Off"
            "fixed_discount" -> "₱$discount_value Off"
            "minimum_purchase" -> "Min: ₱$min_purchase"
            else -> promo_type
        }
    }
}
















