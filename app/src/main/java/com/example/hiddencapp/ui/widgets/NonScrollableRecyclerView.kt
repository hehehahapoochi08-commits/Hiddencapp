package com.example.hiddencapp.ui.widgets

import android.content.Context
import android.util.AttributeSet
import androidx.recyclerview.widget.RecyclerView

/**
 * Custom RecyclerView that properly measures all children when inside a ScrollView.
 * This ensures all items are displayed even when RecyclerView is nested inside ScrollView.
 */
class NonScrollableRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : RecyclerView(context, attrs, defStyleAttr) {

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        // When RecyclerView is inside ScrollView, we need to measure all children
        // Use a large height to ensure all items are measured
        val expandSpec = MeasureSpec.makeMeasureSpec(
            Int.MAX_VALUE shr 2,
            MeasureSpec.AT_MOST
        )
        super.onMeasure(widthSpec, expandSpec)
    }
}

