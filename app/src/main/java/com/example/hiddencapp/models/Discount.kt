package com.example.hiddencapp.models

data class Discount(
    val id: Int = 0,
    val name: String = "",
    val description: String = "",
    val discount_type: String = "", // percentage, fixed
    val discount_value: Double = 0.0,
    val min_purchase: Double = 0.0,
    val max_discount: Double? = null,
    val start_date: String = "", // ISO date string
    val end_date: String = "", // ISO date string
    val status: String = "active", // active, inactive
    val applicable_categories: List<String> = emptyList(),
    val last_synced: String = ""
) {
    // Check if discount is currently active
    fun isActive(): Boolean {
        if (status != "active") return false
        if (start_date.isEmpty() || end_date.isEmpty()) return false
        
        try {
            val now = System.currentTimeMillis()
            val formats = listOf(
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd"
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
                android.util.Log.w("Discount", "Could not parse dates: start_date=$start_date, end_date=$end_date")
                return false
            }
            
            return now >= start && now <= end
        } catch (e: Exception) {
            android.util.Log.e("Discount", "Error parsing dates: ${e.message}")
            return false
        }
    }

    // Get display text for discount
    fun getDiscountDisplay(): String {
        return if (discount_type.lowercase() == "percentage") {
            "$discount_value% OFF"
        } else {
            "₱$discount_value OFF"
        }
    }

    // Check if discount applies to category
    fun appliesToCategory(category: String): Boolean {
        if (applicable_categories.isEmpty()) return false
        return applicable_categories.contains("all") || applicable_categories.contains(category.lowercase())
    }
}

















