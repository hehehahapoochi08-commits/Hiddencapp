# 🔗 MySQL Database Connection Setup

## 🎯 **Overview**

Your Android app will connect to the same MySQL database (`afos`) that your Flask web application uses through API calls to your Flask backend.

## 📊 **Database Architecture**

```
Android App → Flask API → MySQL Database (afos)
     ↓           ↓              ↓
  Login Form → /login → users table
  Menu Data → /menu → menu_items table
  Orders → /orders → orders table
```

## 🔧 **Setup Steps**

### **Step 1: Start Your Flask Server**

1. **Navigate to your Flask app directory:**
   ```bash
   cd "C:\Hidden Cuisine App Based\AFOSU2025_NEW_COPY 7 medyo kumpleto na may nangyayare na"
   ```

2. **Activate your virtual environment:**
   ```bash
   venv\Scripts\activate
   ```

3. **Start the Flask server:**
   ```bash
   python ki.py
   ```

4. **Your Flask server should be running on:**
   ```
   http://localhost:5000
   ```

### **Step 2: Find Your Computer's IP Address**

1. **Open Command Prompt** and run:
   ```bash
   ipconfig
   ```

2. **Look for your local IP address** (usually starts with 192.168.x.x)
   ```
   IPv4 Address. . . . . . . . . . . : 192.168.1.100
   ```

3. **Update the Android app configuration:**
   - Open `app/src/main/java/com/example/hiddencapp/config/ApiConfig.kt`
   - Change `BASE_URL` to your IP address:
   ```kotlin
   const val BASE_URL = "http://192.168.1.100:5000/"
   ```

### **Step 3: Test the Connection**

1. **Build and install the app:**
   ```bash
   .\gradlew.bat assembleDebug
   .\gradlew.bat installDebug
   ```

2. **Test login with existing user:**
   - Open the app on your phone
   - Try logging in with a user from your MySQL database
   - Check if the login works

## 🗄️ **Database Tables**

Your MySQL database (`afos`) contains these tables:

### **Users Table**
```sql
CREATE TABLE users (
    id INT PRIMARY KEY,
    username VARCHAR(80) UNIQUE,
    email VARCHAR(120) UNIQUE,
    password_hash VARCHAR(256),
    first_name VARCHAR(80),
    last_name VARCHAR(80),
    phone VARCHAR(20),
    role VARCHAR(20) DEFAULT 'customer',
    vehicle_info VARCHAR(120),
    avatar VARCHAR(255)
);
```

### **Menu Items Table**
```sql
CREATE TABLE menu_items (
    id INT PRIMARY KEY,
    name VARCHAR(100),
    category VARCHAR(50),
    price FLOAT,
    description TEXT,
    image TEXT,
    status VARCHAR(20) DEFAULT 'available',
    prep_time INT DEFAULT 15,
    discount INT DEFAULT 0,
    free_shipping BOOLEAN DEFAULT FALSE
);
```

### **Orders Table**
```sql
CREATE TABLE orders (
    id INT PRIMARY KEY,
    user_id INT,
    rider_id INT,
    total_price FLOAT,
    status VARCHAR(50) DEFAULT 'Pending',
    created_at DATETIME,
    customer_name VARCHAR(100),
    contact_number VARCHAR(20),
    delivery_address TEXT,
    delivery_area VARCHAR(100),
    free_shipping BOOLEAN,
    discount INT,
    special_instructions TEXT,
    payment_method VARCHAR(50)
);
```

## 🔌 **API Endpoints**

Your Flask app provides these endpoints for the Android app:

### **Authentication**
- `POST /login` - User login
- `POST /signup` - User registration
- `POST /admin_login` - Admin login
- `POST /rider_login` - Rider login

### **Menu**
- `GET /menu` - Get all menu items
- `GET /menu/categories` - Get menu categories
- `GET /menu/{category}` - Get items by category

### **Orders**
- `POST /orders` - Create new order
- `GET /orders` - Get user orders
- `GET /orders/{id}` - Get specific order
- `PUT /orders/{id}/status` - Update order status

### **Admin**
- `GET /admin/orders` - Get all orders
- `GET /admin/menu` - Get menu for admin
- `POST /admin/menu` - Create menu item
- `PUT /admin/menu/{id}` - Update menu item
- `DELETE /admin/menu/{id}` - Delete menu item

## 🚨 **Troubleshooting**

### **Connection Issues**
1. **Check Flask server is running:**
   - Open browser and go to `http://localhost:5000`
   - You should see your Flask app

2. **Check IP address:**
   - Make sure your phone and computer are on the same network
   - Update `ApiConfig.kt` with correct IP address

3. **Check firewall:**
   - Allow Python/Flask through Windows Firewall
   - Or temporarily disable firewall for testing

### **Database Issues**
1. **Check MySQL is running:**
   - Make sure MySQL service is started
   - Verify database `afos` exists

2. **Check database connection:**
   - Test your Flask app's database connection
   - Verify credentials in `ki.py`

### **App Issues**
1. **Check network permissions:**
   - App has `INTERNET` permission in AndroidManifest.xml
   - `usesCleartextTraffic="true"` is set

2. **Check API responses:**
   - Use logging interceptor to see API calls
   - Check Flask server logs for errors

## 🎯 **Testing Checklist**

- [ ] Flask server running on localhost:5000
- [ ] MySQL database `afos` accessible
- [ ] Computer IP address found and updated in app
- [ ] Phone and computer on same network
- [ ] App builds and installs successfully
- [ ] Login works with existing user
- [ ] Menu data loads from database
- [ ] Orders can be created and retrieved

## 🎉 **Success!**

Once everything is connected, your Android app will:
- ✅ Use the same user accounts as your website
- ✅ Show the same menu items
- ✅ Create orders in the same database
- ✅ Sync data between web and mobile

**Your Android app and website now share the same MySQL database!** 🚀










