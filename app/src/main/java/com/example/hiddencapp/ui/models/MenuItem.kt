package com.example.hiddencapp.ui.models

data class MenuItem(
    val name: String,
    val description: String,
    val price: String,
    val imageUrl: String = "", // URL to load image from
    val imageRes: Int = 0, // Fallback drawable resource (optional)
    val category: String = "",
    val rating: Double = 0.0, // Rating out of 5.0
    val preparationTime: Int = 15 // Preparation time in minutes
)











