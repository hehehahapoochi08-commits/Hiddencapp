# Firebase Storage Setup for Job Applications

## Problem
Images/documents uploaded in the job application form are not being stored in Firebase Storage, even though the upload function is being called.

## Solution

### 1. Firebase Storage Security Rules

You need to configure Firebase Storage security rules to allow uploading documents to the `job_applications` path. These rules are **separate** from Firebase Realtime Database rules.

#### Steps to Set Up Firebase Storage Rules:

1. **Open Firebase Console**:
   - Go to https://console.firebase.google.com/
   - Select your project

2. **Navigate to Storage**:
   - Click on "Storage" in the left sidebar
   - Click on the "Rules" tab

3. **Add Rules for Job Applications**:
   Add the following rules to allow public write access for job applications (since users submitting applications may not be authenticated):

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    // Job application documents - allow public write (for submissions), admin read
    match /job_applications/{applicationId}/{documentType}/{fileName} {
      // Allow anyone to upload (for job applications from Android app)
      allow write: if true;
      // Allow authenticated admin users to read
      allow read: if request.auth != null && 
                     firebase.database().ref('/user/' + request.auth.uid + '/role').get().val() == 'admin';
    }
    
    // Existing rules for other paths...
    match /delivery_photos/{allPaths=**} {
      allow read, write: if request.auth != null;
    }
    
    match /payment_receipts/{allPaths=**} {
      allow read, write: if request.auth != null;
    }
    
    match /profile_images/{allPaths=**} {
      allow read: if true;
      allow write: if request.auth != null;
    }
    
    match /menu_items/{allPaths=**} {
      allow read: if true;
      allow write: if request.auth != null;
    }
  }
}
```

**Important Notes**:
- The rule `allow write: if true;` allows **anyone** to upload documents to `job_applications`. This is necessary because users submitting job applications may not be authenticated.
- If you want to require authentication, change it to `allow write: if request.auth != null;`
- Admin read access is restricted to authenticated users with the 'admin' role.

4. **Publish the Rules**:
   - Click "Publish" to save the rules
   - Wait for the rules to be deployed (usually takes a few seconds)

### 2. Verify Firebase Storage is Enabled

1. **Check Storage is Enabled**:
   - In Firebase Console, go to "Storage"
   - If you see "Get Started" button, click it to enable Storage
   - Choose a location for your storage bucket (preferably same region as your database)

2. **Check Storage Bucket URL**:
   - In Firebase Console, go to "Storage" → "Files"
   - Note the bucket URL (e.g., `gs://your-project.appspot.com`)
   - This should match your `google-services.json` configuration

### 3. Verify Upload Function

The upload function `uploadJobApplicationDocument` in `FirebaseStorageHelper.kt` should:
1. Create a storage reference to `job_applications/{applicationId}/{documentType}/{fileName}`
2. Upload the file using `putStream()`
3. Get the download URL using `downloadUrl.await()`
4. Return the URL string

### 4. Check Logcat for Errors

When testing the upload, check Logcat for:
- `FirebaseStorageHelper`: Look for upload progress and success messages
- `SimpleLoginActivity`: Look for upload summary and error messages
- Error messages indicating permission denied or storage errors

### 5. Common Issues and Fixes

#### Issue 1: "Permission denied" error
**Solution**: 
- Check Firebase Storage rules are published
- Verify the rules allow write access to `job_applications/*`
- Check if Storage is enabled in Firebase Console

#### Issue 2: "Storage bucket not found" error
**Solution**:
- Verify Storage is enabled in Firebase Console
- Check `google-services.json` has the correct project configuration
- Verify Firebase Storage is initialized in the app

#### Issue 3: Download URL is null
**Solution**:
- Check if upload completed successfully (check bytes transferred)
- Verify the file was actually uploaded (check Firebase Console → Storage → Files)
- Try the alternative download URL retrieval methods

#### Issue 4: File upload fails silently
**Solution**:
- Check Logcat for error messages
- Verify file URI is valid and accessible
- Check file size (Firebase Storage has size limits)
- Verify internet connection

### 6. Testing Steps

1. **Test Upload**:
   - Open the app
   - Click "We're Hiring!"
   - Select a job posting and click "Inquire"
   - Fill out the form and upload a document
   - Click "Submit Application"
   - Check Logcat for upload progress and success messages

2. **Verify in Firebase Console**:
   - Go to Firebase Console → Storage → Files
   - Navigate to `job_applications/` folder
   - You should see folders for each application ID
   - Inside each folder, you should see the uploaded documents

3. **Verify in Realtime Database**:
   - Go to Firebase Console → Realtime Database
   - Navigate to `job_application/{applicationId}`
   - Check that document URLs are stored (e.g., `resumeUrl`, `diplomaUrl`, etc.)
   - URLs should be Firebase Storage download URLs (starting with `https://firebasestorage.googleapis.com/...`)

### 7. Firebase Storage Rules Template

Here's a complete rules template that includes job applications and other paths:

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    // Job application documents
    match /job_applications/{applicationId}/{documentType}/{fileName} {
      // Allow public write (for job applications from Android app)
      allow write: if true;
      // Allow authenticated admin users to read
      allow read: if request.auth != null && 
                     firebase.database().ref('/user/' + request.auth.uid + '/role').get().val() == 'admin';
    }
    
    // Delivery photos
    match /delivery_photos/{allPaths=**} {
      allow read, write: if request.auth != null;
    }
    
    // Payment receipts
    match /payment_receipts/{allPaths=**} {
      allow read, write: if request.auth != null;
    }
    
    // Profile images
    match /profile_images/{allPaths=**} {
      allow read: if true;
      allow write: if request.auth != null;
    }
    
    // Menu items
    match /menu_items/{allPaths=**} {
      allow read: if true;
      allow write: if request.auth != null;
    }
    
    // Default: Deny all other access
    match /{allPaths=**} {
      allow read, write: if false;
    }
  }
}
```

### 8. Security Considerations

1. **Public Write Access**: The current rules allow anyone to upload to `job_applications`. This is acceptable for job applications, but consider:
   - Adding file size limits
   - Adding file type validation
   - Adding rate limiting

2. **Admin Read Access**: Only authenticated admin users can read job application documents. This protects applicant privacy.

3. **File Size Limits**: Consider adding size limits in your rules:
```javascript
allow write: if request.resource.size < 10 * 1024 * 1024; // 10MB limit
```

4. **File Type Validation**: Consider restricting file types:
```javascript
allow write: if request.resource.contentType.matches('application/pdf') || 
                request.resource.contentType.matches('image/.*');
```

### 9. Next Steps

1. **Set up Firebase Storage rules** (most important)
2. **Test upload from Android app**
3. **Verify files appear in Firebase Console → Storage**
4. **Verify URLs are saved in Realtime Database**
5. **Test download from web dashboard**

### 10. Troubleshooting Checklist

- [ ] Firebase Storage is enabled in Firebase Console
- [ ] Firebase Storage rules are published and allow write to `job_applications/*`
- [ ] `google-services.json` is properly configured
- [ ] App has internet permission in `AndroidManifest.xml`
- [ ] File URI is valid and accessible
- [ ] File size is within limits
- [ ] Logcat shows upload progress and success messages
- [ ] Files appear in Firebase Console → Storage → Files
- [ ] URLs are saved in Realtime Database

## Summary

The main issue is likely that **Firebase Storage security rules are not configured** to allow uploads to the `job_applications` path. Follow the steps above to:
1. Set up Firebase Storage rules in Firebase Console
2. Allow public write access to `job_applications/*`
3. Test the upload and verify files appear in Storage
4. Verify URLs are saved in Realtime Database

Once the rules are set up, documents should upload successfully and URLs should be stored in Firebase Realtime Database.

