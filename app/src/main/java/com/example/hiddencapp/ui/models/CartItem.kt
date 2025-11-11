package com.example.hiddencapp.ui.models

data class CartItem(
    val name: String,
    val description: String,
    val price: String,
    val imageUrl: String = "", // URL to load image from
    val imageRes: Int = 0, // Fallback drawable resource
    val category: String,
    val quantity: Int = 1
)











