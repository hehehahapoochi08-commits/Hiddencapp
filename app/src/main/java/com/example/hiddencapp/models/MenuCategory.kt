package com.example.hiddencapp.models

data class MenuCategory(
    val id: Int = 0,
    val name: String = "",
    val description: String = "",
    val icon: String = "",
    val color: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)


