package com.example.hiddencapp.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.databinding.ActivityCookDashboardBinding

class CookDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCookDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCookDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
    }

    private fun setupUI() {
        // Get user info from intent
        val username = intent.getStringExtra("username") ?: "Cook"
        val userRole = intent.getStringExtra("userRole") ?: "cook"

        // Set welcome message
        binding.tvWelcome.text = "Welcome, $username!"
        binding.tvRole.text = "Role: ${userRole.uppercase()}"

        // Kitchen Orders button
        binding.btnKitchenOrders.setOnClickListener {
            Toast.makeText(this, "Kitchen Orders feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Recipe Management button
        binding.btnRecipeManagement.setOnClickListener {
            Toast.makeText(this, "Recipe Management feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Inventory button
        binding.btnInventory.setOnClickListener {
            Toast.makeText(this, "Inventory feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Cooking Schedule button
        binding.btnCookingSchedule.setOnClickListener {
            Toast.makeText(this, "Cooking Schedule feature coming soon!", Toast.LENGTH_SHORT).show()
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











