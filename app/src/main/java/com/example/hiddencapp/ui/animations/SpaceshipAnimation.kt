package com.example.hiddencapp.ui.animations

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.graphics.Path
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.core.view.ViewCompat
import androidx.core.view.ViewPropertyAnimatorCompat

class SpaceshipAnimation {

    companion object {
        
        fun animateSpaceshipToCart(
            sourceView: View,
            targetView: View,
            onAnimationComplete: () -> Unit
        ) {
            // Get source and target positions
            val sourceLocation = IntArray(2)
            val targetLocation = IntArray(2)
            sourceView.getLocationOnScreen(sourceLocation)
            targetView.getLocationOnScreen(targetLocation)
            
            // Create a temporary spaceship view
            val spaceshipView = createSpaceshipView(sourceView.context)
            val parent = sourceView.parent as android.view.ViewGroup
            parent.addView(spaceshipView)
            
            // Position spaceship at source location
            spaceshipView.x = sourceLocation[0].toFloat()
            spaceshipView.y = sourceLocation[1].toFloat()
            
            // Start transformation animation (no source view transformation)
            animateSpaceshipAppearance(spaceshipView) {
                // Start flying animation
                animateFlying(spaceshipView, targetLocation) {
                    // Remove spaceship view
                    parent.removeView(spaceshipView)
                    // Trigger cart badge update
                    onAnimationComplete()
                }
            }
        }
        
        private fun createSpaceshipView(context: android.content.Context): View {
            val spaceshipView = android.widget.ImageView(context)
            spaceshipView.setImageResource(com.example.hiddencapp.R.drawable.ic_spaceship)
            spaceshipView.layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
            )
            spaceshipView.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
            return spaceshipView
        }
        
        private fun animateSpaceshipAppearance(
            spaceshipView: View,
            onComplete: () -> Unit
        ) {
            // Animate spaceship in
            spaceshipView.scaleX = 0f
            spaceshipView.scaleY = 0f
            spaceshipView.alpha = 0f
            
            val spaceshipAnimator = ViewCompat.animate(spaceshipView)
                .scaleX(1.2f)
                .scaleY(1.2f)
                .alpha(1f)
                .setDuration(200)
                .setInterpolator(OvershootInterpolator())
                .withEndAction {
                    // Scale back to normal
                    ViewCompat.animate(spaceshipView)
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(100)
                        .setInterpolator(DecelerateInterpolator())
                        .withEndAction {
                            onComplete()
                        }
                }
            
            spaceshipAnimator.start()
        }
        
        private fun animateFlying(
            spaceshipView: View,
            targetLocation: IntArray,
            onComplete: () -> Unit
        ) {
            val startX = spaceshipView.x
            val startY = spaceshipView.y
            val endX = targetLocation[0].toFloat()
            val endY = targetLocation[1].toFloat()
            
            // Create more realistic curved path
            val controlX = (startX + endX) / 2
            val controlY = startY - 300f // Higher arc for more realistic flight
            
            // Phase 1: Takeoff (0-200ms) - Quick acceleration upward
            val takeoffXAnimator = ObjectAnimator.ofFloat(spaceshipView, "x", startX, startX + (endX - startX) * 0.1f)
            takeoffXAnimator.duration = 200
            takeoffXAnimator.interpolator = AccelerateInterpolator()
            
            val takeoffYAnimator = ObjectAnimator.ofFloat(spaceshipView, "y", startY, controlY)
            takeoffYAnimator.duration = 200
            takeoffYAnimator.interpolator = DecelerateInterpolator()
            
            // Phase 2: Cruise (200-600ms) - Smooth curved flight
            val cruiseXAnimator = ObjectAnimator.ofFloat(spaceshipView, "x", startX + (endX - startX) * 0.1f, endX - (endX - startX) * 0.1f)
            cruiseXAnimator.duration = 400
            cruiseXAnimator.startDelay = 200
            cruiseXAnimator.interpolator = AccelerateDecelerateInterpolator()
            
            val cruiseYAnimator = ObjectAnimator.ofFloat(spaceshipView, "y", controlY, controlY + 50f)
            cruiseYAnimator.duration = 400
            cruiseYAnimator.startDelay = 200
            cruiseYAnimator.interpolator = AccelerateDecelerateInterpolator()
            
            // Phase 3: Landing (600-800ms) - Deceleration and landing
            val landingXAnimator = ObjectAnimator.ofFloat(spaceshipView, "x", endX - (endX - startX) * 0.1f, endX)
            landingXAnimator.duration = 200
            landingXAnimator.startDelay = 600
            landingXAnimator.interpolator = DecelerateInterpolator()
            
            val landingYAnimator = ObjectAnimator.ofFloat(spaceshipView, "y", controlY + 50f, endY)
            landingYAnimator.duration = 200
            landingYAnimator.startDelay = 600
            landingYAnimator.interpolator = AccelerateInterpolator()
            
            // Realistic rotation - slower and more controlled
            val rotationAnimator = ObjectAnimator.ofFloat(spaceshipView, "rotation", 0f, 180f)
            rotationAnimator.duration = 800
            rotationAnimator.interpolator = AccelerateDecelerateInterpolator()
            
            // Realistic scaling - gradual size change
            val scaleXAnimator = ObjectAnimator.ofFloat(spaceshipView, "scaleX", 1f, 0.8f, 0.4f)
            scaleXAnimator.duration = 800
            scaleXAnimator.interpolator = DecelerateInterpolator()
            
            val scaleYAnimator = ObjectAnimator.ofFloat(spaceshipView, "scaleY", 1f, 0.8f, 0.4f)
            scaleYAnimator.duration = 800
            scaleYAnimator.interpolator = DecelerateInterpolator()
            
            // Engine trail effect - fade out gradually
            val fadeAnimator = ObjectAnimator.ofFloat(spaceshipView, "alpha", 1f, 0.8f, 0.3f, 0f)
            fadeAnimator.duration = 800
            fadeAnimator.interpolator = DecelerateInterpolator()
            
            // Start all animations
            landingXAnimator.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onComplete()
                }
            })
            
            takeoffXAnimator.start()
            takeoffYAnimator.start()
            cruiseXAnimator.start()
            cruiseYAnimator.start()
            landingXAnimator.start()
            landingYAnimator.start()
            rotationAnimator.start()
            scaleXAnimator.start()
            scaleYAnimator.start()
            fadeAnimator.start()
        }
    }
}
