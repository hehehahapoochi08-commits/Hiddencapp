package com.example.hiddencapp.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Order(
    val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val items: List<OrderItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val status: String = "pending", // pending, confirmed, preparing, ready, delivered, cancelled
    val orderType: String = "dine_in", // dine_in, takeaway, delivery
    val tableNumber: String = "",
    val deliveryAddress: String = "",
    val riderId: String = "",
    val riderName: String = "",
    val deliveryPhotoUrl: String = "", // Photo proof of delivery
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class OrderItem(
    val menuItemId: String = "",
    val menuItemName: String = "",
    val quantity: Int = 1,
    val price: Double = 0.0,
    val specialInstructions: String = ""
) : Parcelable



















