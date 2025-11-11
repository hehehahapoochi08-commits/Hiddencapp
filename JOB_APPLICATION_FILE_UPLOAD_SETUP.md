# Job Application File Upload Setup

## Overview
The job application form now supports file uploads with role-specific requirements. Users can upload documents (resume, diploma, and rider-specific documents) based on the job role they're applying for.

## Role-Specific Requirements

### 1. Waiter
- **Required Documents:**
  - Resume (PDF)
- **Education:** Undergraduate applicants are welcome
- **Requirements Display:**
  - Resume (required)
  - Undergraduate applicants are welcome
  - Good communication skills
  - Customer service experience preferred

### 2. Cashier
- **Required Documents:**
  - Resume (PDF)
  - Diploma/Certificate (PDF/Image) - **Required (at least high school graduate)**
- **Education:** At least high school graduate
- **Requirements Display:**
  - Resume (required)
  - At least high school graduate
  - Basic math skills
  - Attention to detail
  - Cash handling experience preferred

### 3. Rider
- **Required Documents:**
  - Resume (PDF)
  - Government ID
  - TIN (Tax Identification Number)
  - Driver's License
  - NBI Clearance
  - OR/CR (Vehicle Registration)
  - Vaccination Proof
  - Drug Test Clearance
- **Requirements Display:**
  - Age: At least 18 years old
  - Valid government-issued ID
  - Tax Identification Number (TIN)
  - Valid driver's license (professional license for motorcycles)
  - NBI Clearance
  - OR/CR (Official Receipt/Certificate of Registration) if using vehicle
  - Smartphone with Android operating system
  - Bank Account or e-Wallet (GCash)
  - Vaccination Proof (fully vaccinated against COVID-19)
  - Drug Test Clearance from accredited laboratory
  - Resume (required)

## Features

### 1. Role Detection
- Automatically detects job role from department or title
- Supports: "waiter", "cashier", "rider", "other"
- Case-insensitive matching

### 2. Dynamic Form Fields
- Shows/hides fields based on job role:
  - **Waiter:** Resume only
  - **Cashier:** Resume + Diploma
  - **Rider:** Resume + All rider documents
  - **Other:** Resume only (default)

### 3. File Upload
- File picker for document selection
- Supports PDF and image files
- Shows selected file name after upload
- Validates required documents before submission

### 4. Document Upload to Firebase Storage
- Documents are uploaded to Firebase Storage at:
  - Path: `job_applications/{applicationId}/{documentType}/{timestamp}.{extension}`
- Document types:
  - `resume`
  - `diploma`
  - `id`
  - `tin`
  - `driverLicense`
  - `nbiClearance`
  - `orcr`
  - `vaccination`
  - `drugTest`

### 5. Application Submission
- Validates all required fields
- Validates required documents based on role
- Uploads all documents to Firebase Storage
- Saves application data to Firebase Realtime Database with document URLs
- Shows loading state during upload
- Displays success/error messages

## Firebase Structure

### Job Applications (Realtime Database)
```
/job_application/{applicationId}
  - id
  - jobPostingId
  - jobTitle
  - department
  - fullName
  - email
  - phone
  - experience
  - education
  - coverLetter
  - resumeUrl (Firebase Storage URL)
  - diplomaUrl (Firebase Storage URL)
  - idUrl (Firebase Storage URL)
  - tinUrl (Firebase Storage URL)
  - driverLicenseUrl (Firebase Storage URL)
  - nbiClearanceUrl (Firebase Storage URL)
  - orcrUrl (Firebase Storage URL)
  - vaccinationProofUrl (Firebase Storage URL)
  - drugTestClearanceUrl (Firebase Storage URL)
  - status (pending/reviewing/accepted/rejected)
  - appliedAt
  - reviewedAt
  - reviewerName
  - notes
```

### Job Application Documents (Firebase Storage)
```
job_applications/
  {applicationId}/
    resume/
      {timestamp}.pdf
    diploma/
      {timestamp}.pdf
    id/
      {timestamp}.pdf
    tin/
      {timestamp}.pdf
    driverLicense/
      {timestamp}.pdf
    nbiClearance/
      {timestamp}.pdf
    orcr/
      {timestamp}.pdf
    vaccination/
      {timestamp}.pdf
    drugTest/
      {timestamp}.pdf
```

## Firebase Rules

### Realtime Database
```json
"job_application": {
  ".read": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'",
  ".write": true
}
```

### Storage Rules
You need to add rules to Firebase Storage to allow uploads to `job_applications` path:
```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    // Allow anyone to upload job application documents
    match /job_applications/{applicationId}/{documentType}/{fileName} {
      allow write: if request.resource.size < 10 * 1024 * 1024; // 10MB limit
      allow read: if request.auth != null && 
        firebase.database().ref('/user/' + request.auth.uid + '/role').val() == 'admin';
    }
  }
}
```

## Files Modified

### 1. `JobApplication.kt`
- Added document URL fields:
  - `resumeUrl`
  - `diplomaUrl`
  - `idUrl`
  - `tinUrl`
  - `driverLicenseUrl`
  - `nbiClearanceUrl`
  - `orcrUrl`
  - `vaccinationProofUrl`
  - `drugTestClearanceUrl`

### 2. `dialog_job_application.xml`
- Added file upload UI components:
  - Resume upload card
  - Diploma upload card (conditional)
  - Rider documents section (conditional):
    - Government ID
    - TIN
    - Driver's License
    - NBI Clearance
    - OR/CR
    - Vaccination Proof
    - Drug Test Clearance
- Each upload button shows selected file name

### 3. `SimpleLoginActivity.kt`
- Added `determineJobRole()` function
- Added `getRoleSpecificRequirements()` function
- Added `setupRoleBasedFields()` function
- Added `setupFileUploadButtons()` function
- Added `updateFileSelectionUI()` function
- Added `getFileNameFromUri()` function
- Updated `submitJobApplication()` to handle file uploads
- Added file picker launcher using `ActivityResultContracts.GetContent()`

### 4. `FirebaseStorageHelper.kt`
- Added `uploadJobApplicationDocument()` function
- Supports PDF, JPG, PNG files
- Handles content:// and file:// URIs
- Returns download URL after upload

### 5. `FirebaseDatabaseHelper.kt`
- Updated `saveJobApplication()` to include document URLs

## User Flow

1. **User clicks "We're Hiring!" button**
   - Job postings list is displayed

2. **User clicks "Inquire" on a job posting**
   - Application form opens
   - Role is automatically detected from job title/department
   - Role-specific requirements are displayed
   - Relevant document upload fields are shown

3. **User fills out the form and uploads documents**
   - Required documents are marked with *
   - File picker opens when clicking upload buttons
   - Selected file name is displayed
   - All required documents must be uploaded before submission

4. **User submits application**
   - Form validation checks all fields
   - Document validation checks required documents based on role
   - Documents are uploaded to Firebase Storage
   - Application data is saved to Firebase Realtime Database
   - Success message is displayed

## Testing

### Test Waiter Application:
1. Create a job posting with department "Waiter" or title containing "waiter"
2. Click "Inquire" on the job posting
3. Verify only Resume upload field is shown
4. Upload resume (PDF)
5. Fill out form and submit
6. Verify application is saved with resume URL

### Test Cashier Application:
1. Create a job posting with department "Cashier" or title containing "cashier"
2. Click "Inquire" on the job posting
3. Verify Resume and Diploma upload fields are shown
4. Upload resume and diploma
5. Fill out form and submit
6. Verify application is saved with resume and diploma URLs

### Test Rider Application:
1. Create a job posting with department "Rider" or title containing "rider"
2. Click "Inquire" on the job posting
3. Verify all rider document upload fields are shown
4. Upload all required documents:
   - Resume
   - Government ID
   - TIN
   - Driver's License
   - NBI Clearance
   - OR/CR
   - Vaccination Proof
   - Drug Test Clearance
5. Fill out form and submit
6. Verify application is saved with all document URLs

## Next Steps

1. **Update Firebase Storage Rules:**
   - Go to Firebase Console > Storage > Rules
   - Add rules to allow uploads to `job_applications` path
   - Set file size limits (e.g., 10MB per file)

2. **Test File Uploads:**
   - Test with different file types (PDF, JPG, PNG)
   - Test with large files
   - Verify files are uploaded correctly
   - Verify download URLs are saved in Realtime Database

3. **View Applications:**
   - Check applications in web dashboard
   - Verify document URLs are accessible
   - Download and view documents

## Notes

- File picker uses Android's system file picker (no special permissions needed)
- Documents are uploaded to Firebase Storage before saving application
- Application is only saved if all documents are uploaded successfully
- File size limit: 10MB per file (configurable in Storage rules)
- Supported file types: PDF, JPG, PNG
- File names are extracted from URI and displayed to user
- All document uploads happen sequentially (one at a time)
- Upload progress is logged but not displayed to user (can be enhanced)

## Troubleshooting

### File picker not opening:
- Check if device has a file manager app installed
- Verify Android version supports ActivityResultContracts

### Documents not uploading:
- Check Firebase Storage rules
- Verify Firebase Storage is enabled in Firebase Console
- Check network connectivity
- Verify file size is within limits

### Application not saving:
- Check Firebase Realtime Database rules
- Verify all required documents are uploaded
- Check logcat for error messages
- Verify application ID is generated correctly

