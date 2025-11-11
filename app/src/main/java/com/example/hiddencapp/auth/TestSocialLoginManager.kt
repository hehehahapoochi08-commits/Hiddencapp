package com.example.hiddencapp.auth

import android.app.Activity
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task

class TestSocialLoginManager(private val activity: Activity) {
    
    private lateinit var googleSignInClient: GoogleSignInClient
    
    companion object {
        private const val TAG = "TestSocialLoginManager"
        private const val RC_SIGN_IN = 9001
    }
    
    init {
        setupGoogleSignIn()
    }
    
    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken("YOUR_GOOGLE_WEB_CLIENT_ID") // Replace with your actual client ID
            .requestEmail()
            .build()
        
        googleSignInClient = GoogleSignIn.getClient(activity, gso)
    }
    
    // Simulated Facebook Login (for testing)
    fun loginWithFacebook(
        onSuccess: (String, String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        Log.d(TAG, "Simulating Facebook login...")
        
        // Simulate network delay
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                // Simulate successful Facebook login
                val simulatedName = "John Doe (Facebook)"
                val simulatedEmail = "john.doe.facebook@example.com"
                val simulatedId = "fb_123456789"
                
                Log.d(TAG, "Simulated Facebook login successful")
                onSuccess(simulatedName, simulatedEmail, simulatedId)
            } catch (e: Exception) {
                Log.e(TAG, "Simulated Facebook login error", e)
                onError("Simulated Facebook login failed")
            }
        }, 1500) // 1.5 second delay to simulate network request
    }
    
    // Simulated Google Sign-In (for testing)
    fun loginWithGoogle(
        onSuccess: (String, String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        Log.d(TAG, "Simulating Google login...")
        
        // Simulate network delay
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                // Simulate successful Google login
                val simulatedName = "Jane Smith (Google)"
                val simulatedEmail = "jane.smith.google@gmail.com"
                val simulatedId = "google_987654321"
                
                Log.d(TAG, "Simulated Google login successful")
                onSuccess(simulatedName, simulatedEmail, simulatedId)
            } catch (e: Exception) {
                Log.e(TAG, "Simulated Google login error", e)
                onError("Simulated Google login failed")
            }
        }, 1500) // 1.5 second delay to simulate network request
    }
    
    fun handleGoogleSignInResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
        onSuccess: (String, String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (requestCode == RC_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            handleGoogleSignInTask(task, onSuccess, onError)
        }
    }
    
    private fun handleGoogleSignInTask(
        completedTask: Task<GoogleSignInAccount>,
        onSuccess: (String, String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val account = completedTask.getResult(ApiException::class.java)
            val name = account?.displayName ?: ""
            val email = account?.email ?: ""
            val id = account?.id ?: ""
            
            Log.d(TAG, "Google Sign-In successful - Name: $name, Email: $email")
            onSuccess(name, email, id)
        } catch (e: ApiException) {
            Log.e(TAG, "Google Sign-In error", e)
            onError("Google Sign-In failed: ${e.message}")
        }
    }
    
    fun logout() {
        // Google logout
        googleSignInClient.signOut()
        Log.d(TAG, "Logged out from Google")
    }
}
