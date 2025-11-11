# Social Login Setup Guide

## Facebook Login Setup

### 1. Create Facebook App
1. Go to [Facebook Developers](https://developers.facebook.com/)
2. Click "Create App" and select "Consumer" or "Other"
3. Fill in your app details

### 2. Get Facebook Credentials
1. In your Facebook App dashboard, go to "Settings" > "Basic"
2. Copy your **App ID** and **App Secret**
3. Add your Android package name and class name in "Settings" > "Basic"

### 3. Update Configuration Files

#### Update `app/src/main/res/values/strings.xml`:
```xml
<string name="facebook_app_id">YOUR_ACTUAL_FACEBOOK_APP_ID</string>
<string name="facebook_client_token">YOUR_ACTUAL_FACEBOOK_CLIENT_TOKEN</string>
<string name="fb_login_protocol_scheme">fbYOUR_ACTUAL_FACEBOOK_APP_ID</string>
```

#### Update `app/src/main/AndroidManifest.xml`:
Add your Facebook App ID to the meta-data section.

## Google Sign-In Setup

### 1. Create Google Cloud Project
1. Go to [Google Cloud Console](https://console.cloud.google.com/)
2. Create a new project or select existing one
3. Enable Google Sign-In API

### 2. Configure OAuth 2.0
1. Go to "Credentials" in Google Cloud Console
2. Click "Create Credentials" > "OAuth 2.0 Client IDs"
3. Select "Android" as application type
4. Add your package name and SHA-1 fingerprint

### 3. Get Web Client ID
1. In the same project, create a "Web application" OAuth client
2. Copy the **Client ID** (this is your Web Client ID)

### 4. Update Configuration Files

#### Update `app/src/main/res/values/strings.xml`:
```xml
<string name="default_web_client_id">YOUR_ACTUAL_GOOGLE_WEB_CLIENT_ID</string>
```

#### Update `SocialLoginManager.kt`:
Replace `YOUR_GOOGLE_WEB_CLIENT_ID` with your actual Web Client ID in the `setupGoogleSignIn` method.

## Firebase Setup (Optional)

### 1. Create Firebase Project (For Advanced Features)
1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Create a new project
3. Add your Android app to the project

### 2. Download Configuration
1. Download `google-services.json`
2. Place it in your `app/` directory

### 3. Add Firebase Dependencies (Optional)
Add to `app/build.gradle`:
```gradle
implementation platform('com.google.firebase:firebase-bom:32.7.0')
implementation 'com.google.firebase:firebase-auth-ktx'
```

**Note**: The current implementation uses `SimpleSocialLoginManager` which works without Firebase. Firebase is only needed for advanced authentication features.

## Testing

### Facebook Login
1. Make sure you're using a device with Facebook app installed
2. Test with a Facebook account
3. Check logs for any errors

### Google Sign-In
1. Test on a device with Google Play Services
2. Use a Google account for testing
3. Check logs for authentication flow

## Troubleshooting

### Common Issues:
1. **Facebook Login Error**: Check App ID and Client Token
2. **Google Sign-In Error**: Verify Web Client ID and package name
3. **SHA-1 Fingerprint**: Make sure it matches in Google Console
4. **Package Name**: Must match exactly in all configurations

### Debug Steps:
1. Check Android logs for error messages
2. Verify all credentials are correct
3. Test on physical device (not emulator for Facebook)
4. Ensure internet connectivity

## Security Notes:
- Never commit real credentials to version control
- Use environment variables or secure storage for production
- Regularly rotate your app secrets
- Test thoroughly before production deployment
