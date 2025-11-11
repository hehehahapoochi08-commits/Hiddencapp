package com.example.hiddencapp.utils

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

object FirebaseInitializer {

    private const val TAG = "FirebaseInitializer"
    private var isInitialized = false

    fun initializeFirebase(context: Context) {
        if (!isInitialized) {
            try {
                FirebaseApp.initializeApp(context)
                isInitialized = true
                Log.d(TAG, "FirebaseApp initialized successfully.")
            } catch (e: IllegalStateException) {
                Log.w(TAG, "FirebaseApp is already initialized. Skipping re-initialization.")
                isInitialized = true // Mark as initialized even if it was already
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing FirebaseApp: ${e.message}", e)
            }
        } else {
            Log.d(TAG, "FirebaseApp already initialized.")
        }
    }

    fun getDatabase(): FirebaseDatabase {
        if (!isInitialized) {
            throw IllegalStateException("FirebaseApp is not initialized. Call initializeFirebase(context) first.")
        }
        return FirebaseDatabase.getInstance()
    }

    fun getAuth(): FirebaseAuth {
        if (!isInitialized) {
            throw IllegalStateException("FirebaseApp is not initialized. Call initializeFirebase(context) first.")
        }
        return FirebaseAuth.getInstance()
    }
}
