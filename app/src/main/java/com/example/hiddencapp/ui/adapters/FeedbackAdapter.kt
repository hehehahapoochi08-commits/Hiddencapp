package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ItemFeedbackBinding
import com.example.hiddencapp.models.Feedback
import java.text.SimpleDateFormat
import java.util.*

class FeedbackAdapter : ListAdapter<Feedback, FeedbackAdapter.FeedbackViewHolder>(FeedbackDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeedbackViewHolder {
        val binding = ItemFeedbackBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FeedbackViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FeedbackViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class FeedbackViewHolder(private val binding: ItemFeedbackBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(feedback: Feedback) {
            binding.apply {
                // Set user name with first letter for avatar
                val userName = feedback.userName.ifEmpty { feedback.userEmail }
                tvUserName.text = userName
                
                // Set first letter in avatar (if TextView exists in avatar)
                val avatarText = binding.root.findViewById<android.widget.TextView>(R.id.tvUserAvatar)
                avatarText?.text = userName.take(1).uppercase()

                // Set comment
                tvComment.text = feedback.comment.ifEmpty { "No comment provided." }

                // Set date
                tvDate.text = formatDate(feedback.createdAt)

                // Set rating stars
                val stars = listOf(ivStar1, ivStar2, ivStar3, ivStar4, ivStar5)
                val rating = feedback.rating.toInt()
                stars.forEachIndexed { index, starImageView ->
                    if (index < rating) {
                        starImageView.setImageResource(R.drawable.ic_star_filled)
                        starImageView.setColorFilter(android.graphics.Color.parseColor("#FFD700"))
                    } else {
                        starImageView.setImageResource(R.drawable.ic_star_outline)
                        starImageView.setColorFilter(android.graphics.Color.parseColor("#CCCCCC"))
                    }
                }
            }
        }

        private fun formatDate(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp

            return when {
                diff < 60 * 1000 -> "Just now"
                diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)} minutes ago"
                diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)} hours ago"
                diff < 7 * 24 * 60 * 60 * 1000 -> "${diff / (24 * 60 * 60 * 1000)} days ago"
                else -> {
                    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    dateFormat.format(Date(timestamp))
                }
            }
        }
    }

    class FeedbackDiffCallback : DiffUtil.ItemCallback<Feedback>() {
        override fun areItemsTheSame(oldItem: Feedback, newItem: Feedback): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Feedback, newItem: Feedback): Boolean {
            return oldItem == newItem
        }
    }
}

