package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.auth.TestSocialLoginManager
import com.example.hiddencapp.databinding.ActivityLoginBinding
import com.example.hiddencapp.databinding.DialogJobApplicationBinding
import com.example.hiddencapp.models.User
import com.example.hiddencapp.models.JobPosting
import com.example.hiddencapp.models.JobApplication
import com.example.hiddencapp.utils.ApiConfig
import com.example.hiddencapp.utils.FirebaseDatabaseHelper
import com.example.hiddencapp.utils.FirebaseInitializer
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.UUID

class SimpleLoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var socialLoginManager: TestSocialLoginManager
    private var firebaseAuth: FirebaseAuth? = null
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
    
    // File picker launcher - must be registered before onCreate completes
    private lateinit var filePickerLauncher: ActivityResultLauncher<String>
    
    // Current job application form state (for file picker callback)
    private var currentJobFormState: JobFormState? = null
    
    // Data class to hold form state
    private data class JobFormState(
        var formBinding: DialogJobApplicationBinding? = null,
        var selectedFiles: MutableMap<String, Uri?> = mutableMapOf(),
        var currentDocumentType: String? = null
    )
    
    private fun getFirebaseAuth(): FirebaseAuth {
        if (firebaseAuth == null) {
            firebaseAuth = com.example.hiddencapp.utils.FirebaseInitializer.getAuth()
        }
        return firebaseAuth ?: throw IllegalStateException("Firebase Auth not initialized")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        android.util.Log.d("SimpleLoginActivity", "onCreate called")

        // Initialize file picker launcher (must be done before onCreate completes)
        filePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            // Handle file picker result using current form state
            uri?.let { selectedUri ->
                currentJobFormState?.let { state ->
                    state.currentDocumentType?.let { docType ->
                        android.util.Log.d("SimpleLoginActivity", "File selected for $docType: ${selectedUri.toString()}")
                        state.selectedFiles[docType] = selectedUri
                        state.formBinding?.let { binding ->
                            updateFileSelectionUI(binding, docType, selectedUri)
                        }
                    } ?: run {
                        android.util.Log.w("SimpleLoginActivity", "File selected but no document type set")
                    }
                } ?: run {
                    android.util.Log.w("SimpleLoginActivity", "File selected but no form state available")
                }
            }
        }

        // Initialize Firebase (must be done before using Firebase Auth)
        try {
            android.util.Log.d("SimpleLoginActivity", "Initializing Firebase...")
            com.example.hiddencapp.utils.FirebaseInitializer.initializeFirebase(this)
            firebaseAuth = com.example.hiddencapp.utils.FirebaseInitializer.getAuth()
            android.util.Log.d("SimpleLoginActivity", "Firebase initialized successfully")
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error initializing Firebase: ${e.message}", e)
            Toast.makeText(this, "Error initializing Firebase. Please restart the app.", Toast.LENGTH_LONG).show()
        }

        // Initialize social login manager
        socialLoginManager = TestSocialLoginManager(this)
        
        setupUI()
        setupSocialLogin()
        checkJobPostings()
        
        android.util.Log.d("SimpleLoginActivity", "Setup complete")
    }
    
    private fun checkJobPostings() {
        // Check if there are active job postings and show/hide the button
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("SimpleLoginActivity", "Checking for active job postings...")
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                val hasActiveJobs = firebaseHelper.hasActiveJobPostings()
                
                android.util.Log.d("SimpleLoginActivity", "Job postings check result: $hasActiveJobs")
                
                runOnUiThread {
                    if (hasActiveJobs) {
                        binding.btnJobHiring.visibility = View.VISIBLE
                        android.util.Log.d("SimpleLoginActivity", "✅ Active job postings found, showing 'We're Hiring!' button")
                    } else {
                        binding.btnJobHiring.visibility = View.GONE
                        android.util.Log.d("SimpleLoginActivity", "ℹ️ No active job postings found, hiding 'We're Hiring!' button")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "❌ Error checking job postings: ${e.message}", e)
                runOnUiThread {
                    // Hide button on error
                    binding.btnJobHiring.visibility = View.GONE
                }
            }
        }
    }

    private fun setupUI() {
        // Job Hiring Info Button
        binding.btnJobHiring.setOnClickListener {
            showJobHiringDialog()
        }

        // Login button click - Firebase Authentication + MySQL Verification
        binding.btnLogin.setOnClickListener {
            android.util.Log.d("SimpleLoginActivity", "Login button clicked!")
            
            val email = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString()
            
            android.util.Log.d("SimpleLoginActivity", "Email: $email, Password length: ${password.length}")
            
            if (validateInput(email, password)) {
                android.util.Log.d("SimpleLoginActivity", "Validation passed, starting login...")
                // Login with Firebase Authentication
                loginWithFirebaseAndVerifyInMySQL(email, password)
            } else {
                android.util.Log.w("SimpleLoginActivity", "Validation failed!")
                // Show toast message if validation fails
                val errorMsg = when {
                    email.isEmpty() -> "Please enter your email"
                    !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Please enter a valid email"
                    password.isEmpty() -> "Please enter your password"
                    password.length < 6 -> "Password must be at least 6 characters"
                    else -> "Please check your input"
                }
                Toast.makeText(this@SimpleLoginActivity, errorMsg, Toast.LENGTH_SHORT).show()
            }
        }

        // Sign up text click
        binding.tvSignUp.setOnClickListener {
            val intent = Intent(this@SimpleLoginActivity, RegistrationActivity::class.java)
            startActivity(intent)
        }
        
        // Facebook login button click
        binding.btnFacebookLogin.setOnClickListener {
            socialLoginManager.loginWithFacebook(
                onSuccess = { name, email, id ->
                    handleSocialLoginSuccess(name, email, "facebook")
                },
                onError = { error ->
                    Toast.makeText(this@SimpleLoginActivity, error, Toast.LENGTH_SHORT).show()
                }
            )
        }
        
        // Google login button click
        binding.btnGoogleLogin.setOnClickListener {
            socialLoginManager.loginWithGoogle(
                onSuccess = { name, email, id ->
                    handleSocialLoginSuccess(name, email, "google")
                },
                onError = { error ->
                    Toast.makeText(this@SimpleLoginActivity, error, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
    
    private fun setupSocialLogin() {
        // Social login setup is now handled directly in button click listeners
    }
    
    private fun handleSocialLoginSuccess(name: String, email: String, provider: String) {
        Toast.makeText(this@SimpleLoginActivity, "Login successful with $provider!", Toast.LENGTH_SHORT).show()
        
        // For social login, we'll treat all users as customers by default
        // You can modify this logic based on your requirements
        val intent = Intent(this@SimpleLoginActivity, CustomerDashboardActivity::class.java)
        intent.putExtra("username", name)
        intent.putExtra("userRole", "customer")
        intent.putExtra("email", email)
        intent.putExtra("loginProvider", provider)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        // Both Facebook and Google are now simulated, so no need for onActivityResult
        // This method is kept for future real implementation
    }

    /**
     * Login with MySQL first, then sync/create Firebase account if needed
     */
    private fun loginWithFirebaseAndVerifyInMySQL(email: String, password: String) {
        showLoading(true)
        
        // Try MySQL login first (if server is available)
        tryLoginWithMySQL(email, password)
    }
    
    /**
     * Try to login with MySQL first
     */
    private fun tryLoginWithMySQL(email: String, password: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("SimpleLoginActivity", "Trying MySQL login for: $email")
                
                // Call Flask API to verify login
                val json = JSONObject()
                json.put("email", email)
                json.put("password", password)
                
                val body = json.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("${ApiConfig.BASE_URL}/api/auth/login")  // Use login endpoint
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .build()
                
                val response = client.newCall(request).execute()
                val responseBody = response.body?.string() ?: "{}"
                
                android.util.Log.d("SimpleLoginActivity", "MySQL login response: $responseBody")
                
                runOnUiThread {
                    if (response.isSuccessful) {
                        try {
                            val jsonResponse = JSONObject(responseBody)
                            val success = jsonResponse.optBoolean("success", false)
                            
                            if (success) {
                                // MySQL login successful
                                val userObj = jsonResponse.optJSONObject("user")
                                val userRole = userObj?.optString("role", "customer") ?: "customer"
                                val username = userObj?.optString("username", email) ?: email
                                val firstName = userObj?.optString("first_name", "") ?: ""
                                val lastName = userObj?.optString("last_name", "") ?: ""
                                val fullName = "$firstName $lastName".trim().ifEmpty { username }
                                
                                android.util.Log.d("SimpleLoginActivity", "MySQL login successful. Role: $userRole")
                                
                                // Create/sync Firebase account
                                createOrSignInFirebaseAccount(email, password, fullName, userRole)
                            } else {
                                // MySQL login failed
                                val errorMsg = jsonResponse.optString("message", "Invalid credentials")
                                showLoading(false)
                                Toast.makeText(this@SimpleLoginActivity, errorMsg, Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error parsing MySQL login response: ${e.message}", e)
                            // Fallback to Firebase login
                            tryFirebaseLogin(email, password)
                        }
                    } else {
                        // MySQL server not available or error - try Firebase login
                        android.util.Log.w("SimpleLoginActivity", "MySQL login unavailable, trying Firebase login")
                        tryFirebaseLogin(email, password)
                    }
                    response.close()
                }
                
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error with MySQL login: ${e.message}", e)
                runOnUiThread {
                    // Fallback to Firebase login if MySQL is unavailable
                    android.util.Log.w("SimpleLoginActivity", "MySQL server unavailable, trying Firebase login")
                    tryFirebaseLogin(email, password)
                }
            }
        }
    }
    
    /**
     * Try Firebase login directly
     */
    private fun tryFirebaseLogin(email: String, password: String) {
        try {
            android.util.Log.d("SimpleLoginActivity", "Starting Firebase login for: $email")
            
            val auth = getFirebaseAuth()
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val firebaseUser = authResult.user
                    
                    if (firebaseUser == null) {
                        android.util.Log.e("SimpleLoginActivity", "Firebase user is null after authentication")
                        showLoading(false)
                        Toast.makeText(this, "Authentication failed: User is null", Toast.LENGTH_LONG).show()
                        return@addOnSuccessListener
                    }
                    
                    val userEmail = firebaseUser.email ?: email
                    android.util.Log.d("SimpleLoginActivity", "Firebase authentication successful: $userEmail")
                    
                    // Verify user in MySQL and get role
                    checkUserInMySQL(userEmail, firebaseUser)
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("SimpleLoginActivity", "Firebase authentication failed: ${e.message}", e)
                    
                    // If user not found, try to check if they exist in Firebase Database or MySQL
                    if (e.message?.contains("user-not-found", ignoreCase = true) == true) {
                        android.util.Log.d("SimpleLoginActivity", "Firebase Auth user not found, checking Firebase Database...")
                        // First check Firebase Database, then MySQL
                        checkUserInFirebaseDatabaseAndCreateAuth(email, password)
                    } else {
                        showLoading(false)
                        val errorMessage = when {
                            e.message?.contains("wrong-password", ignoreCase = true) == true ->
                                "Maling password. Subukan ulit."
                            e.message?.contains("invalid-email", ignoreCase = true) == true ->
                                "Invalid email format."
                            e.message?.contains("user-disabled", ignoreCase = true) == true ->
                                "Ang account na ito ay naka-disable."
                            e.message?.contains("too-many-requests", ignoreCase = true) == true ->
                                "Masyadong maraming failed attempts. Subukan ulit mamaya."
                            else -> "Login failed: ${e.message ?: "Unknown error"}"
                        }
                        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                    }
                }
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error during Firebase login: ${e.message}", e)
            showLoading(false)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    /**
     * Check if user exists in Firebase Database and create Firebase Auth account
     */
    private fun checkUserInFirebaseDatabaseAndCreateAuth(email: String, password: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("SimpleLoginActivity", "Checking if user exists in Firebase Database: $email")
                
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                
                // Try to find user by email in Firebase Database
                val database = com.example.hiddencapp.utils.FirebaseInitializer.getDatabase()
                val usersRef = database.getReference("user")
                
                // Use suspendCancellableCoroutine to convert callback to coroutine
                val snapshot = suspendCancellableCoroutine<com.google.firebase.database.DataSnapshot> { continuation ->
                    usersRef.get()
                        .addOnSuccessListener { dataSnapshot: com.google.firebase.database.DataSnapshot ->
                            continuation.resume(dataSnapshot)
                        }
                        .addOnFailureListener { exception: Exception ->
                            continuation.resumeWithException(exception)
                        }
                }
                
                var foundUser: com.example.hiddencapp.models.User? = null
                
                if (snapshot.exists()) {
                    for (child in snapshot.children) {
                        try {
                            val userData = child.value as? Map<*, *>
                            val userEmail = userData?.get("email")?.toString() ?: ""
                            
                            if (userEmail.equals(email, ignoreCase = true)) {
                                // Found user in Firebase Database
                                foundUser = firebaseHelper.getUser(child.key ?: "")
                                android.util.Log.d("SimpleLoginActivity", "User found in Firebase Database: ${foundUser?.username}")
                                break
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error parsing user data: ${e.message}", e)
                        }
                    }
                }
                
                runOnUiThread {
                    if (foundUser != null) {
                        // User exists in Firebase Database - create Firebase Auth account
                        android.util.Log.d("SimpleLoginActivity", "User exists in Firebase Database, creating Firebase Auth account...")
                        createFirebaseAuthAccountFromDatabaseUser(email, password, foundUser)
                    } else {
                        // User not found in Firebase Database - check MySQL
                        android.util.Log.d("SimpleLoginActivity", "User not found in Firebase Database, checking MySQL...")
                        checkUserExistsInMySQLAndCreateFirebase(email, password)
                    }
                }
                
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error checking Firebase Database: ${e.message}", e)
                runOnUiThread {
                    // Fallback to MySQL check
                    checkUserExistsInMySQLAndCreateFirebase(email, password)
                }
            }
        }
    }
    
    /**
     * Create Firebase Auth account from Firebase Database user
     * Note: This will create a NEW Firebase Auth account. The password provided must be used to create the account.
     */
    private fun createFirebaseAuthAccountFromDatabaseUser(email: String, password: String, user: com.example.hiddencapp.models.User) {
        try {
            android.util.Log.d("SimpleLoginActivity", "User found in Firebase Database. Creating Firebase Auth account for: $email")
            
            val auth = getFirebaseAuth()
            
            // Try to create Firebase Auth account with provided password
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        android.util.Log.d("SimpleLoginActivity", "Firebase Auth account created successfully")
                        
                        // Update user UID in Firebase Database to match Firebase Auth UID
                        val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                        val updatedUser = user.copy(
                            uid = firebaseUser.uid,
                            lastLoginAt = System.currentTimeMillis()
                        )
                        firebaseHelper.saveUser(updatedUser)
                        
                        // Navigate to dashboard
                        val fullName = "${user.first_name} ${user.last_name}".trim().ifEmpty { user.username }
                        showLoading(false)
                        Toast.makeText(this, "Account activated! Login successful!", Toast.LENGTH_SHORT).show()
                        navigateToDashboard(fullName, user.role, email)
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("SimpleLoginActivity", "Failed to create Firebase Auth account: ${e.message}", e)
                    
                    // If account already exists, try to sign in with provided password
                    if (e.message?.contains("email-already-in-use", ignoreCase = true) == true ||
                        e.message?.contains("ERROR_EMAIL_ALREADY_IN_USE", ignoreCase = true) == true) {
                        android.util.Log.d("SimpleLoginActivity", "Email already in Firebase Auth, trying to sign in...")
                        auth.signInWithEmailAndPassword(email, password)
                            .addOnSuccessListener { authResult ->
                                val firebaseUser = authResult.user
                                if (firebaseUser != null) {
                                    // Update user UID if different
                                    val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                                    if (user.uid != firebaseUser.uid) {
                                        val updatedUser = user.copy(
                                            uid = firebaseUser.uid,
                                            lastLoginAt = System.currentTimeMillis()
                                        )
                                        firebaseHelper.saveUser(updatedUser)
                                    }
                                    
                                    val fullName = "${user.first_name} ${user.last_name}".trim().ifEmpty { user.username }
                                    showLoading(false)
                                    Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                                    navigateToDashboard(fullName, user.role, email)
                                }
                            }
                            .addOnFailureListener { signInError ->
                                showLoading(false)
                                val errorMsg = when {
                                    signInError.message?.contains("wrong-password", ignoreCase = true) == true ->
                                        "Maling password. Kung nakalimutan mo ang password, pwedeng mag-reset ng password sa Firebase Console o contact support."
                                    signInError.message?.contains("user-disabled", ignoreCase = true) == true ->
                                        "Ang account na ito ay naka-disable. Contact support."
                                    else ->
                                        "Hindi makapag-login. Kung nakalimutan mo ang password, contact support para sa password reset."
                                }
                                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
                            }
                    } else if (e.message?.contains("weak-password", ignoreCase = true) == true) {
                        showLoading(false)
                        Toast.makeText(
                            this,
                            "Ang password ay masyadong mahina. Dapat ay at least 6 characters.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        showLoading(false)
                        Toast.makeText(
                            this,
                            "Hindi makagawa ng account: ${e.message}. Kung may problema, contact support.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error creating Firebase Auth account: ${e.message}", e)
            showLoading(false)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    /**
     * Check if user exists in MySQL and create Firebase account
     */
    private fun checkUserExistsInMySQLAndCreateFirebase(email: String, password: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("SimpleLoginActivity", "Checking if user exists in MySQL: $email")
                
                val json = JSONObject()
                json.put("email", email)
                
                val body = json.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url(ApiConfig.CHECK_USER)
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .build()
                
                val response = client.newCall(request).execute()
                val responseBody = response.body?.string() ?: "{}"
                
                runOnUiThread {
                    if (response.isSuccessful) {
                        try {
                            val jsonResponse = JSONObject(responseBody)
                            val exists = jsonResponse.optBoolean("exists", false)
                            
                            if (exists) {
                                // User exists in MySQL - create Firebase account
                                android.util.Log.d("SimpleLoginActivity", "User exists in MySQL, creating Firebase account...")
                                createFirebaseAccountFromMySQL(email, password, jsonResponse.optJSONObject("user"))
                            } else {
                                showLoading(false)
                                Toast.makeText(
                                    this@SimpleLoginActivity,
                                    "Account not found. Please register first.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error parsing response: ${e.message}", e)
                            showLoading(false)
                            Toast.makeText(this@SimpleLoginActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        showLoading(false)
                        Toast.makeText(
                            this@SimpleLoginActivity,
                            "Cannot verify account. Please check your connection.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    response.close()
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error checking MySQL: ${e.message}", e)
                runOnUiThread {
                    showLoading(false)
                    Toast.makeText(
                        this@SimpleLoginActivity,
                        "Cannot connect to server. Please check your internet connection.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
    
    /**
     * Create Firebase account from MySQL user data
     */
    private fun createFirebaseAccountFromMySQL(email: String, password: String, userObj: org.json.JSONObject?) {
        try {
            android.util.Log.d("SimpleLoginActivity", "Creating Firebase account for: $email")
            
            val auth = getFirebaseAuth()
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        android.util.Log.d("SimpleLoginActivity", "Firebase account created successfully")
                        
                        // Sync user data to Firebase
                        syncUserDataToFirebase(firebaseUser, userObj)
                        
                        // Navigate to dashboard
                        val userRole = userObj?.optString("role", "customer") ?: "customer"
                        val username = userObj?.optString("username", email) ?: email
                        val firstName = userObj?.optString("first_name", "") ?: ""
                        val lastName = userObj?.optString("last_name", "") ?: ""
                        val fullName = "$firstName $lastName".trim().ifEmpty { username }
                        
                        Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                        navigateToDashboard(fullName, userRole, email)
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("SimpleLoginActivity", "Failed to create Firebase account: ${e.message}", e)
                    showLoading(false)
                    Toast.makeText(
                        this,
                        "Account exists but cannot sync with Firebase: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error creating Firebase account: ${e.message}", e)
            showLoading(false)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    /**
     * Create or sign in to Firebase account after MySQL login
     */
    private fun createOrSignInFirebaseAccount(email: String, password: String, username: String, role: String) {
        try {
            val auth = getFirebaseAuth()
            
            // Try to sign in first
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        android.util.Log.d("SimpleLoginActivity", "Firebase sign in successful")
                        showLoading(false)
                        Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                        navigateToDashboard(username, role, email)
                    }
                }
                .addOnFailureListener { e ->
                    if (e.message?.contains("user-not-found", ignoreCase = true) == true) {
                        // Create Firebase account
                        auth.createUserWithEmailAndPassword(email, password)
                            .addOnSuccessListener { authResult ->
                                val firebaseUser = authResult.user
                                if (firebaseUser != null) {
                                    android.util.Log.d("SimpleLoginActivity", "Firebase account created")
                                    showLoading(false)
                                    Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                                    navigateToDashboard(username, role, email)
                                }
                            }
                            .addOnFailureListener { createError ->
                                android.util.Log.e("SimpleLoginActivity", "Failed to create Firebase account: ${createError.message}", createError)
                                showLoading(false)
                                // Allow login anyway since MySQL login succeeded
                                Toast.makeText(this, "Login successful! (Firebase sync pending)", Toast.LENGTH_SHORT).show()
                                navigateToDashboard(username, role, email)
                            }
                    } else {
                        showLoading(false)
                        // Allow login anyway since MySQL login succeeded
                        Toast.makeText(this, "Login successful! (Firebase sync pending)", Toast.LENGTH_SHORT).show()
                        navigateToDashboard(username, role, email)
                    }
                }
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error with Firebase: ${e.message}", e)
            showLoading(false)
            // Allow login anyway since MySQL login succeeded
            Toast.makeText(this, "Login successful! (Firebase sync pending)", Toast.LENGTH_SHORT).show()
            navigateToDashboard(username, role, email)
        }
    }
    
    /**
     * Sync user data to Firebase Realtime Database
     */
    private fun syncUserDataToFirebase(firebaseUser: FirebaseUser, userObj: org.json.JSONObject?) {
        try {
            val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
            val user = com.example.hiddencapp.models.User(
                uid = firebaseUser.uid,
                email = firebaseUser.email ?: "",
                username = userObj?.optString("username", "") ?: "",
                first_name = userObj?.optString("first_name", "") ?: "",
                last_name = userObj?.optString("last_name", "") ?: "",
                phone = userObj?.optString("phone", "") ?: "",
                role = userObj?.optString("role", "customer") ?: "customer",
                avatarRes = com.example.hiddencapp.R.drawable.logo
            )
            firebaseHelper.saveUser(user)
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error syncing user data: ${e.message}", e)
        }
    }
    
    /**
     * Check if user exists in MySQL database
     */
    private fun checkUserInMySQL(email: String, firebaseUser: FirebaseUser) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("SimpleLoginActivity", "Checking user in Firebase Realtime Database first: $email")
                
                // FIRST: Check Firebase Realtime Database for user role (primary source)
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                val firebaseDbUser = firebaseHelper.getUser(firebaseUser.uid)
                
                if (firebaseDbUser != null) {
                    // User found in Firebase Database - use role from Firebase Database
                    android.util.Log.d("SimpleLoginActivity", "✅ User found in Firebase Database. Role: ${firebaseDbUser.role}")
                    
                    val fullName = "${firebaseDbUser.first_name} ${firebaseDbUser.last_name}".trim().ifEmpty { firebaseDbUser.username }
                    
                    runOnUiThread {
                        showLoading(false)
                        Toast.makeText(
                            this@SimpleLoginActivity,
                            "Login successful!",
                            Toast.LENGTH_SHORT
                        ).show()
                        
                        // Navigate to dashboard with role from Firebase Database
                        navigateToDashboard(fullName, firebaseDbUser.role, firebaseDbUser.email)
                    }
                    return@launch
                }
                
                // If not found in Firebase Database, check MySQL as fallback
                android.util.Log.d("SimpleLoginActivity", "User not found in Firebase Database, checking MySQL: $email")
                
                // Call Flask API to check if user exists
                val json = JSONObject()
                json.put("email", email)
                
                val body = json.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url(ApiConfig.CHECK_USER)
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .build()
                
                val response = client.newCall(request).execute()
                val responseBody = response.body?.string() ?: "{}"
                
                android.util.Log.d("SimpleLoginActivity", "MySQL check response: $responseBody")
                
                runOnUiThread {
                    showLoading(false)
                    
                    if (response.isSuccessful) {
                        try {
                            val jsonResponse = JSONObject(responseBody)
                            val exists = jsonResponse.optBoolean("exists", false)
                            
                            if (exists) {
                                // User exists in MySQL - allow login
                                val userObj = jsonResponse.optJSONObject("user")
                                val userRole = userObj?.optString("role", "customer") ?: "customer"
                                val username = userObj?.optString("username", email) ?: email
                                val firstName = userObj?.optString("first_name", "") ?: ""
                                val lastName = userObj?.optString("last_name", "") ?: ""
                                val fullName = "$firstName $lastName".trim().ifEmpty { username }
                                
                                android.util.Log.d("SimpleLoginActivity", "User verified in MySQL. Role: $userRole")
                                
                                Toast.makeText(
                                    this@SimpleLoginActivity,
                                    "Login successful!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                
                                // Navigate to dashboard
                                navigateToDashboard(fullName, userRole, email)
                            } else {
                                // User does NOT exist in MySQL but exists in Firebase
                                // Check Firebase Database again for role (might have been created after initial check)
                                android.util.Log.w("SimpleLoginActivity", "User not found in MySQL, checking Firebase Database again for role...")
                                
                                // Check Firebase Database in coroutine (since getUser is suspend function)
                                CoroutineScope(Dispatchers.IO).launch {
                                    try {
                                        val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                                        val firebaseDbUser = firebaseHelper.getUser(firebaseUser.uid)
                                        
                                val firebaseEmail = firebaseUser.email ?: email
                                val firebaseDisplayName = firebaseUser.displayName ?: firebaseEmail.split("@")[0]
                                
                                        // Use role from Firebase Database if found, otherwise default to customer
                                        val userRole = if (firebaseDbUser != null) {
                                            android.util.Log.d("SimpleLoginActivity", "✅ Found user in Firebase Database with role: ${firebaseDbUser.role}")
                                            firebaseDbUser.role
                                        } else {
                                            android.util.Log.w("SimpleLoginActivity", "⚠️ User not found in Firebase Database, defaulting to customer")
                                            "customer"
                                        }
                                        
                                        runOnUiThread {
                                Toast.makeText(
                                    this@SimpleLoginActivity,
                                                "Login successful!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                
                                            // Navigate to dashboard with correct role
                                            navigateToDashboard(firebaseDisplayName, userRole, firebaseEmail)
                                        }
                                    } catch (dbError: Exception) {
                                        android.util.Log.e("SimpleLoginActivity", "Error checking Firebase Database: ${dbError.message}", dbError)
                                        runOnUiThread {
                                            val firebaseEmail = firebaseUser.email ?: email
                                            val firebaseDisplayName = firebaseUser.displayName ?: firebaseEmail.split("@")[0]
                                            // Fallback to customer role if Firebase Database check fails
                                            navigateToDashboard(firebaseDisplayName, "customer", firebaseEmail)
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error parsing MySQL check response: ${e.message}", e)
                            Toast.makeText(
                                this@SimpleLoginActivity,
                                "Error verifying account. Please try again.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        android.util.Log.e("SimpleLoginActivity", "MySQL check failed: ${response.code}")
                        // If MySQL check fails but Firebase auth succeeded, allow login anyway
                        // Check Firebase Database for role
                        android.util.Log.w("SimpleLoginActivity", "MySQL check failed, checking Firebase Database for role...")
                        
                        // Check Firebase Database in coroutine (since getUser is suspend function)
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                                val firebaseDbUser = firebaseHelper.getUser(firebaseUser.uid)
                                
                        val firebaseEmail = firebaseUser.email ?: email
                        val firebaseDisplayName = firebaseUser.displayName ?: firebaseEmail.split("@")[0]
                        
                                // Use role from Firebase Database if found, otherwise default to customer
                                val userRole = if (firebaseDbUser != null) {
                                    android.util.Log.d("SimpleLoginActivity", "✅ Found user in Firebase Database with role: ${firebaseDbUser.role}")
                                    firebaseDbUser.role
                                } else {
                                    android.util.Log.w("SimpleLoginActivity", "⚠️ User not found in Firebase Database, defaulting to customer")
                                    "customer"
                                }
                                
                                runOnUiThread {
                        Toast.makeText(
                            this@SimpleLoginActivity,
                                        "Login successful!",
                            Toast.LENGTH_SHORT
                        ).show()
                        
                                    // Navigate to dashboard with correct role
                                    navigateToDashboard(firebaseDisplayName, userRole, firebaseEmail)
                                }
                            } catch (dbError: Exception) {
                                android.util.Log.e("SimpleLoginActivity", "Error checking Firebase Database: ${dbError.message}", dbError)
                                runOnUiThread {
                                    val firebaseEmail = firebaseUser.email ?: email
                                    val firebaseDisplayName = firebaseUser.displayName ?: firebaseEmail.split("@")[0]
                                    // Fallback to customer role if Firebase Database check fails
                                    navigateToDashboard(firebaseDisplayName, "customer", firebaseEmail)
                                }
                            }
                        }
                    }
                    response.close()
                }
                
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error checking user: ${e.message}", e)
                
                // Check Firebase Database for role in coroutine
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                        val firebaseDbUser = firebaseHelper.getUser(firebaseUser.uid)
                        
                        val firebaseEmail = firebaseUser.email ?: email
                        val firebaseDisplayName = firebaseUser.displayName ?: firebaseEmail.split("@")[0]
                        
                        // Use role from Firebase Database if found, otherwise default to customer
                        val userRole = if (firebaseDbUser != null) {
                            android.util.Log.d("SimpleLoginActivity", "✅ Found user in Firebase Database with role: ${firebaseDbUser.role}")
                            firebaseDbUser.role
                        } else {
                            android.util.Log.w("SimpleLoginActivity", "⚠️ User not found in Firebase Database, defaulting to customer")
                            "customer"
                        }
                        
                runOnUiThread {
                    showLoading(false)
                    
                    if (e.message?.contains("Failed to connect", ignoreCase = true) == true ||
                        e.message?.contains("EHOSTUNREACH", ignoreCase = true) == true ||
                        e.message?.contains("Connection refused", ignoreCase = true) == true) {
                        
                        android.util.Log.w("SimpleLoginActivity", "Flask server not available, but allowing login since Firebase auth succeeded")
                        
                        Toast.makeText(
                            this@SimpleLoginActivity,
                                    "Login successful!",
                            Toast.LENGTH_SHORT
                        ).show()
                        
                                // Navigate to dashboard with correct role from Firebase Database
                                navigateToDashboard(firebaseDisplayName, userRole, firebaseEmail)
                    } else {
                        // Other errors - show error but don't block
                        val errorMsg = when {
                            e.message?.contains("timeout", ignoreCase = true) == true ->
                                "Connection timeout, but login allowed"
                            else -> "Network error, but login allowed"
                        }
                        Toast.makeText(this@SimpleLoginActivity, errorMsg, Toast.LENGTH_SHORT).show()
                        
                                // Still allow login since Firebase auth succeeded, use role from Firebase Database
                                navigateToDashboard(firebaseDisplayName, userRole, firebaseEmail)
                            }
                        }
                    } catch (dbError: Exception) {
                        android.util.Log.e("SimpleLoginActivity", "Error checking Firebase Database: ${dbError.message}", dbError)
                        runOnUiThread {
                            showLoading(false)
                        val firebaseEmail = firebaseUser.email ?: email
                        val firebaseDisplayName = firebaseUser.displayName ?: firebaseEmail.split("@")[0]
                            // Fallback to customer role if Firebase Database check fails
                        navigateToDashboard(firebaseDisplayName, "customer", firebaseEmail)
                        }
                    }
                }
            }
        }
    }

    private fun validateInput(email: String, password: String): Boolean {
        var isValid = true
        
        // Clear previous errors
        binding.tilUsername.error = null
        binding.tilPassword.error = null
        
        if (email.isEmpty()) {
            binding.tilUsername.error = "Email is required"
            android.util.Log.w("SimpleLoginActivity", "Validation: Email is empty")
            isValid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilUsername.error = "Please enter a valid email"
            android.util.Log.w("SimpleLoginActivity", "Validation: Invalid email format")
            isValid = false
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = "Password is required"
            android.util.Log.w("SimpleLoginActivity", "Validation: Password is empty")
            isValid = false
        } else if (password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"
            android.util.Log.w("SimpleLoginActivity", "Validation: Password too short")
            isValid = false
        }

        android.util.Log.d("SimpleLoginActivity", "Validation result: $isValid")
        return isValid
    }

    private fun detectUserRole(username: String): String {
        // Demo role detection logic - you can replace this with actual database lookup
        return when {
            username.lowercase().contains("rider") -> "rider"
            username.lowercase().contains("waiter") -> "waiter"
            username.lowercase().contains("cook") -> "cook"
            username.lowercase().contains("cashier") -> "cashier"
            else -> "customer"
        }
    }

    private fun navigateToDashboard(username: String, userRole: String, email: String) {
        android.util.Log.d("SimpleLoginActivity", "Navigating to dashboard. Role: $userRole, Email: $email")
        
        // Load user data from Firebase (cart and orders) before navigating
        // IMPORTANT: Load user data FIRST to get the correct role from Firebase Database
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("SimpleLoginActivity", "Loading user data from Firebase...")
                
                // Get current Firebase user once
                val firebaseUser = getFirebaseAuth().currentUser
                var finalRole = userRole.lowercase()  // Default to passed role
                
                if (firebaseUser != null) {
                    // Load user from Firebase Database - THIS IS THE PRIMARY SOURCE FOR ROLE
                    val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                    val user = firebaseHelper.getUser(firebaseUser.uid)
                    
                    if (user != null) {
                        // User data found in Firebase Database - USE ROLE FROM FIREBASE DATABASE
                        com.example.hiddencapp.data.managers.DataManager.currentUserData = user
                        finalRole = user.role.lowercase()  // Override with role from Firebase Database
                        android.util.Log.d("SimpleLoginActivity", "✅ User data loaded from Firebase Database. Role: ${user.role}, Email: ${user.email}, Username: ${user.username}")
                    } else {
                        // User data not found in Firebase Database - create it from Firebase Auth
                        android.util.Log.w("SimpleLoginActivity", "User data not found in Firebase Database, creating from Auth data")
                        val displayName = firebaseUser.displayName ?: ""
                        val nameParts = displayName.trim().split("\\s+".toRegex())
                        val firstName = nameParts.firstOrNull() ?: ""
                        val lastName = if (nameParts.size > 1) {
                            nameParts.drop(1).joinToString(" ")
                        } else {
                            ""
                        }
                        
                        val newUser = User(
                            uid = firebaseUser.uid,
                            id = 0,
                            username = displayName.ifEmpty { email.split("@")[0] },
                            email = email,
                            phone = "",
                            name = displayName,
                            first_name = firstName,
                            last_name = lastName,
                            role = userRole.lowercase(),
                            avatarRes = com.example.hiddencapp.R.drawable.logo,
                            isActive = true,
                            createdAt = System.currentTimeMillis(),
                            created_at = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis(),
                            updated_at = System.currentTimeMillis(),
                            lastLoginAt = System.currentTimeMillis()
                        )
                        
                        // Save to Firebase Database
                        firebaseHelper.saveUser(newUser)
                        
                        // Set in DataManager
                        com.example.hiddencapp.data.managers.DataManager.currentUserData = newUser
                        android.util.Log.d("SimpleLoginActivity", "Created and saved user data: ${newUser.email}, Role: ${newUser.role}")
                    }
                    
                    // Set current user in DataManager (for riders)
                    if (finalRole == "rider") {
                        com.example.hiddencapp.data.managers.DataManager.setCurrentUser(username, finalRole)
                    }
                    
                    // Load user's cart from Firebase (separate per account)
                    com.example.hiddencapp.data.managers.DataManager.onUserLogin(firebaseUser.uid)
                    android.util.Log.d("SimpleLoginActivity", "User cart loaded for: ${firebaseUser.uid}")
                }
                
                // Load orders from Firebase
                val ordersSuccess = com.example.hiddencapp.data.managers.DataManager.loadOrdersFromFirebase()
                android.util.Log.d("SimpleLoginActivity", "Orders loaded: $ordersSuccess")
                
                // Navigate to dashboard AFTER loading user data (to ensure correct role)
                runOnUiThread {
                    android.util.Log.d("SimpleLoginActivity", "✅ Final role determined: $finalRole")
                    
                    val intent = when (finalRole) {
                        "rider" -> {
                            android.util.Log.d("SimpleLoginActivity", "🚴 Navigating to Rider Dashboard")
                            Intent(this@SimpleLoginActivity, RiderDashboardActivity::class.java)
                        }
                        "waiter" -> Intent(this@SimpleLoginActivity, WaiterDashboardActivity::class.java)
                        "cook" -> Intent(this@SimpleLoginActivity, CookDashboardActivity::class.java)
                        "cashier" -> Intent(this@SimpleLoginActivity, CashierDashboardActivity::class.java)
                        else -> {
                            android.util.Log.d("SimpleLoginActivity", "🛒 Navigating to Customer Dashboard")
                            Intent(this@SimpleLoginActivity, CustomerDashboardActivity::class.java)
                        }
                    }
                    
                    // Pass user info to dashboard
                    intent.putExtra("username", username)
                    intent.putExtra("userRole", finalRole)
                    intent.putExtra("email", email)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error loading user data: ${e.message}", e)
                // On error, still navigate but use the passed role
                runOnUiThread {
        val intent = when (userRole.lowercase()) {
            "rider" -> Intent(this@SimpleLoginActivity, RiderDashboardActivity::class.java)
            "waiter" -> Intent(this@SimpleLoginActivity, WaiterDashboardActivity::class.java)
            "cook" -> Intent(this@SimpleLoginActivity, CookDashboardActivity::class.java)
            "cashier" -> Intent(this@SimpleLoginActivity, CashierDashboardActivity::class.java)
            else -> Intent(this@SimpleLoginActivity, CustomerDashboardActivity::class.java)
        }
        
        intent.putExtra("username", username)
        intent.putExtra("userRole", userRole.lowercase())
        intent.putExtra("email", email)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
                }
            }
        }
    }

    private fun showLoading(show: Boolean) {
        binding.btnLogin.isEnabled = !show
        binding.btnLogin.text = if (show) "Logging in..." else "Login"
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun showJobHiringDialog() {
        // Show loading dialog first
        val loadingDialog = AlertDialog.Builder(this)
            .setTitle("Loading...")
            .setMessage("Fetching job postings...")
            .setCancelable(false)
            .create()
        loadingDialog.show()

        // Fetch job postings from Firebase
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                val jobPostings = firebaseHelper.getJobPostings()
                
                runOnUiThread {
                    loadingDialog.dismiss()
                    
                    if (jobPostings.isEmpty()) {
                        // No job postings found
                        AlertDialog.Builder(this@SimpleLoginActivity)
                            .setTitle("We're Hiring!")
                            .setMessage("Currently, there are no active job postings. Please check back later!")
                            .setPositiveButton("Close") { dialog, _ ->
                                dialog.dismiss()
                            }
                            .show()
                        return@runOnUiThread
                    }
                    
                    // Create custom dialog with job postings list
                    showJobPostingsListDialog(jobPostings)
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error fetching job postings: ${e.message}", e)
                runOnUiThread {
                    loadingDialog.dismiss()
                    Toast.makeText(this@SimpleLoginActivity, "Error loading job postings. Please try again later.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun showJobPostingsListDialog(jobPostings: List<JobPosting>) {
        // Create custom view for dialog
        val dialogView = LayoutInflater.from(this).inflate(
            com.example.hiddencapp.R.layout.dialog_job_postings_list, null
        )
        
        val container = dialogView.findViewById<android.widget.LinearLayout>(
            com.example.hiddencapp.R.id.containerJobPostings
        )
        val emptyState = dialogView.findViewById<android.widget.TextView>(
            com.example.hiddencapp.R.id.tvEmptyState
        )
        
        // Create and show dialog first
        val listDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setNegativeButton("Close") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
        
        if (jobPostings.isEmpty()) {
            container.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            container.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
            
            // Create card for each job posting
            jobPostings.forEach { job ->
                val cardView = LayoutInflater.from(this).inflate(
                    com.example.hiddencapp.R.layout.item_job_posting_card, container, false
                )
                
                val tvJobTitle = cardView.findViewById<android.widget.TextView>(
                    com.example.hiddencapp.R.id.tvJobTitle
                )
                val tvDepartment = cardView.findViewById<android.widget.TextView>(
                    com.example.hiddencapp.R.id.tvDepartment
                )
                val tvLocation = cardView.findViewById<android.widget.TextView>(
                    com.example.hiddencapp.R.id.tvLocation
                )
                val tvJobType = cardView.findViewById<android.widget.TextView>(
                    com.example.hiddencapp.R.id.tvJobType
                )
                val tvSalary = cardView.findViewById<android.widget.TextView>(
                    com.example.hiddencapp.R.id.tvSalary
                )
                val tvDescription = cardView.findViewById<android.widget.TextView>(
                    com.example.hiddencapp.R.id.tvDescription
                )
                val btnInquire = cardView.findViewById<com.google.android.material.button.MaterialButton>(
                    com.example.hiddencapp.R.id.btnInquire
                )
                
                // Set job data
                tvJobTitle.text = job.title
                
                if (job.department.isNotEmpty()) {
                    tvDepartment.text = "Department: ${job.department}"
                    tvDepartment.visibility = View.VISIBLE
                } else {
                    tvDepartment.visibility = View.GONE
                }
                
                if (job.location.isNotEmpty()) {
                    tvLocation.text = "Location: ${job.location}"
                    tvLocation.visibility = View.VISIBLE
                } else {
                    tvLocation.visibility = View.GONE
                }
                
                if (job.jobType.isNotEmpty()) {
                    tvJobType.text = "Type: ${job.jobType}"
                    tvJobType.visibility = View.VISIBLE
                } else {
                    tvJobType.visibility = View.GONE
                }
                
                if (job.salary.isNotEmpty()) {
                    tvSalary.text = "Salary: ${job.salary}"
                    tvSalary.visibility = View.VISIBLE
                } else {
                    tvSalary.visibility = View.GONE
                }
                
                if (job.description.isNotEmpty()) {
                    val description = if (job.description.length > 100) {
                        job.description.substring(0, 100) + "..."
                    } else {
                        job.description
                    }
                    tvDescription.text = description
                    tvDescription.visibility = View.VISIBLE
                } else {
                    tvDescription.visibility = View.GONE
                }
                
                // Set Inquire button click listener - close list dialog and show application form
                btnInquire.setOnClickListener {
                    listDialog.dismiss()
                    showJobApplicationForm(job)
                }
                
                container.addView(cardView)
            }
        }
        
        listDialog.setOnShowListener {
            listDialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(
                getColor(com.example.hiddencapp.R.color.text_secondary)
            )
        }
        
        listDialog.show()
    }
    
    private fun showJobApplicationForm(job: JobPosting) {
        try {
            android.util.Log.d("SimpleLoginActivity", "=== START: Showing job application form for: ${job.title} ===")
            
            // Create custom view for application form
            android.util.Log.d("SimpleLoginActivity", "Step 1: Inflating dialog layout...")
            val formBinding = try {
                DialogJobApplicationBinding.inflate(LayoutInflater.from(this))
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error inflating dialog layout: ${e.message}", e)
                e.printStackTrace()
                Toast.makeText(this, "Error loading application form. Please try again.", Toast.LENGTH_LONG).show()
                return
            }
            android.util.Log.d("SimpleLoginActivity", "Step 1: Dialog layout inflated successfully")
            
            // Determine job role from department or title
            android.util.Log.d("SimpleLoginActivity", "Step 2: Determining job role...")
            val jobRole = try {
                determineJobRole(job.department.lowercase(), job.title.lowercase())
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error determining job role: ${e.message}", e)
                "other"
            }
            android.util.Log.d("SimpleLoginActivity", "Step 2: Detected job role: $jobRole")
            
            // Set job information
            android.util.Log.d("SimpleLoginActivity", "Step 3: Setting job information...")
            try {
                formBinding.tvJobTitle.text = job.title
                formBinding.tvJobDepartment.text = job.department.ifEmpty { "General" }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error setting job information: ${e.message}", e)
            }
            android.util.Log.d("SimpleLoginActivity", "Step 3: Job information set")
            
            // Set role-specific requirements
            android.util.Log.d("SimpleLoginActivity", "Step 4: Setting requirements...")
            try {
                val requirementsText = getRoleSpecificRequirements(jobRole, job.requirements)
                formBinding.tvRequirements.text = requirementsText
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error setting requirements: ${e.message}", e)
            }
            android.util.Log.d("SimpleLoginActivity", "Step 4: Requirements set")
            
            // Show/hide fields based on role
            android.util.Log.d("SimpleLoginActivity", "Step 5: Setting up role-based fields...")
            try {
                setupRoleBasedFields(formBinding, jobRole)
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error setting up role-based fields: ${e.message}", e)
            }
            android.util.Log.d("SimpleLoginActivity", "Step 5: Role-based fields set up")
            
            // Store selected file URIs
            android.util.Log.d("SimpleLoginActivity", "Step 6: Initializing file storage...")
            val selectedFiles = mutableMapOf<String, Uri?>()
            selectedFiles["resume"] = null
            selectedFiles["diploma"] = null
            selectedFiles["id"] = null
            selectedFiles["tin"] = null
            selectedFiles["driverLicense"] = null
            selectedFiles["nbiClearance"] = null
            selectedFiles["orcr"] = null
            selectedFiles["vaccination"] = null
            selectedFiles["drugTest"] = null
            
            // Create form state for file picker callback
            android.util.Log.d("SimpleLoginActivity", "Step 7: Creating form state...")
            val formState = JobFormState(
                formBinding = formBinding,
                selectedFiles = selectedFiles,
                currentDocumentType = null
            )
            currentJobFormState = formState
            android.util.Log.d("SimpleLoginActivity", "Step 7: Form state created")
            
            // Create dialog with proper window settings
            android.util.Log.d("SimpleLoginActivity", "Step 8: Creating dialog...")
            val dialog = try {
                val dialogBuilder = AlertDialog.Builder(this)
                    .setView(formBinding.root)
                    .setCancelable(true)
                val createdDialog = dialogBuilder.create()
                
                // Set window properties to handle large content
                createdDialog.window?.let { window ->
                    window.setLayout(
                        (resources.displayMetrics.widthPixels * 0.9).toInt(),
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                
                createdDialog
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error creating dialog: ${e.message}", e)
                e.printStackTrace()
                Toast.makeText(this, "Error creating dialog. Please try again.", Toast.LENGTH_LONG).show()
                return
            }
            android.util.Log.d("SimpleLoginActivity", "Step 8: Dialog created")
            
            // Clear form state when dialog is dismissed
            dialog.setOnDismissListener {
                currentJobFormState = null
                android.util.Log.d("SimpleLoginActivity", "Job application dialog dismissed, form state cleared")
            }
            
            // Setup file upload buttons
            android.util.Log.d("SimpleLoginActivity", "Step 9: Setting up file upload buttons...")
            try {
                setupFileUploadButtons(formBinding, jobRole, filePickerLauncher) { docType ->
                    formState.currentDocumentType = docType
                    android.util.Log.d("SimpleLoginActivity", "Document type set to: $docType")
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error setting up file upload buttons: ${e.message}", e)
                e.printStackTrace()
            }
            android.util.Log.d("SimpleLoginActivity", "Step 9: File upload buttons set up")
            
            // Cancel button
            android.util.Log.d("SimpleLoginActivity", "Step 10: Setting up cancel button...")
            try {
                formBinding.btnCancelApplication.setOnClickListener {
                    dialog.dismiss()
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error setting up cancel button: ${e.message}", e)
            }
            android.util.Log.d("SimpleLoginActivity", "Step 10: Cancel button set up")
            
            // Submit button
            android.util.Log.d("SimpleLoginActivity", "Step 11: Setting up submit button...")
            try {
                formBinding.btnSubmitApplication.setOnClickListener {
                    submitJobApplication(formBinding, job, jobRole, selectedFiles, dialog)
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error setting up submit button: ${e.message}", e)
            }
            android.util.Log.d("SimpleLoginActivity", "Step 11: Submit button set up")
            
            // Show dialog
            android.util.Log.d("SimpleLoginActivity", "Step 12: Showing dialog...")
            try {
                dialog.show()
                android.util.Log.d("SimpleLoginActivity", "=== SUCCESS: Job application dialog shown successfully ===")
                
                // Double-check field visibility after dialog is shown (for cook and rider)
                if (jobRole.lowercase() == "cook" || jobRole.lowercase() == "chef" || jobRole.lowercase() == "rider" || jobRole.lowercase() == "delivery") {
                    android.util.Log.d("SimpleLoginActivity", "Verifying field visibility for $jobRole role after dialog shown")
                    formBinding.tilExperience.visibility = View.GONE
                    formBinding.tilEducation.visibility = View.GONE
                    formBinding.tilCoverLetter.visibility = View.GONE
                    android.util.Log.d("SimpleLoginActivity", "Fields forced to GONE for $jobRole: Experience=${formBinding.tilExperience.visibility}, Education=${formBinding.tilEducation.visibility}, CoverLetter=${formBinding.tilCoverLetter.visibility}")
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error showing dialog: ${e.message}", e)
                e.printStackTrace()
                Toast.makeText(this, "Error showing dialog: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "=== ERROR: Error showing job application form: ${e.message} ===", e)
            e.printStackTrace()
            android.util.Log.e("SimpleLoginActivity", "Stack trace:", e)
            runOnUiThread {
                Toast.makeText(this, "Error loading application form: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun determineJobRole(department: String, title: String): String {
        android.util.Log.d("SimpleLoginActivity", "Determining job role - Department: '$department', Title: '$title'")
        val role = when {
            department.contains("cook", ignoreCase = true) || 
            title.contains("cook", ignoreCase = true) || 
            title.contains("chef", ignoreCase = true) ||
            department.contains("chef", ignoreCase = true) -> {
                android.util.Log.d("SimpleLoginActivity", "✅ Role detected: COOK")
                "cook"
            }
            department.contains("waiter", ignoreCase = true) || 
            title.contains("waiter", ignoreCase = true) || 
            title.contains("server", ignoreCase = true) -> {
                android.util.Log.d("SimpleLoginActivity", "✅ Role detected: WAITER")
                "waiter"
            }
            department.contains("cashier", ignoreCase = true) || 
            title.contains("cashier", ignoreCase = true) -> {
                android.util.Log.d("SimpleLoginActivity", "✅ Role detected: CASHIER")
                "cashier"
            }
            department.contains("rider", ignoreCase = true) || 
            department.contains("delivery", ignoreCase = true) || 
            title.contains("rider", ignoreCase = true) || 
            title.contains("delivery", ignoreCase = true) -> {
                android.util.Log.d("SimpleLoginActivity", "✅ Role detected: RIDER")
                "rider"
            }
            else -> {
                android.util.Log.w("SimpleLoginActivity", "⚠️ Role not matched - defaulting to OTHER (Department: '$department', Title: '$title')")
                "other"
            }
        }
        android.util.Log.d("SimpleLoginActivity", "Final determined role: $role")
        return role
    }
    
    private fun getRoleSpecificRequirements(role: String, customRequirements: String): String {
        val baseRequirements = when (role) {
            "cook" -> {
                "Requirements:\n" +
                "• Resume (required)\n" +
                "• Cooking experience preferred\n" +
                "• Willingness to learn\n" +
                "• Ability to work in a fast-paced environment"
            }
            "waiter" -> {
                "Requirements:\n" +
                "• Resume (required)\n" +
                "• Undergraduate applicants are welcome\n" +
                "• Good communication skills\n" +
                "• Customer service experience preferred"
            }
            "cashier" -> {
                "Requirements:\n" +
                "• Resume (required)\n" +
                "• At least high school graduate\n" +
                "• Basic math skills\n" +
                "• Attention to detail\n" +
                "• Cash handling experience preferred"
            }
            "rider" -> {
                "General Requirements:\n" +
                "• Age: At least 18 years old\n" +
                "• Valid government-issued ID\n" +
                "• Tax Identification Number (TIN)\n" +
                "• Valid driver's license (professional license for motorcycles)\n" +
                "• NBI Clearance\n" +
                "• OR/CR (Official Receipt/Certificate of Registration) if using vehicle\n" +
                "• Smartphone with Android operating system\n" +
                "• Bank Account or e-Wallet (GCash)\n" +
                "• Vaccination Proof (fully vaccinated against COVID-19)\n" +
                "• Drug Test Clearance from accredited laboratory\n" +
                "• Resume (required)"
            }
            else -> {
                if (customRequirements.isNotEmpty()) {
                    if (customRequirements.contains("\n")) {
                        customRequirements.split("\n")
                            .filter { it.trim().isNotEmpty() }
                            .joinToString("\n") { "• ${it.trim()}" }
                    } else {
                        customRequirements
                    }
                } else {
                    "Requirements:\n• Please review the job description for specific requirements.\n• All applicants must meet the basic qualifications for this position."
                }
            }
        }
        return baseRequirements
    }
    
    private fun setupRoleBasedFields(binding: DialogJobApplicationBinding, role: String) {
        android.util.Log.d("SimpleLoginActivity", "Setting up role-based fields for role: $role")
        try {
            when (role.lowercase()) {
                "cook", "chef" -> {
                    // Cook: Resume only, hide Experience, Education, and Cover Letter
                    android.util.Log.d("SimpleLoginActivity", "Configuring fields for COOK role - hiding Experience, Education, Cover Letter")
                    binding.cardResume.visibility = View.VISIBLE
                    binding.cardDiploma.visibility = View.GONE
                    binding.layoutRiderDocuments.visibility = View.GONE
                    binding.tilExperience.visibility = View.GONE
                    binding.tilEducation.visibility = View.GONE
                    binding.tilCoverLetter.visibility = View.GONE
                    android.util.Log.d("SimpleLoginActivity", "Cook fields configured: Experience=${binding.tilExperience.visibility}, Education=${binding.tilEducation.visibility}, CoverLetter=${binding.tilCoverLetter.visibility}")
                }
                "rider", "delivery" -> {
                    // Rider: Only contact info + resume + rider documents, hide Experience, Education, and Cover Letter
                    android.util.Log.d("SimpleLoginActivity", "Configuring fields for RIDER role - hiding Experience, Education, Cover Letter")
                    binding.cardResume.visibility = View.VISIBLE
                    binding.cardDiploma.visibility = View.GONE
                    binding.layoutRiderDocuments.visibility = View.VISIBLE
                    binding.tilExperience.visibility = View.GONE
                    binding.tilEducation.visibility = View.GONE
                    binding.tilCoverLetter.visibility = View.GONE
                    android.util.Log.d("SimpleLoginActivity", "Rider fields configured: Experience=${binding.tilExperience.visibility}, Education=${binding.tilEducation.visibility}, CoverLetter=${binding.tilCoverLetter.visibility}")
                }
                "waiter", "server" -> {
                    // Waiter: Resume only, no diploma required
                    android.util.Log.d("SimpleLoginActivity", "Configuring fields for WAITER role - showing all fields")
                    binding.cardResume.visibility = View.VISIBLE
                    binding.cardDiploma.visibility = View.GONE
                    binding.layoutRiderDocuments.visibility = View.GONE
                    binding.tilExperience.visibility = View.VISIBLE
                    binding.tilEducation.visibility = View.VISIBLE
                    binding.tilCoverLetter.visibility = View.VISIBLE
                }
                "cashier" -> {
                    // Cashier: Resume and Diploma required (at least graduate)
                    android.util.Log.d("SimpleLoginActivity", "Configuring fields for CASHIER role - showing all fields + diploma")
                    binding.cardResume.visibility = View.VISIBLE
                    binding.cardDiploma.visibility = View.VISIBLE
                    binding.layoutRiderDocuments.visibility = View.GONE
                    binding.tilExperience.visibility = View.VISIBLE
                    binding.tilEducation.visibility = View.VISIBLE
                    binding.tilCoverLetter.visibility = View.VISIBLE
                }
                else -> {
                    // Other roles: Resume only by default, show all fields
                    android.util.Log.d("SimpleLoginActivity", "Configuring fields for OTHER role ($role) - showing all fields")
                    binding.cardResume.visibility = View.VISIBLE
                    binding.cardDiploma.visibility = View.GONE
                    binding.layoutRiderDocuments.visibility = View.GONE
                    binding.tilExperience.visibility = View.VISIBLE
                    binding.tilEducation.visibility = View.VISIBLE
                    binding.tilCoverLetter.visibility = View.VISIBLE
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error setting up role-based fields for role $role: ${e.message}", e)
            e.printStackTrace()
            // If error occurs, check role again and ensure cook/rider hide those fields
            try {
                val roleLower = role.lowercase()
                if (roleLower == "cook" || roleLower == "chef" || roleLower == "rider" || roleLower == "delivery") {
                    // Force hide for cook and rider even on error
                    android.util.Log.d("SimpleLoginActivity", "Error occurred, but forcing hide for cook/rider role")
                    binding.tilExperience.visibility = View.GONE
                    binding.tilEducation.visibility = View.GONE
                    binding.tilCoverLetter.visibility = View.GONE
                } else {
                    // For other roles, show fields on error
                    binding.tilExperience.visibility = View.VISIBLE
                    binding.tilEducation.visibility = View.VISIBLE
                    binding.tilCoverLetter.visibility = View.VISIBLE
                }
                binding.cardResume.visibility = View.VISIBLE
                binding.cardDiploma.visibility = View.GONE
                if (roleLower == "rider" || roleLower == "delivery") {
                    binding.layoutRiderDocuments.visibility = View.VISIBLE
                } else {
                    binding.layoutRiderDocuments.visibility = View.GONE
                }
            } catch (e2: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Critical error setting default visibility: ${e2.message}", e2)
                e2.printStackTrace()
            }
        }
    }
    
    private fun setupFileUploadButtons(
        binding: DialogJobApplicationBinding,
        role: String,
        filePickerLauncher: ActivityResultLauncher<String>,
        onDocumentTypeSelected: (String) -> Unit
    ) {
        try {
            android.util.Log.d("SimpleLoginActivity", "Setting up file upload buttons for role: $role")
            
            // Resume upload (all roles) - always visible
            try {
                binding.btnUploadResume.setOnClickListener {
                    try {
                        android.util.Log.d("SimpleLoginActivity", "Resume upload button clicked")
                        onDocumentTypeSelected("resume")
                        filePickerLauncher.launch("application/pdf")
                    } catch (e: Exception) {
                        android.util.Log.e("SimpleLoginActivity", "Error launching file picker for resume: ${e.message}", e)
                        e.printStackTrace()
                        Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error setting up resume upload button: ${e.message}", e)
            }
            
            // Diploma upload (cashier and other roles that need it)
            if (role == "cashier" || role == "other") {
                try {
                    binding.btnUploadDiploma.setOnClickListener {
                        try {
                            android.util.Log.d("SimpleLoginActivity", "Diploma upload button clicked")
                            onDocumentTypeSelected("diploma")
                            filePickerLauncher.launch("*/*") // Allow PDF and images
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error launching file picker for diploma: ${e.message}", e)
                            e.printStackTrace()
                            Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("SimpleLoginActivity", "Error setting up diploma upload button: ${e.message}", e)
                }
            }
            
            // Rider documents
            if (role == "rider") {
                try {
                    binding.btnUploadID.setOnClickListener {
                        try {
                            onDocumentTypeSelected("id")
                            filePickerLauncher.launch("*/*")
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error launching file picker for ID: ${e.message}", e)
                            Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                    binding.btnUploadTIN.setOnClickListener {
                        try {
                            onDocumentTypeSelected("tin")
                            filePickerLauncher.launch("*/*")
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error launching file picker for TIN: ${e.message}", e)
                            Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                    binding.btnUploadDriverLicense.setOnClickListener {
                        try {
                            onDocumentTypeSelected("driverLicense")
                            filePickerLauncher.launch("*/*")
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error launching file picker for driver license: ${e.message}", e)
                            Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                    binding.btnUploadNBIClearance.setOnClickListener {
                        try {
                            onDocumentTypeSelected("nbiClearance")
                            filePickerLauncher.launch("*/*")
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error launching file picker for NBI clearance: ${e.message}", e)
                            Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                    binding.btnUploadORCR.setOnClickListener {
                        try {
                            onDocumentTypeSelected("orcr")
                            filePickerLauncher.launch("*/*")
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error launching file picker for OR/CR: ${e.message}", e)
                            Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                    binding.btnUploadVaccination.setOnClickListener {
                        try {
                            onDocumentTypeSelected("vaccination")
                            filePickerLauncher.launch("*/*")
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error launching file picker for vaccination: ${e.message}", e)
                            Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                    binding.btnUploadDrugTest.setOnClickListener {
                        try {
                            onDocumentTypeSelected("drugTest")
                            filePickerLauncher.launch("*/*")
                        } catch (e: Exception) {
                            android.util.Log.e("SimpleLoginActivity", "Error launching file picker for drug test: ${e.message}", e)
                            Toast.makeText(this@SimpleLoginActivity, "Error opening file picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("SimpleLoginActivity", "Error setting up rider document upload buttons: ${e.message}", e)
                }
            }
            
            android.util.Log.d("SimpleLoginActivity", "File upload buttons set up successfully for role: $role")
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error setting up file upload buttons: ${e.message}", e)
            e.printStackTrace()
        }
    }
    
    private fun updateFileSelectionUI(binding: DialogJobApplicationBinding, documentType: String, uri: Uri) {
        // Get file name from URI
        val fileName = getFileNameFromUri(uri)
        
        when (documentType) {
            "resume" -> {
                binding.tvResumeFileName.text = fileName ?: "File selected"
                binding.tvResumeFileName.visibility = View.VISIBLE
            }
            "diploma" -> {
                binding.tvDiplomaFileName.text = fileName ?: "File selected"
                binding.tvDiplomaFileName.visibility = View.VISIBLE
            }
            "id" -> {
                binding.tvIDFileName.text = fileName ?: "File selected"
                binding.tvIDFileName.visibility = View.VISIBLE
            }
            "tin" -> {
                binding.tvTINFileName.text = fileName ?: "File selected"
                binding.tvTINFileName.visibility = View.VISIBLE
            }
            "driverLicense" -> {
                binding.tvDriverLicenseFileName.text = fileName ?: "File selected"
                binding.tvDriverLicenseFileName.visibility = View.VISIBLE
            }
            "nbiClearance" -> {
                binding.tvNBIClearanceFileName.text = fileName ?: "File selected"
                binding.tvNBIClearanceFileName.visibility = View.VISIBLE
            }
            "orcr" -> {
                binding.tvORCRFileName.text = fileName ?: "File selected"
                binding.tvORCRFileName.visibility = View.VISIBLE
            }
            "vaccination" -> {
                binding.tvVaccinationFileName.text = fileName ?: "File selected"
                binding.tvVaccinationFileName.visibility = View.VISIBLE
            }
            "drugTest" -> {
                binding.tvDrugTestFileName.text = fileName ?: "File selected"
                binding.tvDrugTestFileName.visibility = View.VISIBLE
            }
        }
    }
    
    private fun getFileNameFromUri(uri: Uri): String? {
        return try {
            var result: String? = null
            if (uri.scheme == "content") {
                val cursor = contentResolver.query(uri, null, null, null, null)
                cursor?.use {
                    if (it.moveToFirst()) {
                        val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex >= 0) {
                            result = it.getString(nameIndex)
                        }
                    }
                }
            }
            if (result == null) {
                result = uri.path
                val cut = result?.lastIndexOf('/')
                if (cut != -1) {
                    result = result?.substring(cut!! + 1)
                }
            }
            result
        } catch (e: Exception) {
            android.util.Log.e("SimpleLoginActivity", "Error getting file name: ${e.message}", e)
            null
        }
    }
    
    private fun submitJobApplication(
        binding: DialogJobApplicationBinding,
        job: JobPosting,
        role: String,
        selectedFiles: MutableMap<String, Uri?>,
        dialog: AlertDialog
    ) {
        // Validate form
        val fullName = binding.etFullName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        
        // Only get experience, education, and cover letter if fields are visible
        val experience = if (binding.tilExperience.visibility == View.VISIBLE) {
            binding.etExperience.text.toString().trim()
        } else {
            ""
        }
        val education = if (binding.tilEducation.visibility == View.VISIBLE) {
            binding.etEducation.text.toString().trim()
        } else {
            ""
        }
        val coverLetter = if (binding.tilCoverLetter.visibility == View.VISIBLE) {
            binding.etCoverLetter.text.toString().trim()
        } else {
            ""
        }
        
        // Clear previous errors
        binding.tilFullName.error = null
        binding.tilEmail.error = null
        binding.tilPhone.error = null
        if (binding.tilExperience.visibility == View.VISIBLE) {
            binding.tilExperience.error = null
        }
        if (binding.tilEducation.visibility == View.VISIBLE) {
            binding.tilEducation.error = null
        }
        if (binding.tilCoverLetter.visibility == View.VISIBLE) {
            binding.tilCoverLetter.error = null
        }
        
        var hasError = false
        
        if (fullName.isEmpty()) {
            binding.tilFullName.error = "Full name is required"
            hasError = true
        }
        
        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Valid email is required"
            hasError = true
        }
        
        if (phone.isEmpty()) {
            binding.tilPhone.error = "Phone number is required"
            hasError = true
        }
        
        // Only validate experience, education, and cover letter if fields are visible
        // (Not required for cook and rider roles - fields are hidden)
        if (binding.tilExperience.visibility == View.VISIBLE && experience.isEmpty()) {
            binding.tilExperience.error = "Work experience is required"
            hasError = true
        }
        
        if (binding.tilEducation.visibility == View.VISIBLE && education.isEmpty()) {
            binding.tilEducation.error = "Education is required"
            hasError = true
        }
        
        if (binding.tilCoverLetter.visibility == View.VISIBLE && coverLetter.isEmpty()) {
            binding.tilCoverLetter.error = "Cover letter is required"
            hasError = true
        }
        
        // Validate required documents based on role
        if (selectedFiles["resume"] == null) {
            Toast.makeText(this, "Please upload your resume", Toast.LENGTH_SHORT).show()
            hasError = true
        }
        
        if (role == "cashier" && selectedFiles["diploma"] == null) {
            Toast.makeText(this, "Please upload your diploma (at least high school graduate required)", Toast.LENGTH_SHORT).show()
            hasError = true
        }
        
        if (role == "rider") {
            if (selectedFiles["id"] == null || 
                selectedFiles["tin"] == null || 
                selectedFiles["driverLicense"] == null || 
                selectedFiles["nbiClearance"] == null || 
                selectedFiles["orcr"] == null || 
                selectedFiles["vaccination"] == null || 
                selectedFiles["drugTest"] == null) {
                Toast.makeText(this, "Please upload all required rider documents", Toast.LENGTH_SHORT).show()
                hasError = true
            }
        }
        
        if (hasError) {
            return
        }
        
        // Check if email, name, and phone already exist in Firebase Database before submitting
        binding.btnSubmitApplication.isEnabled = false
        binding.btnSubmitApplication.text = "Checking information..."
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                val emailExists = firebaseHelper.checkEmailExists(email)
                val nameExists = firebaseHelper.checkNameExists(fullName)
                val phoneExists = firebaseHelper.checkPhoneExists(phone)
                
                runOnUiThread {
                    var hasValidationError = false
                    
                    if (emailExists) {
                        binding.tilEmail.error = "This email is already registered. Please use a different email."
                        hasValidationError = true
                    } else {
                        binding.tilEmail.error = null
                    }
                    
                    if (nameExists) {
                        binding.tilFullName.error = "This name is already registered. Please use a different name."
                        hasValidationError = true
                    } else {
                        binding.tilFullName.error = null
                    }
                    
                    if (phoneExists) {
                        binding.tilPhone.error = "This contact number is already registered. Please use a different number."
                        hasValidationError = true
                    } else {
                        binding.tilPhone.error = null
                    }
                    
                    if (hasValidationError) {
                        binding.btnSubmitApplication.isEnabled = true
                        binding.btnSubmitApplication.text = "Submit Application"
                        
                        val errorMessages = mutableListOf<String>()
                        if (emailExists) errorMessages.add("email")
                        if (nameExists) errorMessages.add("name")
                        if (phoneExists) errorMessages.add("contact number")
                        
                        val errorMsg = "The following ${if (errorMessages.size == 1) "information is" else "information are"} already registered: ${errorMessages.joinToString(", ")}. Please use different ${if (errorMessages.size == 1) "information" else "information"}."
                        Toast.makeText(this@SimpleLoginActivity, errorMsg, Toast.LENGTH_LONG).show()
                        return@runOnUiThread
                    }
                    
                    // All information is valid and doesn't exist, proceed with submission
                    proceedWithApplicationSubmission(binding, job, role, selectedFiles, dialog, fullName, email, phone, experience, education, coverLetter)
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "Error checking information: ${e.message}", e)
                runOnUiThread {
                    binding.btnSubmitApplication.isEnabled = true
                    binding.btnSubmitApplication.text = "Submit Application"
                    // On error, allow submission (fail open) but show warning
                    Toast.makeText(this@SimpleLoginActivity, "Could not verify information. Please ensure the email, name, and contact number are not already registered.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun proceedWithApplicationSubmission(
        binding: DialogJobApplicationBinding,
        job: JobPosting,
        role: String,
        selectedFiles: MutableMap<String, Uri?>,
        dialog: AlertDialog,
        fullName: String,
        email: String,
        phone: String,
        experience: String,
        education: String,
        coverLetter: String
    ) {
        // Disable submit button and show loading
        binding.btnSubmitApplication.isEnabled = false
        binding.btnSubmitApplication.text = "Processing documents..."
        
        // Create job application ID
        val applicationId = "APP-${UUID.randomUUID().toString().substring(0, 8).uppercase()}"
        
        // Convert documents to base64 and create application
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("SimpleLoginActivity", "=== STARTING DOCUMENT CONVERSION TO BASE64 ===")
                android.util.Log.d("SimpleLoginActivity", "Application ID: $applicationId")
                android.util.Log.d("SimpleLoginActivity", "Role: $role")
                android.util.Log.d("SimpleLoginActivity", "Selected files: ${selectedFiles.keys}")
                
                val storageHelper = com.example.hiddencapp.utils.FirebaseStorageHelper()
                val documentBase64Strings = mutableMapOf<String, String>()
                val conversionErrors = mutableListOf<String>()
                
                // Convert resume to base64 (required for all roles)
                selectedFiles["resume"]?.let { uri ->
                    android.util.Log.d("SimpleLoginActivity", "Converting resume to base64: $uri")
                    val base64 = storageHelper.convertDocumentToBase64(this@SimpleLoginActivity, uri, "resume")
                    if (base64 != null && base64.isNotEmpty()) {
                        documentBase64Strings["resume"] = base64
                        android.util.Log.d("SimpleLoginActivity", "✅ Resume converted to base64 successfully (length: ${base64.length})")
                    } else {
                        conversionErrors.add("Resume conversion failed")
                        android.util.Log.e("SimpleLoginActivity", "❌ Resume conversion failed")
                    }
                } ?: run {
                    conversionErrors.add("Resume file not selected")
                    android.util.Log.e("SimpleLoginActivity", "❌ Resume file not selected")
                }
                
                // Convert diploma to base64 (if applicable)
                if (role == "cashier") {
                    selectedFiles["diploma"]?.let { uri ->
                        android.util.Log.d("SimpleLoginActivity", "Converting diploma to base64: $uri")
                        val base64 = storageHelper.convertDocumentToBase64(this@SimpleLoginActivity, uri, "diploma")
                        if (base64 != null && base64.isNotEmpty()) {
                            documentBase64Strings["diploma"] = base64
                            android.util.Log.d("SimpleLoginActivity", "✅ Diploma converted to base64 successfully (length: ${base64.length})")
                        } else {
                            conversionErrors.add("Diploma conversion failed")
                            android.util.Log.e("SimpleLoginActivity", "❌ Diploma conversion failed")
                        }
                    } ?: run {
                        conversionErrors.add("Diploma file not selected")
                        android.util.Log.e("SimpleLoginActivity", "❌ Diploma file not selected")
                    }
                }
                
                // Convert rider documents to base64 (if applicable)
                if (role == "rider") {
                    val riderDocuments = mapOf(
                        "id" to "ID",
                        "tin" to "TIN",
                        "driverLicense" to "Driver License",
                        "nbiClearance" to "NBI Clearance",
                        "orcr" to "OR/CR",
                        "vaccination" to "Vaccination Proof",
                        "drugTest" to "Drug Test Clearance"
                    )
                    
                    riderDocuments.forEach { (key, displayName) ->
                        selectedFiles[key]?.let { uri ->
                            android.util.Log.d("SimpleLoginActivity", "Converting $displayName to base64: $uri")
                            val base64 = storageHelper.convertDocumentToBase64(this@SimpleLoginActivity, uri, key)
                            if (base64 != null && base64.isNotEmpty()) {
                                documentBase64Strings[key] = base64
                                android.util.Log.d("SimpleLoginActivity", "✅ $displayName converted to base64 successfully (length: ${base64.length})")
                            } else {
                                conversionErrors.add("$displayName conversion failed")
                                android.util.Log.e("SimpleLoginActivity", "❌ $displayName conversion failed")
                            }
                        } ?: run {
                            conversionErrors.add("$displayName file not selected")
                            android.util.Log.e("SimpleLoginActivity", "❌ $displayName file not selected")
                        }
                    }
                }
                
                // Log conversion summary
                android.util.Log.d("SimpleLoginActivity", "=== CONVERSION SUMMARY ===")
                android.util.Log.d("SimpleLoginActivity", "Total documents converted: ${documentBase64Strings.size}")
                android.util.Log.d("SimpleLoginActivity", "Conversion errors: ${conversionErrors.size}")
                documentBase64Strings.forEach { (key, base64) ->
                    android.util.Log.d("SimpleLoginActivity", "  $key: base64 length ${base64.length}")
                }
                if (conversionErrors.isNotEmpty()) {
                    android.util.Log.e("SimpleLoginActivity", "Conversion errors:")
                    conversionErrors.forEach { error ->
                        android.util.Log.e("SimpleLoginActivity", "  - $error")
                    }
                }
                
                // Check if required documents were converted
                val requiredDocsConverted = when (role) {
                    "rider" -> documentBase64Strings.containsKey("resume") && 
                               documentBase64Strings.containsKey("id") && 
                               documentBase64Strings.containsKey("tin") && 
                               documentBase64Strings.containsKey("driverLicense") && 
                               documentBase64Strings.containsKey("nbiClearance") && 
                               documentBase64Strings.containsKey("orcr") && 
                               documentBase64Strings.containsKey("vaccination") && 
                               documentBase64Strings.containsKey("drugTest")
                    "cashier" -> documentBase64Strings.containsKey("resume") && documentBase64Strings.containsKey("diploma")
                    else -> documentBase64Strings.containsKey("resume")
                }
                
                if (!requiredDocsConverted) {
                    android.util.Log.e("SimpleLoginActivity", "❌ Not all required documents were converted")
                    runOnUiThread {
                        binding.btnSubmitApplication.isEnabled = true
                        binding.btnSubmitApplication.text = "Submit Application"
                        val errorMsg = if (conversionErrors.isNotEmpty()) {
                            "Failed to process some documents: ${conversionErrors.joinToString(", ")}. Please try again."
                        } else {
                            "Failed to process documents. Please try again."
                        }
                        Toast.makeText(this@SimpleLoginActivity, errorMsg, Toast.LENGTH_LONG).show()
                    }
                    return@launch
                }
                
                // Create job application with base64 strings
                android.util.Log.d("SimpleLoginActivity", "Creating job application object...")
                val application = JobApplication(
                    id = applicationId,
                    jobPostingId = job.id,
                    jobTitle = job.title,
                    department = job.department,
                    fullName = fullName,
                    email = email,
                    phone = phone,
                    experience = experience,
                    education = education,
                    coverLetter = coverLetter,
                    resumeUrl = documentBase64Strings["resume"] ?: "",
                    diplomaUrl = documentBase64Strings["diploma"] ?: "",
                    idUrl = documentBase64Strings["id"] ?: "",
                    tinUrl = documentBase64Strings["tin"] ?: "",
                    driverLicenseUrl = documentBase64Strings["driverLicense"] ?: "",
                    nbiClearanceUrl = documentBase64Strings["nbiClearance"] ?: "",
                    orcrUrl = documentBase64Strings["orcr"] ?: "",
                    vaccinationProofUrl = documentBase64Strings["vaccination"] ?: "",
                    drugTestClearanceUrl = documentBase64Strings["drugTest"] ?: "",
                    status = "pending",
                    appliedAt = System.currentTimeMillis()
                )
                
                // Log application data before saving
                android.util.Log.d("SimpleLoginActivity", "Application data:")
                android.util.Log.d("SimpleLoginActivity", "  ID: ${application.id}")
                android.util.Log.d("SimpleLoginActivity", "  Job Title: ${application.jobTitle}")
                android.util.Log.d("SimpleLoginActivity", "  Resume base64 length: ${application.resumeUrl.length}")
                if (application.diplomaUrl.isNotEmpty()) {
                    android.util.Log.d("SimpleLoginActivity", "  Diploma base64 length: ${application.diplomaUrl.length}")
                }
                if (role == "rider") {
                    android.util.Log.d("SimpleLoginActivity", "  ID base64 length: ${application.idUrl.length}")
                    android.util.Log.d("SimpleLoginActivity", "  TIN base64 length: ${application.tinUrl.length}")
                    android.util.Log.d("SimpleLoginActivity", "  Driver License base64 length: ${application.driverLicenseUrl.length}")
                }
                
                // Save to Firebase Realtime Database
                android.util.Log.d("SimpleLoginActivity", "Saving application to Firebase Realtime Database...")
                val firebaseHelper = com.example.hiddencapp.utils.FirebaseDatabaseHelper()
                firebaseHelper.saveJobApplication(application)
                android.util.Log.d("SimpleLoginActivity", "✅ Application saved to Firebase Realtime Database")
                
                runOnUiThread {
                    Toast.makeText(this@SimpleLoginActivity, "Application submitted successfully! We will contact you soon.", Toast.LENGTH_LONG).show()
                    dialog.dismiss()
                }
            } catch (e: Exception) {
                android.util.Log.e("SimpleLoginActivity", "❌ ERROR converting documents: ${e.message}", e)
                e.printStackTrace()
                runOnUiThread {
                    binding.btnSubmitApplication.isEnabled = true
                    binding.btnSubmitApplication.text = "Submit Application"
                    val errorMsg = "Error processing documents: ${e.message}. Please try again."
                    Toast.makeText(this@SimpleLoginActivity, errorMsg, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
