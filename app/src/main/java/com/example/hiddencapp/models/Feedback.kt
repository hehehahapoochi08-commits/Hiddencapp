package com.example.hiddencapp.models

data class Feedback(
    val id: String = "",
    val menuItemId: String = "",
    val menuItemName: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val rating: Double = 0.0,
    val comment: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)


