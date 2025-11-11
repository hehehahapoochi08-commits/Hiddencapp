package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.databinding.ActivityRegistrationBinding
import com.example.hiddencapp.databinding.DialogEmailVerificationBinding
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.models.User
import com.example.hiddencapp.utils.FirebaseInitializer
import com.example.hiddencapp.utils.FirebaseDatabaseHelper
import com.example.hiddencapp.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Timer
import java.util.TimerTask

class RegistrationActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityRegistrationBinding
    private var firebaseAuth: FirebaseAuth? = null
    
    private fun getFirebaseAuth(): FirebaseAuth {
        if (firebaseAuth == null) {
            FirebaseInitializer.initializeFirebase(this)
            firebaseAuth = FirebaseAuth.getInstance()
        }
        return firebaseAuth ?: throw IllegalStateException("Firebase Auth is null")
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistrationBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Initialize Firebase
        FirebaseInitializer.initializeFirebase(this)
        firebaseAuth = FirebaseAuth.getInstance()
        
        setupClickListeners()
    }
    
    private fun setupClickListeners() {
        binding.btnRegister.setOnClickListener {
            registerUser()
        }
        
        binding.tvBackToLogin.setOnClickListener {
            val intent = Intent(this, SimpleLoginActivity::class.java)
            startActivity(intent)
            finish()
        }
        
        // Enable/disable register button based on terms checkbox
        binding.cbTerms.setOnCheckedChangeListener { _, isChecked ->
            binding.btnRegister.isEnabled = isChecked
        }
    }
    
    private fun registerUser() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()
        val fullName = binding.etFullName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        
        // Use full name as username, or extract first name
        val username = fullName.split(" ").firstOrNull() ?: fullName
        
        if (email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty() || fullName.isEmpty()) {
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (username.isEmpty()) {
            Toast.makeText(this, "Please enter your full name", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (password != confirmPassword) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (!binding.cbTerms.isChecked) {
            Toast.makeText(this, "Please agree to the Terms and Conditions", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.btnRegister.isEnabled = false
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Create Firebase account
                val authResult = getFirebaseAuth().createUserWithEmailAndPassword(email, password).await()
                val user = authResult.user
                
                if (user != null) {
                    // Update user profile with full name
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(fullName)
                        .build()
                    user.updateProfile(profileUpdates).await()
                    
                    // Send verification email
                    user.sendEmailVerification().await()
                    
                    // Parse full name into first_name and last_name
                    val nameParts = fullName.trim().split("\\s+".toRegex())
                    val firstName = nameParts.firstOrNull() ?: fullName
                    val lastName = if (nameParts.size > 1) {
                        nameParts.drop(1).joinToString(" ")
                    } else {
                        ""
                    }
                    
                    // Create User object with all registration data
                    val currentTime = System.currentTimeMillis()
                    val userData = User(
                        uid = user.uid,
                        id = 0, // Will be set when synced with MySQL
                        username = username,
                        email = email,
                        phone = phone,
                        name = fullName,
                        first_name = firstName,
                        last_name = lastName,
                        role = "customer",
                        avatarRes = R.drawable.logo,
                        isActive = true,
                        createdAt = currentTime,
                        created_at = currentTime,
                        updatedAt = currentTime,
                        updated_at = currentTime
                    )
                    
                    // Save user data to Firebase Database
                    val firebaseHelper = FirebaseDatabaseHelper()
                    firebaseHelper.saveUser(userData)
                    
                    // Set user data in DataManager so it's available immediately
                    DataManager.currentUserData = userData
                    
                    // Initialize new account cart
                    DataManager.onNewAccountCreated(user.uid)
                    
                    android.util.Log.d("RegistrationActivity", "User data saved to Firebase Database: $email")
                    
                    withContext(Dispatchers.Main) {
                        binding.progressBar.visibility = android.view.View.GONE
                        binding.btnRegister.isEnabled = true
                        // Show verification modal instead of redirecting
                        showVerificationDialog(email, user)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnRegister.isEnabled = binding.cbTerms.isChecked
                    val errorMessage = when {
                        e.message?.contains("email address is already") == true -> "This email is already registered. Please login instead."
                        e.message?.contains("weak password") == true -> "Password is too weak. Please use a stronger password."
                        else -> "Registration failed: ${e.message ?: "Unknown error"}"
                    }
                    Toast.makeText(this@RegistrationActivity, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    
    private fun showVerificationDialog(email: String, user: FirebaseUser) {
        val dialogBinding = DialogEmailVerificationBinding.inflate(layoutInflater)
        dialogBinding.tvEmailAddress.text = email
        
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .setNegativeButton("Close") { dialogInterface, _ ->
                dialogInterface.dismiss()
                // Navigate to login page with reminder
                Toast.makeText(this, "Please verify your email before logging in. Check your inbox.", Toast.LENGTH_LONG).show()
                val intent = Intent(this, SimpleLoginActivity::class.java)
                startActivity(intent)
                finish()
            }
            .create()
        
        // Resend email button
        dialogBinding.btnResendEmail.setOnClickListener {
            dialogBinding.progressBarVerification.visibility = android.view.View.VISIBLE
            dialogBinding.btnResendEmail.isEnabled = false
            dialogBinding.tvVerificationStatus.text = "Sending verification email..."
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    user.sendEmailVerification().await()
                    withContext(Dispatchers.Main) {
                        dialogBinding.progressBarVerification.visibility = android.view.View.GONE
                        dialogBinding.btnResendEmail.isEnabled = true
                        dialogBinding.tvVerificationStatus.text = "Verification email sent! Please check your inbox."
                        Toast.makeText(this@RegistrationActivity, "Verification email sent successfully!", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        dialogBinding.progressBarVerification.visibility = android.view.View.GONE
                        dialogBinding.btnResendEmail.isEnabled = true
                        dialogBinding.tvVerificationStatus.text = "Failed to send email. Please try again."
                        Toast.makeText(this@RegistrationActivity, "Failed to send verification email: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        
        // Continue button - checks if email is verified
        dialogBinding.btnContinue.setOnClickListener {
            user.reload().addOnCompleteListener { reloadTask ->
                if (reloadTask.isSuccessful) {
                    val updatedUser = getFirebaseAuth().currentUser
                    if (updatedUser?.isEmailVerified == true) {
                        dialog.dismiss()
                        Toast.makeText(this, "Email verified successfully!", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, SimpleLoginActivity::class.java)
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this, "Email not verified yet. Please check your email and click the verification link.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        
        // Check email verification status periodically
        val timer = Timer()
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                runOnUiThread {
                    user.reload().addOnCompleteListener { reloadTask ->
                        if (reloadTask.isSuccessful) {
                            val updatedUser = getFirebaseAuth().currentUser
                            if (updatedUser?.isEmailVerified == true) {
                                timer.cancel()
                                dialogBinding.progressBarVerification.visibility = android.view.View.GONE
                                dialogBinding.tvVerificationStatus.text = "Email verified successfully!"
                                dialogBinding.tvVerificationStatus.setTextColor(getColor(android.R.color.holo_green_dark))
                                dialogBinding.btnContinue.visibility = android.view.View.VISIBLE
                                dialogBinding.btnContinue.isEnabled = true
                            }
                        }
                    }
                }
            }
        }, 3000, 3000) // Check every 3 seconds
        
        // Stop timer when dialog is dismissed
        dialog.setOnDismissListener {
            timer.cancel()
        }
        
        dialog.show()
    }
}
