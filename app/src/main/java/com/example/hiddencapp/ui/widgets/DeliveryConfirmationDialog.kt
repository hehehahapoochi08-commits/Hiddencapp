package com.example.hiddencapp.ui.widgets

import android.Manifest
import android.app.Dialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.Camera
import android.os.Bundle
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.hiddencapp.databinding.DialogDeliveryConfirmationBinding
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class DeliveryConfirmationDialog(
    private val context: Context,
    private val orderNumber: String,
    private val onDeliveryConfirmed: (String, ByteArray?) -> Unit
) : Dialog(context) {

    private lateinit var binding: DialogDeliveryConfirmationBinding
    private var camera: Camera? = null
    private var capturedImageData: ByteArray? = null
    private var isImageCaptured = false

    companion object {
        private const val CAMERA_PERMISSION_REQUEST = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogDeliveryConfirmationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
    }

    private fun setupUI() {
        // Set dialog properties
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.9).toInt(),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun setupClickListeners() {
        binding.btnCapturePhoto.setOnClickListener {
            if (checkCameraPermission()) {
                capturePhoto()
            } else {
                requestCameraPermission()
            }
        }

        binding.btnRetakePhoto.setOnClickListener {
            retakePhoto()
        }

        binding.btnConfirmDelivery.setOnClickListener {
            if (isImageCaptured) {
                onDeliveryConfirmed(orderNumber, capturedImageData)
                dismiss()
            } else {
                Toast.makeText(context, "Please take a photo first", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnCancel.setOnClickListener {
            dismiss()
        }
    }

    private fun checkCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestCameraPermission() {
        if (context is androidx.fragment.app.FragmentActivity) {
            ActivityCompat.requestPermissions(
                context,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_REQUEST
            )
        }
    }

    private fun capturePhoto() {
        try {
            // For demo purposes, we'll create a simple bitmap
            // In a real app, you would use the camera to capture
            val demoBitmap = createDemoPhoto()
            capturedImageData = bitmapToByteArray(demoBitmap)
            
            // Show captured image
            binding.capturedImagePreview.setImageBitmap(demoBitmap)
            binding.capturedImagePreview.visibility = View.VISIBLE
            binding.cameraPreviewContainer.visibility = View.GONE
            
            // Update UI
            binding.btnCapturePhoto.visibility = View.GONE
            binding.btnRetakePhoto.visibility = View.VISIBLE
            binding.btnConfirmDelivery.isEnabled = true
            isImageCaptured = true
            
            Toast.makeText(context, "Photo captured successfully!", Toast.LENGTH_SHORT).show()
            
        } catch (e: Exception) {
            Log.e("DeliveryConfirmation", "Error capturing photo", e)
            Toast.makeText(context, "Error capturing photo", Toast.LENGTH_SHORT).show()
        }
    }

    private fun retakePhoto() {
        // Reset UI
        binding.capturedImagePreview.visibility = View.GONE
        binding.cameraPreviewContainer.visibility = View.VISIBLE
        binding.btnCapturePhoto.visibility = View.VISIBLE
        binding.btnRetakePhoto.visibility = View.GONE
        binding.btnConfirmDelivery.isEnabled = false
        isImageCaptured = false
        capturedImageData = null
    }

    private fun createDemoPhoto(): Bitmap {
        // Create a simple demo bitmap with order number
        val bitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        
        // Fill with light background
        canvas.drawColor(android.graphics.Color.LTGRAY)
        
        // Add text
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 48f
            isAntiAlias = true
        }
        
        val text = "Delivery Photo\nOrder: $orderNumber"
        val textBounds = android.graphics.Rect()
        paint.getTextBounds(text, 0, text.length, textBounds)
        
        val x = (bitmap.width - textBounds.width()) / 2f
        val y = (bitmap.height + textBounds.height()) / 2f
        
        canvas.drawText(text, x, y, paint)
        
        return bitmap
    }

    private fun bitmapToByteArray(bitmap: Bitmap): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
        return stream.toByteArray()
    }

    override fun dismiss() {
        // Clean up camera resources
        camera?.release()
        camera = null
        super.dismiss()
    }
}

