package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.databinding.ActivityWaiterDashboardBinding

class WaiterDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWaiterDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWaiterDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
    }

    private fun setupUI() {
        // Get user info from intent
        val username = intent.getStringExtra("username") ?: "Waiter"
        val userRole = intent.getStringExtra("userRole") ?: "waiter"

        // Set welcome message
        binding.tvWelcome.text = "Welcome, $username!"
        binding.tvRole.text = "Role: ${userRole.uppercase()}"

        // Take Orders button
        binding.btnTakeOrders.setOnClickListener {
            Toast.makeText(this, "Take Orders feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Table Management button
        binding.btnTableManagement.setOnClickListener {
            Toast.makeText(this, "Table Management feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Order Status button
        binding.btnOrderStatus.setOnClickListener {
            Toast.makeText(this, "Order Status feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Customer Service button
        binding.btnCustomerService.setOnClickListener {
            Toast.makeText(this, "Customer Service feature coming soon!", Toast.LENGTH_SHORT).show()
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










