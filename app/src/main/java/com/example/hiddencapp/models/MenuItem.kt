package com.example.hiddencapp.models

data class MenuItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "",
    val imageUrl: String = "",
    val isAvailable: Boolean = true,
    val preparationTime: Int = 15,
    val rating: Double = 0.0,
    val discount: Int = 0,
    val status: String = "available"
)


