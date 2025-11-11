package com.example.hiddencapp.ui.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.databinding.ActivityRiderEarningsBinding

class RiderEarningsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRiderEarningsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiderEarningsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val (deliveredCount, total) = DataManager.getRiderEarnings()
        binding.tvDeliveredCount.text = "$deliveredCount deliveries"
        binding.tvTotalEarnings.text = "₱" + String.format("%.2f", total)
    }
}














