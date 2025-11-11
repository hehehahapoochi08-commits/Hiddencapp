package com.example.hiddencapp.ui.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.hiddencapp.data.managers.DataManager
import com.example.hiddencapp.databinding.ActivityRiderListBinding
import com.example.hiddencapp.ui.adapters.RiderOrderAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RiderHistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRiderListBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiderListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvTitle.text = "Delivery History"

        val adapter = RiderOrderAdapter(
            onPrimaryAction = { _ -> },
            providePrimaryText = { _ -> "" }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        // Load data in coroutine scope since getMyDeliveryHistory is a suspend function
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val history = DataManager.getMyDeliveryHistory()
                adapter.submitList(history)
            } catch (e: Exception) {
                android.util.Log.e("RiderHistoryActivity", "Error loading delivery history: ${e.message}", e)
            }
        }
    }
}












