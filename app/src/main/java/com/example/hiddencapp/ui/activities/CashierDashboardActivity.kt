package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.databinding.ActivityCashierDashboardBinding

class CashierDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCashierDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCashierDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
    }

    private fun setupUI() {
        // Get user info from intent
        val username = intent.getStringExtra("username") ?: "Cashier"
        val userRole = intent.getStringExtra("userRole") ?: "cashier"

        // Set welcome message
        binding.tvWelcome.text = "Welcome, $username!"
        binding.tvRole.text = "Role: ${userRole.uppercase()}"

        // Process Payments button
        binding.btnProcessPayments.setOnClickListener {
            Toast.makeText(this, "Process Payments feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Daily Sales button
        binding.btnDailySales.setOnClickListener {
            Toast.makeText(this, "Daily Sales feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Receipt Management button
        binding.btnReceiptManagement.setOnClickListener {
            Toast.makeText(this, "Receipt Management feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Cash Register button
        binding.btnCashRegister.setOnClickListener {
            Toast.makeText(this, "Cash Register feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Logout button
        binding.btnLogout.setOnClickListener {
            val intent = Intent(this, SimpleLoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}











