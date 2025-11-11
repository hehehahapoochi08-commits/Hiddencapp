package com.example.hiddencapp.ui.dialogs

import android.app.Activity
import android.app.Dialog
import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.DialogFeedbackBinding
import com.example.hiddencapp.models.Feedback
import com.example.hiddencapp.ui.adapters.FeedbackAdapter
import com.example.hiddencapp.ui.models.MenuItem
import com.example.hiddencapp.utils.FirebaseDatabaseHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FeedbackDialog(
    private val activity: Activity,
    private val menuItem: MenuItem
) : Dialog(activity) {

    private lateinit var binding: DialogFeedbackBinding
    private lateinit var feedbackAdapter: FeedbackAdapter
    private val firebaseHelper = FirebaseDatabaseHelper()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogFeedbackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set dialog window properties
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.9).toInt(),
            (context.resources.displayMetrics.heightPixels * 0.8).toInt()
        )
        window?.setBackgroundDrawableResource(android.R.color.transparent)

        setupUI()
        setupRecyclerView()
        loadFeedback()
    }

    private fun setupUI() {
        // Set menu item name
        binding.tvMenuItemName.text = menuItem.name

        // Close button
        binding.btnClose.setOnClickListener {
            dismiss()
        }
    }

    private fun setupRecyclerView() {
        feedbackAdapter = FeedbackAdapter()
        binding.rvFeedback.layoutManager = LinearLayoutManager(context)
        binding.rvFeedback.adapter = feedbackAdapter
    }

    private fun loadFeedback() {
        // Show loading state
        binding.rvFeedback.visibility = android.view.View.GONE
        binding.llEmptyState.visibility = android.view.View.GONE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Get menu item ID (use name as ID if no ID is available)
                val menuItemId = menuItem.name

                // Load feedback from Firebase
                val feedbackList = firebaseHelper.getFeedbackForMenuItem(menuItemId)

                withContext(Dispatchers.Main) {
                    if (feedbackList.isEmpty()) {
                        // Show empty state
                        binding.rvFeedback.visibility = android.view.View.GONE
                        binding.llEmptyState.visibility = android.view.View.VISIBLE
                        updateRatingDisplay(0.0, 0)
                    } else {
                        // Show feedback list
                        binding.rvFeedback.visibility = android.view.View.VISIBLE
                        binding.llEmptyState.visibility = android.view.View.GONE
                        feedbackAdapter.submitList(feedbackList)

                        // Calculate average rating
                        val averageRating = feedbackList.map { it.rating }.average()
                        updateRatingDisplay(averageRating, feedbackList.size)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("FeedbackDialog", "Error loading feedback: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    binding.rvFeedback.visibility = android.view.View.GONE
                    binding.llEmptyState.visibility = android.view.View.VISIBLE
                    updateRatingDisplay(0.0, 0)
                }
            }
        }
    }

    private fun updateRatingDisplay(averageRating: Double, feedbackCount: Int) {
        // Update average rating text
        binding.tvAverageRating.text = String.format("%.1f", averageRating)

        // Update feedback count
        binding.tvFeedbackCount.text = "($feedbackCount ${if (feedbackCount == 1) "review" else "reviews"})"

        // Update stars
        val stars = listOf(
            binding.ivStar1,
            binding.ivStar2,
            binding.ivStar3,
            binding.ivStar4,
            binding.ivStar5
        )

        val rating = averageRating.toInt()
        val hasHalfStar = (averageRating - rating) >= 0.5

        stars.forEachIndexed { index, starImageView ->
            when {
                index < rating -> {
                    starImageView.setImageResource(R.drawable.ic_star_filled)
                    starImageView.setColorFilter(android.graphics.Color.parseColor("#FFD700"))
                }
                index == rating && hasHalfStar -> {
                    // Use filled star if half star icon is not available
                    starImageView.setImageResource(R.drawable.ic_star_filled)
                    starImageView.setColorFilter(android.graphics.Color.parseColor("#FFD700"))
                    starImageView.alpha = 0.5f
                }
                else -> {
                    starImageView.setImageResource(R.drawable.ic_star_outline)
                    starImageView.setColorFilter(android.graphics.Color.parseColor("#CCCCCC"))
                }
            }
        }
    }
}


