package com.example.hiddencapp.models

data class RestaurantTable(
    val id: String = "",
    val tableNumber: String = "",
    val capacity: Int = 4,
    val status: String = "available", // available, occupied, reserved, cleaning
    val currentOrderId: String = "",
    val waiterId: String = "",
    val location: String = "", // e.g., "indoor", "outdoor", "window"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)


