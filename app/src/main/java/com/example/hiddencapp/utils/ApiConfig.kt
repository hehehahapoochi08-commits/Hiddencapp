package com.example.hiddencapp.utils

object ApiConfig {
    // Base URL for Flask API
    // Update this to your computer's IP address when running Flask server
    // Example: "http://192.168.1.100:5000"
    const val BASE_URL = "http://192.168.1.14:5000"
    
    // Authentication endpoints
    const val LOGIN = "$BASE_URL/api/auth/login"
    const val SIGNUP = "$BASE_URL/api/auth/signup"
    const val ADMIN_LOGIN = "$BASE_URL/api/auth/admin_login"
    const val RIDER_LOGIN = "$BASE_URL/api/auth/rider_login"
    const val CHECK_USER = "$BASE_URL/api/auth/check_user"
    
    // Menu endpoints
    const val MENU = "$BASE_URL/api/menu"
    const val MENU_CATEGORIES = "$BASE_URL/api/menu/categories"
    
    // Order endpoints
    const val ORDERS = "$BASE_URL/api/orders"
    const val CREATE_ORDER = "$BASE_URL/api/orders/android"  // Android-specific endpoint
    
    // Delivery Address endpoints
    const val SAVE_DELIVERY_ADDRESS = "$BASE_URL/api/delivery_addresses/save"
    const val SYNC_DELIVERY_ADDRESSES = "$BASE_URL/api/delivery_addresses/sync"
    const val GET_DELIVERY_ADDRESSES = "$BASE_URL/api/delivery_addresses/get"
    const val UPDATE_DELIVERY_ADDRESS = "$BASE_URL/api/delivery_addresses/update"
    const val DELETE_DELIVERY_ADDRESS = "$BASE_URL/api/delivery_addresses/delete"
}
