package com.example.hiddencapp.ui.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.databinding.ActivityRiderSettingsBinding

class RiderSettingsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityRiderSettingsBinding
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiderSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }
        
        binding.btnOpenChangePassword.setOnClickListener {
            // Open change password dialog
            RiderSettingsDialogHelper.showChangePasswordDialog(this)
        }
    }
}


