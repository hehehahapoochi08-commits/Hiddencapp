package com.example.hiddencapp.models

data class User(
    val uid: String = "",
    val id: Int = 0,
    val mysqlId: Int = 0,
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val name: String = "",
    val first_name: String = "",
    val last_name: String = "",
    val role: String = "customer",
    val vehicle_info: String = "",
    val avatar: String = "",
    val avatarRes: Int = 0,
    val profileImageUrl: String = "",
    val birthdate: String = "",
    val gender: String = "",
    val address: String = "",
    val city: String = "",
    val province: String = "",
    val postal_code: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val created_at: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val updated_at: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis()
) {
    fun getFullName(): String {
        return when {
            name.isNotEmpty() -> name
            first_name.isNotEmpty() || last_name.isNotEmpty() -> "$first_name $last_name".trim()
            else -> username
        }
    }
}
