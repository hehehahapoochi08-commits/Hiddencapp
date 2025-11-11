# How to Run the App

## ✅ Status
- ✅ All compilation errors fixed
- ✅ No linter errors
- ✅ Firebase structure updated (user_cart and user_order)
- ✅ Ready to build and run

## 🚀 Running the App

### Option 1: Run from Android Studio (Recommended)

1. **Open Android Studio**
   - Launch Android Studio
   - Open the project: `C:\Users\JOANNA MARIE\AndroidStudioProjects\Hiddencapp`

2. **Wait for Gradle Sync**
   - Android Studio will automatically sync Gradle dependencies
   - Wait for the sync to complete (check bottom status bar)

3. **Connect Device or Start Emulator**
   - **Physical Device**: Connect your Android phone via USB and enable USB debugging
   - **Emulator**: Click the AVD Manager icon and start an emulator

4. **Run the App**
   - Click the green "Run" button (▶️) in the toolbar
   - Or press `Shift + F10` (Windows/Linux) or `Ctrl + R` (Mac)
   - Select your device/emulator from the list
   - Wait for the app to build and install

5. **Check Logcat**
   - Open Logcat tab at the bottom of Android Studio
   - Filter by "Hiddencapp" to see app logs
   - Look for any runtime errors

### Option 2: Run from Command Line (If Java is Set Up)

```bash
# Set JAVA_HOME (adjust path to your Java installation)
set JAVA_HOME=C:\Program Files\Java\jdk-17
set PATH=%JAVA_HOME%\bin;%PATH%

# Build and install
cd "C:\Users\JOANNA MARIE\AndroidStudioProjects\Hiddencapp"
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

## 📱 What to Test

After the app runs, test the following:

1. **Login**
   - Try logging in with existing credentials
   - Check if cart loads correctly for each user

2. **Cart Persistence**
   - Add items to cart
   - Log out and log back in
   - Verify cart items are still there

3. **Separate Carts Per User**
   - Login as User A, add items to cart
   - Log out and login as User B
   - Verify User B has empty cart (or their own items)
   - Log back to User A and verify their cart is preserved

4. **Orders**
   - Place an order
   - Check Firebase Realtime Database:
     - `user_order/{uid}/{orderId}` - Should contain the order
     - `order/{orderId}` - Should also contain the order

5. **Firebase Structure**
   - Check Firebase Console → Realtime Database
   - Verify structure:
     ```
     user_cart/
       {uid}/
         {item_name}/...
     user_order/
       {uid}/
         {orderId}/...
     order/
       {orderId}/...
     ```

## 🐛 Troubleshooting

### Build Errors
- Make sure Android Studio is updated
- File → Invalidate Caches / Restart
- Build → Clean Project
- Build → Rebuild Project

### Firebase Connection Issues
- Check internet connection
- Verify `google-services.json` is in `app/` directory
- Check Firebase Console for database rules

### Java/Gradle Issues
- Use Android Studio (handles Java automatically)
- Or set JAVA_HOME to JDK 17 or later

## ✅ Expected Behavior

1. **Cart**: Each user has their own cart in `user_cart/{uid}/`
2. **Orders**: Each user's orders are in `user_order/{uid}/{orderId}/`
3. **Persistence**: Cart and orders persist after logout/login
4. **Separation**: Different users have separate carts and orders

---

**Ready to run!** Open Android Studio and click the Run button (▶️).


