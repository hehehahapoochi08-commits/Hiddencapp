package com.example.hiddencapp.models

data class JobApplication(
    val id: String = "",
    val jobPostingId: String = "",
    val jobTitle: String = "",
    val department: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val experience: String = "",
    val education: String = "",
    val coverLetter: String = "",
    // Document base64 strings (stored in Firebase Realtime Database)
    val resumeUrl: String = "", // Base64 encoded resume
    val diplomaUrl: String = "", // Base64 encoded diploma
    // Rider-specific documents (all base64 encoded)
    val idUrl: String = "", // Base64 encoded ID
    val tinUrl: String = "", // Base64 encoded TIN
    val driverLicenseUrl: String = "", // Base64 encoded driver license
    val nbiClearanceUrl: String = "", // Base64 encoded NBI clearance
    val orcrUrl: String = "", // Base64 encoded OR/CR
    val vaccinationProofUrl: String = "", // Base64 encoded vaccination proof
    val drugTestClearanceUrl: String = "", // Base64 encoded drug test clearance
    val status: String = "pending", // pending, reviewing, accepted, rejected
    val appliedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long = 0L,
    val reviewerName: String = "",
    val notes: String = ""
)

