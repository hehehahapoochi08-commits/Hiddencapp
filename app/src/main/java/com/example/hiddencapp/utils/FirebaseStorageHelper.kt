package com.example.hiddencapp.utils

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.StorageException
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

class FirebaseStorageHelper {
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
    private val storageRef: StorageReference = storage.reference
    
    /**
     * Upload delivery photo to Firebase Storage
     * @param photoUri The URI of the photo to upload
     * @param orderId The order ID
     * @param riderId The rider ID
     * @return The download URL of the uploaded photo, or null if upload failed
     */
    suspend fun uploadDeliveryPhoto(photoUri: Uri, orderId: String, riderId: String): String? {
        return try {
            Log.d("FirebaseStorageHelper", "Uploading delivery photo for order: $orderId, rider: $riderId")
            
            // Create a reference to the delivery photo
            val photoRef = storageRef.child("delivery_photos")
                .child(orderId)
                .child("${System.currentTimeMillis()}.jpg")
            
            // Get input stream from URI
            val inputStream = getInputStreamFromUri(photoUri)
            if (inputStream == null) {
                Log.e("FirebaseStorageHelper", "Failed to get input stream from URI: $photoUri")
                return null
            }
            
            // Upload the file
            val uploadTask = photoRef.putStream(inputStream)
            val snapshot = uploadTask.await()
            
            // Get the download URL
            val downloadUrl = snapshot.storage.downloadUrl.await()
            val urlString = downloadUrl.toString()
            
            Log.d("FirebaseStorageHelper", "Successfully uploaded delivery photo. URL: $urlString")
            urlString
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Error uploading delivery photo: ${e.message}", e)
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Upload menu item image to Firebase Storage
     * @param imageUri The URI of the image to upload
     * @param menuItemId The menu item ID
     * @return The download URL of the uploaded image, or null if upload failed
     */
    suspend fun uploadMenuItemImage(imageUri: Uri, menuItemId: String): String? {
        return try {
            Log.d("FirebaseStorageHelper", "Uploading menu item image for: $menuItemId")
            
            val imageRef = storageRef.child("menu_items")
                .child(menuItemId)
                .child("${System.currentTimeMillis()}.jpg")
            
            val inputStream = getInputStreamFromUri(imageUri)
            if (inputStream == null) {
                Log.e("FirebaseStorageHelper", "Failed to get input stream from URI: $imageUri")
                return null
            }
            
            val uploadTask = imageRef.putStream(inputStream)
            uploadTask.await()
            
            // Close the input stream
            inputStream.close()
            
            val downloadUrl = imageRef.downloadUrl.await()
            val urlString = downloadUrl.toString()
            
            Log.d("FirebaseStorageHelper", "Successfully uploaded menu item image. URL: $urlString")
            urlString
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Error uploading menu item image: ${e.message}", e)
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Upload user profile image to Firebase Storage
     * @param imageUri The URI of the image to upload
     * @param userId The user ID
     * @return The download URL of the uploaded image, or null if upload failed
     */
    suspend fun uploadProfileImage(imageUri: Uri, userId: String): String? {
        return try {
            Log.d("FirebaseStorageHelper", "Uploading profile image for user: $userId")
            
            val imageRef = storageRef.child("profile_images")
                .child(userId)
                .child("${System.currentTimeMillis()}.jpg")
            
            val inputStream = getInputStreamFromUri(imageUri)
            if (inputStream == null) {
                Log.e("FirebaseStorageHelper", "Failed to get input stream from URI: $imageUri")
                return null
            }
            
            val uploadTask = imageRef.putStream(inputStream)
            uploadTask.await()
            
            // Close the input stream
            inputStream.close()
            
            val downloadUrl = imageRef.downloadUrl.await()
            val urlString = downloadUrl.toString()
            
            Log.d("FirebaseStorageHelper", "Successfully uploaded profile image. URL: $urlString")
            urlString
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Error uploading profile image: ${e.message}", e)
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Get input stream from URI
     * Handles both file:// and content:// URIs
     */
    private fun getInputStreamFromUri(uri: Uri): InputStream? {
        return try {
            when (uri.scheme) {
                "file" -> {
                    val file = File(uri.path ?: return null)
                    FileInputStream(file)
                }
                "content" -> {
                    // For content:// URIs, we need a Context
                    // This is a limitation - we might need to pass Context to methods
                    // For now, return null and log a warning
                    Log.w("FirebaseStorageHelper", "Content URI requires Context. Use uploadDeliveryPhoto with Context parameter.")
                    null
                }
                else -> {
                    Log.w("FirebaseStorageHelper", "Unsupported URI scheme: ${uri.scheme}")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Error getting input stream from URI: ${e.message}", e)
            null
        }
    }
    
    /**
     * Upload delivery photo with Context (for content:// URIs)
     */
    suspend fun uploadDeliveryPhoto(context: Context, photoUri: Uri, orderId: String, riderId: String): String? {
        return try {
            Log.d("FirebaseStorageHelper", "Uploading delivery photo for order: $orderId, rider: $riderId")
            
            val photoRef = storageRef.child("delivery_photos")
                .child(orderId)
                .child("${System.currentTimeMillis()}.jpg")
            
            // Get input stream from URI using Context
            val inputStream = context.contentResolver.openInputStream(photoUri)
            if (inputStream == null) {
                Log.e("FirebaseStorageHelper", "Failed to get input stream from URI: $photoUri")
                return null
            }
            
            // Upload the file
            val uploadTask = photoRef.putStream(inputStream)
            val snapshot = uploadTask.await()
            
            // Close the input stream
            inputStream.close()
            
            // Get the download URL
            val downloadUrl = photoRef.downloadUrl.await()
            val urlString = downloadUrl.toString()
            
            Log.d("FirebaseStorageHelper", "Successfully uploaded delivery photo. URL: $urlString")
            urlString
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Error uploading delivery photo: ${e.message}", e)
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Upload payment receipt image to Firebase Storage
     * @param context The context
     * @param receiptUri The URI of the receipt image to upload
     * @param userId The user ID
     * @param orderId The order ID (optional, can be null if order not created yet)
     * @return The download URL of the uploaded receipt, or null if upload failed
     */
    suspend fun uploadPaymentReceipt(context: Context, receiptUri: Uri, userId: String, orderId: String? = null): String? {
        var inputStream: InputStream? = null
        return try {
            Log.d("FirebaseStorageHelper", "Uploading payment receipt for user: $userId, order: $orderId, URI: $receiptUri")
            
            // Create storage reference
            val receiptRef = if (orderId != null) {
                storageRef.child("payment_receipts")
                    .child(userId)
                    .child(orderId)
                    .child("${System.currentTimeMillis()}.jpg")
            } else {
                storageRef.child("payment_receipts")
                    .child(userId)
                    .child("pending")
                    .child("${System.currentTimeMillis()}.jpg")
            }
            
            Log.d("FirebaseStorageHelper", "Storage reference path: ${receiptRef.path}")
            
            // Get input stream from URI using Context with proper error handling
            // Handle MIUI Gallery URIs and other content providers
            try {
                // Grant temporary read permission
                context.contentResolver.takePersistableUriPermission(receiptUri, 
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
                Log.w("FirebaseStorageHelper", "Could not take persistable permission: ${e.message}")
            }
            
            try {
                // First, try openInputStream
                inputStream = context.contentResolver.openInputStream(receiptUri)
                if (inputStream == null) {
                    Log.w("FirebaseStorageHelper", "openInputStream returned null, trying FileDescriptor")
                    // Try alternative method for content URIs (especially MIUI Gallery)
                    try {
                        val fileDescriptor = context.contentResolver.openFileDescriptor(receiptUri, "r")
                        if (fileDescriptor != null) {
                            inputStream = ParcelFileDescriptor.AutoCloseInputStream(fileDescriptor)
                            Log.d("FirebaseStorageHelper", "Opened input stream using FileDescriptor")
                        } else {
                            Log.e("FirebaseStorageHelper", "Failed to open file descriptor for URI: $receiptUri")
                        }
                    } catch (e: SecurityException) {
                        Log.e("FirebaseStorageHelper", "SecurityException opening file descriptor: ${e.message}")
                    }
                }
                
                // If still null, try getting file path
                if (inputStream == null) {
                    val filePath: String? = getFilePathFromUri(context, receiptUri)
                    if (filePath != null) {
                        val file: File = File(filePath)
                        if (file.exists()) {
                            inputStream = FileInputStream(file)
                            Log.d("FirebaseStorageHelper", "Opened file directly from path: $filePath")
                        } else {
                            Log.e("FirebaseStorageHelper", "File does not exist at path: $filePath")
                        }
                    }
                }
                
                if (inputStream == null) {
                    Log.e("FirebaseStorageHelper", "All methods failed to open input stream for URI: $receiptUri")
                    return null
                }
            } catch (e: SecurityException) {
                Log.e("FirebaseStorageHelper", "SecurityException accessing URI: ${e.message}")
                return null
            } catch (e: Exception) {
                Log.e("FirebaseStorageHelper", "Error opening input stream: ${e.message}", e)
                return null
            }
            
            // Create metadata with content type
            val metadata = StorageMetadata.Builder()
                .setContentType("image/jpeg")
                .build()
            
            // Upload the file with metadata
            Log.d("FirebaseStorageHelper", "Starting upload to Firebase Storage...")
            Log.d("FirebaseStorageHelper", "Input stream available: ${inputStream.available()} bytes")
            
            val uploadTask = receiptRef.putStream(inputStream!!, metadata)
            
            // Add progress listener for debugging
            uploadTask.addOnProgressListener { taskSnapshot ->
                val progress = (100.0 * taskSnapshot.bytesTransferred / taskSnapshot.totalByteCount)
                Log.d("FirebaseStorageHelper", "Upload progress: $progress%")
            }
            
            val snapshot = uploadTask.await()
            
            Log.d("FirebaseStorageHelper", "Upload completed. Bytes transferred: ${snapshot.bytesTransferred}")
            
            // Get the download URL from the snapshot
            val downloadUrl = snapshot.metadata?.reference?.downloadUrl?.await()
                ?: receiptRef.downloadUrl.await()
            
            val urlString = downloadUrl.toString()
            Log.d("FirebaseStorageHelper", "Successfully uploaded payment receipt. URL: $urlString")
            
            urlString
        } catch (e: StorageException) {
            Log.e("FirebaseStorageHelper", "Firebase Storage error: ${e.errorCode} - ${e.message}", e)
            // Log specific error codes for debugging
            when {
                e.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND -> {
                    Log.e("FirebaseStorageHelper", "Storage bucket or path does not exist. Check Firebase Storage configuration.")
                }
                e.errorCode == StorageException.ERROR_QUOTA_EXCEEDED -> {
                    Log.e("FirebaseStorageHelper", "Storage quota exceeded.")
                }
                e.message?.contains("Unauthorized", ignoreCase = true) == true || 
                e.message?.contains("Permission denied", ignoreCase = true) == true -> {
                    Log.e("FirebaseStorageHelper", "Unauthorized: Check Firebase Storage security rules.")
                }
                else -> {
                    Log.e("FirebaseStorageHelper", "Storage error (code: ${e.errorCode}): ${e.message}")
                }
            }
            e.printStackTrace()
            null
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Error uploading payment receipt: ${e.message}", e)
            e.printStackTrace()
            null
        } finally {
            // Ensure input stream is closed
            try {
                inputStream?.close()
            } catch (e: Exception) {
                Log.w("FirebaseStorageHelper", "Error closing input stream: ${e.message}")
            }
        }
    }
    
    /**
     * Get file path from URI (for fallback)
     */
    private fun getFilePathFromUri(context: Context, uri: Uri): String? {
        return try {
            when (uri.scheme) {
                "file" -> uri.path
                "content" -> {
                    // Try to get real path from content URI
                    val cursor = context.contentResolver.query(uri, null, null, null, null)
                    cursor?.use {
                        if (it.moveToFirst()) {
                            val columnIndex = it.getColumnIndex(android.provider.MediaStore.Images.Media.DATA)
                            if (columnIndex >= 0) {
                                it.getString(columnIndex)
                            } else {
                                null
                            }
                        } else {
                            null
                        }
                    }
                }
                else -> null
            }
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Error getting file path from URI: ${e.message}", e)
            null
        }
    }
    
    /**
     * Upload job application document to Firebase Storage
     * @param context The context
     * @param documentUri The URI of the document to upload
     * @param applicationId The job application ID
     * @param documentType The type of document (resume, diploma, id, tin, driverLicense, nbiClearance, orcr, vaccination, drugTest)
     * @return The download URL of the uploaded document, or null if upload failed
     */
    suspend fun uploadJobApplicationDocument(
        context: Context,
        documentUri: Uri,
        applicationId: String,
        documentType: String
    ): String? {
        var inputStream: InputStream? = null
        return try {
            Log.d("FirebaseStorageHelper", "Uploading job application document: $documentType for application: $applicationId")
            
            // Determine file extension from URI or document type
            val fileExtension = when {
                documentUri.toString().endsWith(".pdf", ignoreCase = true) -> "pdf"
                documentUri.toString().endsWith(".jpg", ignoreCase = true) || 
                documentUri.toString().endsWith(".jpeg", ignoreCase = true) -> "jpg"
                documentUri.toString().endsWith(".png", ignoreCase = true) -> "png"
                else -> "pdf" // Default to PDF
            }
            
            // Create storage reference
            val documentRef = storageRef.child("job_applications")
                .child(applicationId)
                .child(documentType)
                .child("${System.currentTimeMillis()}.$fileExtension")
            
            Log.d("FirebaseStorageHelper", "Storage reference path: ${documentRef.path}")
            
            // Get input stream from URI
            try {
                inputStream = context.contentResolver.openInputStream(documentUri)
                if (inputStream == null) {
                    Log.w("FirebaseStorageHelper", "openInputStream returned null, trying FileDescriptor")
                    try {
                        val fileDescriptor = context.contentResolver.openFileDescriptor(documentUri, "r")
                        if (fileDescriptor != null) {
                            inputStream = ParcelFileDescriptor.AutoCloseInputStream(fileDescriptor)
                            Log.d("FirebaseStorageHelper", "Opened input stream using FileDescriptor")
                        }
                    } catch (e: SecurityException) {
                        Log.e("FirebaseStorageHelper", "SecurityException opening file descriptor: ${e.message}")
                    }
                }
                
                if (inputStream == null) {
                    val filePath: String? = getFilePathFromUri(context, documentUri)
                    if (filePath != null) {
                        val file: File = File(filePath)
                        if (file.exists()) {
                            inputStream = FileInputStream(file)
                            Log.d("FirebaseStorageHelper", "Opened file directly from path: $filePath")
                        }
                    }
                }
                
                if (inputStream == null) {
                    Log.e("FirebaseStorageHelper", "All methods failed to open input stream for URI: $documentUri")
                    return null
                }
            } catch (e: SecurityException) {
                Log.e("FirebaseStorageHelper", "SecurityException accessing URI: ${e.message}")
                return null
            } catch (e: Exception) {
                Log.e("FirebaseStorageHelper", "Error opening input stream: ${e.message}", e)
                return null
            }
            
            // Determine content type
            val contentType = when (fileExtension) {
                "pdf" -> "application/pdf"
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                else -> "application/pdf"
            }
            
            // Create metadata with content type
            val metadata = StorageMetadata.Builder()
                .setContentType(contentType)
                .build()
            
            // Upload the file with metadata
            Log.d("FirebaseStorageHelper", "Starting upload to Firebase Storage...")
            val uploadTask = documentRef.putStream(inputStream!!, metadata)
            
            // Add progress listener
            uploadTask.addOnProgressListener { taskSnapshot ->
                val progress = (100.0 * taskSnapshot.bytesTransferred / taskSnapshot.totalByteCount)
                Log.d("FirebaseStorageHelper", "Upload progress: $progress%")
            }
            
            val snapshot = uploadTask.await()
            Log.d("FirebaseStorageHelper", "Upload completed. Bytes transferred: ${snapshot.bytesTransferred}")
            Log.d("FirebaseStorageHelper", "Upload metadata: ${snapshot.metadata}")
            Log.d("FirebaseStorageHelper", "Upload reference path: ${documentRef.path}")
            
            // Get the download URL - use documentRef (most reliable after successful upload)
            val downloadUrl = try {
                Log.d("FirebaseStorageHelper", "Getting download URL from documentRef...")
                val url = documentRef.downloadUrl.await()
                Log.d("FirebaseStorageHelper", "✅ Successfully retrieved download URL: $url")
                url
            } catch (e: Exception) {
                Log.e("FirebaseStorageHelper", "❌ Error getting download URL from documentRef: ${e.message}", e)
                // Fallback: Try documentRef directly
                try {
                    Log.d("FirebaseStorageHelper", "Trying documentRef.downloadUrl as fallback...")
                    val url = documentRef.downloadUrl.await()
                    Log.d("FirebaseStorageHelper", "✅ Successfully retrieved download URL from documentRef: $url")
                    url
                } catch (e2: Exception) {
                    Log.e("FirebaseStorageHelper", "❌ All methods failed to get download URL: ${e2.message}", e2)
                    e2.printStackTrace()
                    throw Exception("Failed to get download URL after upload. Upload may have succeeded but URL retrieval failed: ${e2.message}", e2)
                }
            }
            
            val urlString = downloadUrl.toString()
            Log.d("FirebaseStorageHelper", "✅✅✅ SUCCESS: Job application document uploaded and URL retrieved")
            Log.d("FirebaseStorageHelper", "   Document Type: $documentType")
            Log.d("FirebaseStorageHelper", "   Application ID: $applicationId")
            Log.d("FirebaseStorageHelper", "   Storage path: ${documentRef.path}")
            Log.d("FirebaseStorageHelper", "   Download URL: $urlString")
            
            urlString
        } catch (e: StorageException) {
            Log.e("FirebaseStorageHelper", "❌ Firebase Storage error uploading $documentType: ${e.errorCode} - ${e.message}", e)
            // Log specific error codes for debugging
            when {
                e.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND -> {
                    Log.e("FirebaseStorageHelper", "Storage bucket or path does not exist. Check Firebase Storage configuration.")
                }
                e.errorCode == StorageException.ERROR_QUOTA_EXCEEDED -> {
                    Log.e("FirebaseStorageHelper", "Storage quota exceeded.")
                }
                e.message?.contains("Unauthorized", ignoreCase = true) == true || 
                e.message?.contains("Permission denied", ignoreCase = true) == true -> {
                    Log.e("FirebaseStorageHelper", "❌ UNAUTHORIZED: Check Firebase Storage security rules for job_applications path.")
                    Log.e("FirebaseStorageHelper", "   Rules should allow: write access to job_applications/{applicationId}/{documentType}/*")
                }
                else -> {
                    Log.e("FirebaseStorageHelper", "Storage error (code: ${e.errorCode}): ${e.message}")
                }
            }
            e.printStackTrace()
            null
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "❌ Error uploading job application document ($documentType): ${e.message}", e)
            e.printStackTrace()
            Log.e("FirebaseStorageHelper", "   Application ID: $applicationId")
            Log.e("FirebaseStorageHelper", "   Document URI: $documentUri")
            null
        } finally {
            try {
                inputStream?.close()
            } catch (e: Exception) {
                Log.w("FirebaseStorageHelper", "Error closing input stream: ${e.message}")
            }
        }
    }
    
    /**
     * Convert document URI to Base64 string
     * @param context The application context
     * @param documentUri The URI of the document to convert
     * @param documentType The type of document (for logging)
     * @return Base64 encoded string of the document, or null if conversion failed
     */
    suspend fun convertDocumentToBase64(
        context: Context,
        documentUri: Uri,
        documentType: String
    ): String? {
        var inputStream: InputStream? = null
        return try {
            Log.d("FirebaseStorageHelper", "Converting job application document to base64: $documentType")
            
            // Get input stream from URI
            try {
                inputStream = context.contentResolver.openInputStream(documentUri)
                if (inputStream == null) {
                    Log.w("FirebaseStorageHelper", "openInputStream returned null, trying FileDescriptor")
                    try {
                        val fileDescriptor = context.contentResolver.openFileDescriptor(documentUri, "r")
                        if (fileDescriptor != null) {
                            inputStream = ParcelFileDescriptor.AutoCloseInputStream(fileDescriptor)
                            Log.d("FirebaseStorageHelper", "Opened input stream using FileDescriptor")
                        }
                    } catch (e: SecurityException) {
                        Log.e("FirebaseStorageHelper", "SecurityException opening file descriptor: ${e.message}")
                    }
                }
                
                if (inputStream == null) {
                    val filePath: String? = getFilePathFromUri(context, documentUri)
                    if (filePath != null) {
                        val file: File = File(filePath)
                        if (file.exists()) {
                            inputStream = FileInputStream(file)
                            Log.d("FirebaseStorageHelper", "Opened file directly from path: $filePath")
                        }
                    }
                }
                
                if (inputStream == null) {
                    Log.e("FirebaseStorageHelper", "All methods failed to open input stream for URI: $documentUri")
                    return null
                }
            } catch (e: SecurityException) {
                Log.e("FirebaseStorageHelper", "SecurityException accessing URI: ${e.message}")
                return null
            } catch (e: Exception) {
                Log.e("FirebaseStorageHelper", "Error opening input stream: ${e.message}", e)
                return null
            }
            
            // Read file bytes
            val bytes = inputStream.readBytes()
            Log.d("FirebaseStorageHelper", "Read ${bytes.size} bytes from document: $documentType")
            
            // Convert to base64
            val base64String = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            Log.d("FirebaseStorageHelper", "✅✅✅ SUCCESS: Document converted to base64")
            Log.d("FirebaseStorageHelper", "   Document Type: $documentType")
            Log.d("FirebaseStorageHelper", "   Base64 length: ${base64String.length} characters")
            Log.d("FirebaseStorageHelper", "   Original file size: ${bytes.size} bytes")
            
            base64String
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "❌ Error converting document to base64 ($documentType): ${e.message}", e)
            e.printStackTrace()
            Log.e("FirebaseStorageHelper", "   Document URI: $documentUri")
            null
        } finally {
            try {
                inputStream?.close()
            } catch (e: Exception) {
                Log.w("FirebaseStorageHelper", "Error closing input stream: ${e.message}")
            }
        }
    }
    
}

