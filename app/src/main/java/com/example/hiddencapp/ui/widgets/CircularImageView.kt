package com.example.hiddencapp.ui.widgets

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView

class CircularImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    override fun onDraw(canvas: Canvas) {
        // Create circular path
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = minOf(centerX, centerY) - 4f // 4dp for border
        
        path.reset()
        path.addCircle(centerX, centerY, radius, Path.Direction.CW)
        
        // Clip to circle
        canvas.clipPath(path)
        
        // Draw the image
        super.onDraw(canvas)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        
        // Create circular outline for clipping
        val centerX = w / 2f
        val centerY = h / 2f
        val radius = minOf(centerX, centerY) - 4f
        
        val outline = Path()
        outline.addCircle(centerX, centerY, radius, Path.Direction.CW)
        
        val outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                outline.setOval(0, 0, w, h)
            }
        }
        
        this.outlineProvider = outlineProvider
        clipToOutline = true
    }
}











