package com.example.hiddencapp.auth

import android.app.Activity
import android.content.Intent
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.facebook.AccessToken
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.android.gms.auth.api.identity.BeginSignInRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.SignInClient
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

class SocialLoginManager(private val activity: Activity) {
    
    private val callbackManager = CallbackManager.Factory.create()
    private val oneTapClient: SignInClient = Identity.getSignInClient(activity)
    private val firebaseAuth = FirebaseAuth.getInstance()
    
    companion object {
        private const val TAG = "SocialLoginManager"
    }
    
    // Facebook Login
    fun setupFacebookLogin(
        onSuccess: (String, String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        LoginManager.getInstance().registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                val accessToken = result.accessToken
                Log.d(TAG, "Facebook login successful: ${accessToken.token}")
                
                // Get user info from Facebook
                val request = com.facebook.GraphRequest.newMeRequest(
                    accessToken
                ) { obj, response ->
                    try {
                        val name = obj?.getString("name") ?: ""
                        val email = obj?.getString("email") ?: ""
                        val id = obj?.getString("id") ?: ""
                        
                        Log.d(TAG, "Facebook user info - Name: $name, Email: $email")
                        onSuccess(name, email, id)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error getting Facebook user info", e)
                        onError("Failed to get user information")
                    }
                }
                
                val parameters = android.os.Bundle()
                parameters.putString("fields", "id,name,email")
                request.parameters = parameters
                request.executeAsync()
            }
            
            override fun onCancel() {
                Log.d(TAG, "Facebook login cancelled")
                onError("Login cancelled")
            }
            
            override fun onError(exception: FacebookException) {
                Log.e(TAG, "Facebook login error", exception)
                onError("Facebook login failed: ${exception.message}")
            }
        })
    }
    
    fun loginWithFacebook() {
        LoginManager.getInstance().logInWithReadPermissions(
            activity,
            listOf("email", "public_profile")
        )
    }
    
    // Google Sign-In
    fun setupGoogleSignIn(
        onSuccess: (String, String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val signInRequest = BeginSignInRequest.builder()
                .setGoogleIdTokenRequestOptions(
                    BeginSignInRequest.GoogleIdTokenRequestOptions.builder()
                        .setSupported(true)
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId("YOUR_GOOGLE_WEB_CLIENT_ID") // Replace with your actual client ID
                        .build()
                )
                .build()
            
            oneTapClient.beginSignIn(signInRequest)
                .addOnSuccessListener { result ->
                    // Launch Google Sign-In
                    val intentSenderRequest = IntentSenderRequest.Builder(result.pendingIntent.intentSender).build()
                    // Note: You'll need to handle this in your activity with ActivityResultLauncher
                    Log.d(TAG, "Google Sign-In request successful")
                }
                .addOnFailureListener { exception ->
                    Log.e(TAG, "Google Sign-In setup error", exception)
                    onError("Google Sign-In setup failed: ${exception.message}")
                }
            
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In setup error", e)
            onError("Google Sign-In setup failed: ${e.message}")
        }
    }
    
    suspend fun handleGoogleSignInResult(
        data: Intent,
        onSuccess: (String, String, String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val credential = oneTapClient.getSignInCredentialFromIntent(data)
            val idToken = credential.googleIdToken
            
            if (idToken != null) {
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                
                if (user != null) {
                    val name = user.displayName ?: ""
                    val email = user.email ?: ""
                    val id = user.uid
                    
                    Log.d(TAG, "Google Sign-In successful - Name: $name, Email: $email")
                    onSuccess(name, email, id)
                } else {
                    onError("Failed to get user information")
                }
            } else {
                onError("Failed to get Google ID token")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In error", e)
            onError("Google Sign-In failed: ${e.message}")
        }
    }
    
    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        callbackManager.onActivityResult(requestCode, resultCode, data)
    }
    
    fun logout() {
        // Facebook logout
        if (AccessToken.getCurrentAccessToken() != null) {
            LoginManager.getInstance().logOut()
        }
        
        // Google logout
        oneTapClient.signOut()
        
        // Firebase logout
        firebaseAuth.signOut()
    }
}
