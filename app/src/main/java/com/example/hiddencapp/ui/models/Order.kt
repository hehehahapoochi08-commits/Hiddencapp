package com.example.hiddencapp.ui.models

import com.example.hiddencapp.data.enums.OrderStatus
import java.util.Date

data class Order(
    val orderNumber: String,
    val status: String,
    val totalAmount: String,
    val orderDate: String,
    val orderTime: String,
    val itemCount: Int,
    val deliveryAddress: String,
    val paymentMethod: String,
    val createdAt: Long = System.currentTimeMillis(),
    val cartItems: List<CartItem> = emptyList(), // Store cart items with images
    // Customer information from checkout
    val municipality: String = "",
    val barangay: String = "",
    val specificAddress: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = ""
) {
    fun getOrderStatus(): OrderStatus = OrderStatus.fromString(status)
    
    val statusDisplayName: String
        get() = getOrderStatus().displayName
    
    val statusDescription: String
        get() = getOrderStatus().description
    
    fun canBeCancelled(): Boolean {
        val currentTime = System.currentTimeMillis()
        val fiveMinutesInMillis = 5 * 60 * 1000L // 5 minutes in milliseconds
        return (currentTime - createdAt) <= fiveMinutesInMillis && getOrderStatus() == OrderStatus.PENDING
    }
    
    fun getRemainingCancellationTime(): Long {
        val currentTime = System.currentTimeMillis()
        val fiveMinutesInMillis = 5 * 60 * 1000L
        val elapsed = currentTime - createdAt
        return maxOf(0, fiveMinutesInMillis - elapsed)
    }
}
