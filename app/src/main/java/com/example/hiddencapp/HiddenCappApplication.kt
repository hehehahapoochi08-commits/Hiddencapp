package com.example.hiddencapp

import android.app.Application
import android.util.Log
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.utils.FirebaseInitializer

class HiddenCappApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        try {
            Log.d("HiddenCappApplication", "Application onCreate() called")
            
            // Initialize Firebase FIRST before anything else
            FirebaseInitializer.initializeFirebase(this)
            Log.d("HiddenCappApplication", "Firebase initialization completed")
            
            // Then initialize DataManager (to load persistent cart)
            DataManager.initialize(this)
            Log.d("HiddenCappApplication", "DataManager initialized - cart loaded from SharedPreferences")
            
        } catch (e: Exception) {
            Log.e("HiddenCappApplication", "Error during application initialization: ${e.message}", e)
            e.printStackTrace()
            // Don't crash the app if Firebase initialization fails
            // The app can still work, but Firebase features won't be available
            // Firebase will be initialized later when needed
            try {
                // Still try to initialize DataManager even if Firebase fails
                DataManager.initialize(this)
            } catch (e2: Exception) {
                Log.e("HiddenCappApplication", "Error initializing DataManager: ${e2.message}", e2)
            }
        }
    }
}

