package com.example.hiddencapp.auth

import android.app.Activity
import android.content.Intent
import android.util.Log
import com.facebook.AccessToken
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task

class SimpleSocialLoginManager(private val activity: Activity) {
    
    private val callbackManager = CallbackManager.Factory.create()
    private lateinit var googleSignInClient: GoogleSignInClient
    
    companion object {
        private const val TAG = "SimpleSocialLoginManager"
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
    fun loginWithGoogle() {
        val signInIntent = googleSignInClient.signInIntent
        activity.startActivityForResult(signInIntent, RC_SIGN_IN)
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
    
    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        callbackManager.onActivityResult(requestCode, resultCode, data)
    }
    
    fun logout() {
        // Facebook logout
        if (AccessToken.getCurrentAccessToken() != null) {
            LoginManager.getInstance().logOut()
        }
        
        // Google logout
        googleSignInClient.signOut()
    }
}











