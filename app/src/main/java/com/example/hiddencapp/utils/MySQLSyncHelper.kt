package com.example.hiddencapp.utils

import android.util.Log
import com.example.hiddencapp.data.managers.DataManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object MySQLSyncHelper {
    private const val TAG = "MySQLSyncHelper"
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
    
    /**
     * Save delivery address to MySQL via Flask API
     */
    suspend fun saveDeliveryAddressToMySQL(
        userId: Int,
        userEmail: String,
        username: String,
        address: DataManager.DeliveryAddress
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("user_id", userId)
                put("user_email", userEmail)
                put("username", username)
                put("address_id", address.id)
                put("label", address.label)
                put("municipality", address.municipality)
                put("barangay", address.barangay)
                put("specific_address", address.specificAddress)
                put("is_default", address.isDefault)
            }
            
            val body = json.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(ApiConfig.SAVE_DELIVERY_ADDRESS)
                .post(body)
                .build()
            
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            
            if (response.isSuccessful && responseBody != null) {
                val jsonResponse = JSONObject(responseBody)
                val success = jsonResponse.optBoolean("success", false)
                if (success) {
                    Log.d(TAG, "Delivery address saved to MySQL: ${address.label}")
                    return@withContext true
                } else {
                    val errorMsg = jsonResponse.optString("message", "Unknown error")
                    Log.e(TAG, "Failed to save delivery address to MySQL: $errorMsg")
                }
            } else {
                Log.e(TAG, "HTTP error saving delivery address to MySQL: ${response.code}")
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error saving delivery address to MySQL: ${e.message}", e)
            false
        }
    }
    
    /**
     * Sync all delivery addresses to MySQL via Flask API
     */
    suspend fun syncDeliveryAddressesToMySQL(
        userId: Int,
        userEmail: String,
        username: String,
        addresses: List<DataManager.DeliveryAddress>
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val addressesArray = JSONArray()
            addresses.forEach { address ->
                addressesArray.put(JSONObject().apply {
                    put("address_id", address.id)
                    put("label", address.label)
                    put("municipality", address.municipality)
                    put("barangay", address.barangay)
                    put("specific_address", address.specificAddress)
                    put("is_default", address.isDefault)
                })
            }
            
            val json = JSONObject().apply {
                put("user_id", userId)
                put("user_email", userEmail)
                put("username", username)
                put("addresses", addressesArray)
            }
            
            val body = json.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(ApiConfig.SYNC_DELIVERY_ADDRESSES)
                .post(body)
                .build()
            
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            
            if (response.isSuccessful && responseBody != null) {
                val jsonResponse = JSONObject(responseBody)
                val success = jsonResponse.optBoolean("success", false)
                if (success) {
                    Log.d(TAG, "Synced ${addresses.size} delivery addresses to MySQL")
                    return@withContext true
                } else {
                    val errorMsg = jsonResponse.optString("message", "Unknown error")
                    Log.e(TAG, "Failed to sync delivery addresses to MySQL: $errorMsg")
                }
            } else {
                Log.e(TAG, "HTTP error syncing delivery addresses to MySQL: ${response.code}")
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing delivery addresses to MySQL: ${e.message}", e)
            false
        }
    }
    
    /**
     * Load delivery addresses from MySQL via Flask API
     */
    suspend fun loadDeliveryAddressesFromMySQL(userId: Int): List<DataManager.DeliveryAddress> = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("user_id", userId)
            }
            
            val body = json.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(ApiConfig.GET_DELIVERY_ADDRESSES)
                .post(body)
                .build()
            
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            
            if (response.isSuccessful && responseBody != null) {
                val jsonResponse = JSONObject(responseBody)
                val success = jsonResponse.optBoolean("success", false)
                if (success) {
                    val addressesArray = jsonResponse.optJSONArray("addresses") ?: JSONArray()
                    val addresses = mutableListOf<DataManager.DeliveryAddress>()
                    
                    for (i in 0 until addressesArray.length()) {
                        val addressObj = addressesArray.getJSONObject(i)
                        val address = DataManager.DeliveryAddress(
                            id = addressObj.optString("address_id", ""),
                            label = addressObj.optString("label", ""),
                            municipality = addressObj.optString("municipality", ""),
                            barangay = addressObj.optString("barangay", ""),
                            specificAddress = addressObj.optString("specific_address", ""),
                            isDefault = addressObj.optBoolean("is_default", false)
                        )
                        addresses.add(address)
                    }
                    
                    Log.d(TAG, "Loaded ${addresses.size} delivery addresses from MySQL")
                    return@withContext addresses
                } else {
                    val errorMsg = jsonResponse.optString("message", "Unknown error")
                    Log.e(TAG, "Failed to load delivery addresses from MySQL: $errorMsg")
                }
            } else {
                Log.e(TAG, "HTTP error loading delivery addresses from MySQL: ${response.code}")
            }
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading delivery addresses from MySQL: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Update delivery address in MySQL via Flask API
     */
    suspend fun updateDeliveryAddressInMySQL(
        userId: Int,
        userEmail: String,
        username: String,
        address: DataManager.DeliveryAddress
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("user_id", userId)
                put("user_email", userEmail)
                put("username", username)
                put("address_id", address.id)
                put("label", address.label)
                put("municipality", address.municipality)
                put("barangay", address.barangay)
                put("specific_address", address.specificAddress)
                put("is_default", address.isDefault)
            }
            
            val body = json.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(ApiConfig.UPDATE_DELIVERY_ADDRESS)
                .post(body)
                .build()
            
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            
            if (response.isSuccessful && responseBody != null) {
                val jsonResponse = JSONObject(responseBody)
                val success = jsonResponse.optBoolean("success", false)
                if (success) {
                    Log.d(TAG, "Delivery address updated in MySQL: ${address.label}")
                    return@withContext true
                } else {
                    val errorMsg = jsonResponse.optString("message", "Unknown error")
                    Log.e(TAG, "Failed to update delivery address in MySQL: $errorMsg")
                }
            } else {
                Log.e(TAG, "HTTP error updating delivery address in MySQL: ${response.code}")
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error updating delivery address in MySQL: ${e.message}", e)
            false
        }
    }
    
    /**
     * Delete delivery address from MySQL via Flask API
     */
    suspend fun deleteDeliveryAddressFromMySQL(
        userId: Int,
        addressId: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("user_id", userId)
                put("address_id", addressId)
            }
            
            val body = json.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(ApiConfig.DELETE_DELIVERY_ADDRESS)
                .post(body)
                .build()
            
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            
            if (response.isSuccessful && responseBody != null) {
                val jsonResponse = JSONObject(responseBody)
                val success = jsonResponse.optBoolean("success", false)
                if (success) {
                    Log.d(TAG, "Delivery address deleted from MySQL: $addressId")
                    return@withContext true
                } else {
                    val errorMsg = jsonResponse.optString("message", "Unknown error")
                    Log.e(TAG, "Failed to delete delivery address from MySQL: $errorMsg")
                }
            } else {
                Log.e(TAG, "HTTP error deleting delivery address from MySQL: ${response.code}")
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting delivery address from MySQL: ${e.message}", e)
            false
        }
    }
    
    /**
     * Send order to Flask API (MySQL database) so it appears in web orders management
     */
    suspend fun sendOrderToMySQL(
        orderNumber: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        customerId: String, // Firebase UID
        deliveryAddress: String,
        municipality: String,
        barangay: String,
        specificAddress: String = "", // Specific address details
        totalPrice: Double,
        paymentMethod: String,
        items: List<com.example.hiddencapp.ui.models.CartItem>,
        specialInstructions: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Preparing to send order to MySQL: $orderNumber")
            Log.d(TAG, "  Customer: $customerName ($customerEmail)")
            Log.d(TAG, "  Firebase UID: $customerId")
            Log.d(TAG, "  Total Price: $totalPrice")
            Log.d(TAG, "  Items: ${items.size}")
            
            // Build order items array
            val itemsArray = JSONArray()
            items.forEachIndexed { index, cartItem ->
                val priceValue = cartItem.price.replace("₱", "").replace(",", "").toDoubleOrNull() ?: 0.0
                Log.d(TAG, "  Item ${index + 1}: ${cartItem.name} x${cartItem.quantity} = $priceValue")
                itemsArray.put(JSONObject().apply {
                    // Try to extract menu item ID from name or use name as identifier
                    // Flask API will need to look up menu item by name if ID is not available
                    put("menu_item_name", cartItem.name)
                    put("quantity", cartItem.quantity)
                    put("price", priceValue)
                })
            }
            
            // Build full delivery address
            val fullAddress = buildString {
                if (specificAddress.isNotEmpty()) {
                    append(specificAddress)
                    append(", ")
                }
                if (barangay.isNotEmpty()) {
                    append(barangay)
                    append(", ")
                }
                if (municipality.isNotEmpty()) {
                    append(municipality)
                    if (deliveryAddress.isNotEmpty() && !deliveryAddress.contains(municipality) && !deliveryAddress.contains(barangay)) {
                        append(", ")
                        append(deliveryAddress)
                    }
                } else if (deliveryAddress.isNotEmpty()) {
                    append(deliveryAddress)
                }
            }.ifEmpty { deliveryAddress }
            
            // Build delivery area (municipality + barangay)
            val deliveryArea = buildString {
                if (barangay.isNotEmpty()) {
                    append(barangay)
                }
                if (municipality.isNotEmpty()) {
                    if (isNotEmpty()) append(", ")
                    append(municipality)
                }
            }
            
            val json = JSONObject().apply {
                // Order identification
                put("order_number", orderNumber)
                
                // Customer information
                put("customer_name", customerName)
                put("contact_number", customerPhone)
                put("customer_email", customerEmail)
                put("firebase_uid", customerId) // Firebase UID for user mapping
                
                // Delivery information
                put("delivery_address", fullAddress)
                put("delivery_area", deliveryArea)
                
                // Order details
                put("total_price", totalPrice)
                put("status", "Pending") // MySQL expects "Pending" status
                put("payment_method", paymentMethod)
                put("special_instructions", specialInstructions)
                
                // Order items
                put("items", itemsArray)
            }
            
            val jsonString = json.toString()
            Log.d(TAG, "========================================")
            Log.d(TAG, "Sending order to MySQL via Flask API")
            Log.d(TAG, "URL: ${ApiConfig.CREATE_ORDER}")
            Log.d(TAG, "Request JSON length: ${jsonString.length} chars")
            Log.d(TAG, "Request JSON: $jsonString")
            Log.d(TAG, "========================================")
            
            val body = jsonString.toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(ApiConfig.CREATE_ORDER)
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .build()
            
            Log.d(TAG, "Executing HTTP request...")
            Log.d(TAG, "Request URL: ${request.url}")
            Log.d(TAG, "Request method: ${request.method}")
            
            val startTime = System.currentTimeMillis()
            val response = client.newCall(request).execute()
            val endTime = System.currentTimeMillis()
            val responseBody = response.body?.string()
            
            Log.d(TAG, "========================================")
            Log.d(TAG, "HTTP Response received")
            Log.d(TAG, "Response code: ${response.code}")
            Log.d(TAG, "Response time: ${endTime - startTime}ms")
            Log.d(TAG, "Response body: $responseBody")
            Log.d(TAG, "========================================")
            
            if (response.isSuccessful && responseBody != null) {
                val jsonResponse = JSONObject(responseBody)
                val success = jsonResponse.optBoolean("success", false)
                if (success) {
                    val orderId = jsonResponse.optInt("order_id", 0)
                    val orderNumber = jsonResponse.optString("order_number", "")
                    Log.d(TAG, "✅ Order sent to MySQL successfully: $orderNumber (ID: $orderId)")
                    return@withContext true
                } else {
                    val errorMsg = jsonResponse.optString("error", jsonResponse.optString("message", "Unknown error"))
                    Log.e(TAG, "❌ Failed to send order to MySQL: $errorMsg")
                }
            } else {
                Log.e(TAG, "❌ HTTP error sending order to MySQL: ${response.code}")
                Log.e(TAG, "   Response body: $responseBody")
                if (responseBody != null) {
                    try {
                        val jsonResponse = JSONObject(responseBody)
                        val errorMsg = jsonResponse.optString("error", jsonResponse.optString("message", "Unknown error"))
                        Log.e(TAG, "   Error message: $errorMsg")
                    } catch (e: Exception) {
                        Log.e(TAG, "   Could not parse error response")
                    }
                }
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exception sending order to MySQL: ${e.message}", e)
            e.printStackTrace()
            false
        }
    }
}


