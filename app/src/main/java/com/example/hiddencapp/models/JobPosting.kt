package com.example.hiddencapp.models

data class JobPosting(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val requirements: String = "",
    val location: String = "",
    val jobType: String = "",
    val salary: String = "",
    val department: String = "",
    val status: String = "active", // active, inactive, closed
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val applicationDeadline: Long = 0L, // Timestamp in milliseconds
    val postedBy: String = "",
    val contactEmail: String = "",
    val contactPhone: String = ""
) {
    fun isActive(): Boolean {
        if (status.lowercase() != "active") {
            return false
        }
        
        // Check if application deadline has passed
        if (applicationDeadline > 0) {
            val currentTime = System.currentTimeMillis()
            if (applicationDeadline < currentTime) {
                return false
            }
        }
        
        return true
    }
}

