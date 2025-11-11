package com.example.hiddencapp.ui.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.databinding.ActivityFirebaseTestBinding
import com.example.hiddencapp.models.MenuItem
import com.example.hiddencapp.models.Order
import com.example.hiddencapp.models.OrderItem
import com.example.hiddencapp.models.User
import com.example.hiddencapp.utils.FirebaseDatabaseHelper
import com.google.firebase.auth.FirebaseAuth

class FirebaseTestActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFirebaseTestBinding
    private lateinit var firebaseHelper: FirebaseDatabaseHelper
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFirebaseTestBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseHelper = FirebaseDatabaseHelper()
        auth = FirebaseAuth.getInstance()

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnTestUser.setOnClickListener {
            testUserOperations()
        }

        binding.btnTestMenu.setOnClickListener {
            testMenuOperations()
        }

        binding.btnTestOrder.setOnClickListener {
            testOrderOperations()
        }

        binding.btnTestListeners.setOnClickListener {
            testRealTimeListeners()
        }
    }

    private fun testUserOperations() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            val user = User(
                uid = currentUser.uid,
                email = currentUser.email ?: "",
                name = "Test User",
                phone = "1234567890",
                role = "customer"
            )
            firebaseHelper.saveUser(user)
            Toast.makeText(this, "User saved successfully", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
        }
    }

    private fun testMenuOperations() {
        // Menu items are read-only (managed by external admin panel)
        Toast.makeText(this, "Menu items are managed externally", Toast.LENGTH_SHORT).show()
    }

    private fun testOrderOperations() {
        val orderItem = OrderItem(
            menuItemName = "Test Pizza",
            quantity = 2,
            price = 12.99
        )
        val order = Order(
            customerId = auth.currentUser?.uid ?: "test_customer",
            customerName = "Test Customer",
            items = listOf(orderItem),
            totalAmount = 25.98,
            status = "pending",
            orderType = "dine_in"
        )
        firebaseHelper.saveOrder(order)
        Toast.makeText(this, "Order saved successfully", Toast.LENGTH_SHORT).show()
    }

    private fun testRealTimeListeners() {
        firebaseHelper.listenToOrders { orders ->
            runOnUiThread {
                binding.tvTestResults.text = "Orders count: ${orders.size}\n" +
                        "Latest order: ${orders.firstOrNull()?.customerName ?: "None"}"
            }
        }
        Toast.makeText(this, "Real-time listener started", Toast.LENGTH_SHORT).show()
    }
}



















