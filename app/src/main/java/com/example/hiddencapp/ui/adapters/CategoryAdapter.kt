package com.example.hiddencapp.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.hiddencapp.R
import com.example.hiddencapp.databinding.ItemCategoryBinding
import com.example.hiddencapp.ui.models.Category

class CategoryAdapter(
    private val onCategoryClick: (Category) -> Unit
) : ListAdapter<Category, CategoryAdapter.CategoryViewHolder>(CategoryDiffCallback()) {

    private var selectedCategory = "All"

    fun setSelectedCategory(category: String) {
        selectedCategory = category
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CategoryViewHolder(private val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(category: Category) {
            binding.apply {
                tvCategoryName.text = category.name
                ivCategoryIcon.setImageResource(category.iconRes)
                
                // Set selection state
                val isSelected = category.name == selectedCategory
                if (isSelected) {
                    cardCategory.setCardBackgroundColor(ContextCompat.getColor(root.context, R.color.primary))
                    tvCategoryName.setTextColor(ContextCompat.getColor(root.context, R.color.white))
                    ivCategoryIcon.setColorFilter(ContextCompat.getColor(root.context, R.color.white))
                } else {
                    cardCategory.setCardBackgroundColor(ContextCompat.getColor(root.context, R.color.white))
                    tvCategoryName.setTextColor(ContextCompat.getColor(root.context, R.color.text_primary))
                    ivCategoryIcon.setColorFilter(ContextCompat.getColor(root.context, R.color.text_secondary))
                }
                
                root.setOnClickListener {
                    onCategoryClick(category)
                }
            }
        }
    }

    class CategoryDiffCallback : DiffUtil.ItemCallback<Category>() {
        override fun areItemsTheSame(oldItem: Category, newItem: Category): Boolean {
            return oldItem.name == newItem.name
        }

        override fun areContentsTheSame(oldItem: Category, newItem: Category): Boolean {
            return oldItem == newItem
        }
    }
}











