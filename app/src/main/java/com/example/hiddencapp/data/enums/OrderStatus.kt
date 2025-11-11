package com.example.hiddencapp.data.enums

enum class OrderStatus(
    val displayName: String,
    val description: String,
    val colorRes: Int,
    val isCompleted: Boolean = false,
    val isCancelled: Boolean = false
) {
    PENDING(
        displayName = "Pending",
        description = "Order received and being processed",
        colorRes = com.example.hiddencapp.R.color.warning,
        isCompleted = false,
        isCancelled = false
    ),
    
    PROCESSING(
        displayName = "Processing",
        description = "Your order is being prepared",
        colorRes = com.example.hiddencapp.R.color.info,
        isCompleted = false,
        isCancelled = false
    ),
    
    READY_FOR_PICKUP(
        displayName = "Ready for Pickup",
        description = "Your order is ready for pickup",
        colorRes = com.example.hiddencapp.R.color.primary,
        isCompleted = false,
        isCancelled = false
    ),
    
    OUT_FOR_DELIVERY(
        displayName = "Out for Delivery",
        description = "Your order is on the way",
        colorRes = com.example.hiddencapp.R.color.accent,
        isCompleted = false,
        isCancelled = false
    ),
    
    DELIVERED(
        displayName = "Delivered",
        description = "Order has been delivered successfully",
        colorRes = com.example.hiddencapp.R.color.success,
        isCompleted = true,
        isCancelled = false
    ),
    
    CANCELLED(
        displayName = "Cancelled",
        description = "Order has been cancelled",
        colorRes = com.example.hiddencapp.R.color.error,
        isCompleted = false,
        isCancelled = true
    ),
    
    RETURN_AND_REFUND(
        displayName = "Return and Refund",
        description = "Order returned and refund processed",
        colorRes = com.example.hiddencapp.R.color.error,
        isCompleted = false,
        isCancelled = true
    );

    companion object {
        fun fromString(status: String): OrderStatus {
            return when (status.lowercase()) {
                "pending" -> PENDING
                "processing" -> PROCESSING
                "ready for pickup", "ready_for_pickup" -> READY_FOR_PICKUP
                "out for delivery", "out_for_delivery" -> OUT_FOR_DELIVERY
                "delivered" -> DELIVERED
                "cancelled" -> CANCELLED
                "return and refund", "return_and_refund" -> RETURN_AND_REFUND
                else -> PENDING
            }
        }

        fun getValidTransitions(currentStatus: OrderStatus): List<OrderStatus> {
            return when (currentStatus) {
                PENDING -> listOf(PROCESSING, CANCELLED)
                PROCESSING -> listOf(READY_FOR_PICKUP, OUT_FOR_DELIVERY, CANCELLED)
                READY_FOR_PICKUP -> listOf(OUT_FOR_DELIVERY, DELIVERED, CANCELLED)
                OUT_FOR_DELIVERY -> listOf(DELIVERED, RETURN_AND_REFUND)
                DELIVERED -> listOf(RETURN_AND_REFUND)
                CANCELLED -> listOf()
                RETURN_AND_REFUND -> listOf()
            }
        }
    }
}











