# Job Application Form Setup

## Overview
The Android app now has a complete job application system where users can view job postings and submit applications directly from the login screen. The "We're Hiring!" button appears only when there are active job postings in Firebase.

## Features

### 1. Job Postings List Dialog
- Shows all active job postings from Firebase
- Each job posting displays:
  - Job Title
  - Department
  - Location
  - Job Type
  - Salary
  - Description (preview)
- Each job has an **"Inquire"** button

### 2. Job Application Form
When user clicks "Inquire" on a job posting:
- Shows application form with:
  - **Job Title and Department** (header)
  - **Requirements Section** (yellow card showing job-specific requirements)
  - **Application Fields**:
    - Full Name (required)
    - Email Address (required, validated)
    - Phone Number (required)
    - Work Experience (required, multiline)
    - Education (required, multiline)
    - Cover Letter (required, multiline)
  - **Submit Application** button
  - **Cancel** button

### 3. Requirements Display
- Requirements are shown in a highlighted yellow card at the top of the form
- If job posting has requirements, they are displayed
- Requirements are formatted as bullet points if they contain multiple lines
- If no requirements are specified, default requirements message is shown

### 4. Form Validation
- All fields are required
- Email must be valid format
- Error messages are shown for invalid/empty fields
- Submit button is disabled during submission

### 5. Application Submission
- Applications are saved to Firebase Realtime Database at `/job_application/{applicationId}`
- Application ID format: `APP-{UUID}`
- Status is set to "pending"
- Success message is shown after submission

## Firebase Structure

### Job Postings
```
/job_posting/{jobId}
  - title
  - description
  - requirements
  - department
  - location
  - jobType
  - salary
  - status (active/inactive/closed)
  - applicationDeadline
  - contactEmail
  - contactPhone
```

### Job Applications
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
  - status (pending/reviewing/accepted/rejected)
  - appliedAt
  - reviewedAt
  - reviewerName
  - notes
```

## Firebase Rules

### Job Postings
- **Read**: Public (anyone can view job postings)
- **Write**: Admin only (only admins can create/update/delete job postings)

### Job Applications
- **Read**: Admin only (only admins can view applications)
- **Write**: Public (anyone can submit applications - no authentication required)

```json
"job_posting": {
  ".read": true,
  ".write": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'"
},
"job_application": {
  ".read": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'",
  ".write": true
}
```

## User Flow

1. **User opens login screen**
   - App checks Firebase for active job postings
   - If active postings exist, "We're Hiring!" button appears

2. **User clicks "We're Hiring!" button**
   - Dialog shows list of all active job postings
   - Each posting has an "Inquire" button

3. **User clicks "Inquire" on a job posting**
   - Job postings list dialog closes
   - Application form dialog opens
   - Requirements for that specific job are displayed
   - User fills out the form

4. **User submits application**
   - Form is validated
   - Application is saved to Firebase
   - Success message is shown
   - Dialog closes

5. **Admin views applications**
   - Applications appear in web dashboard's Job Applications page
   - Admin can review, update status, and manage applications

## Files Created/Modified

### New Files:
1. **`app/src/main/java/com/example/hiddencapp/models/JobApplication.kt`**
   - Data class for job application model

2. **`app/src/main/res/layout/dialog_job_application.xml`**
   - Layout for job application form dialog
   - Includes requirements section and form fields

3. **`app/src/main/res/layout/dialog_job_postings_list.xml`**
   - Layout for job postings list dialog

4. **`app/src/main/res/layout/item_job_posting_card.xml`**
   - Layout for individual job posting card in the list

5. **`app/src/main/res/drawable/ic_briefcase.xml`**
   - Briefcase icon for experience field

### Modified Files:
1. **`app/src/main/java/com/example/hiddencapp/ui/activities/SimpleLoginActivity.kt`**
   - Updated `showJobHiringDialog()` to show job postings list
   - Added `showJobPostingsListDialog()` to display job postings with Inquire buttons
   - Added `showJobApplicationForm()` to show application form with requirements
   - Removed "Call Us" and "Contact Us" buttons
   - Added "Inquire" button functionality

2. **`app/src/main/java/com/example/hiddencapp/utils/FirebaseDatabaseHelper.kt`**
   - Added `saveJobApplication()` function to save applications to Firebase

3. **`firebase-database-rules.json`**
   - Added rules for `job_application` path
   - Public write access (anyone can submit applications)
   - Admin read access (only admins can view applications)

## Testing

### Test Job Application Flow:
1. Create a job posting in Firebase with status "active"
2. Open Android app login screen
3. "We're Hiring!" button should appear
4. Click the button to see job postings list
5. Click "Inquire" on a job posting
6. Application form should open with requirements displayed
7. Fill out the form and submit
8. Check Firebase to verify application was saved
9. Check web dashboard to verify application appears

### Test Requirements Display:
1. Create job posting with requirements field filled
2. Click "Inquire" on that job
3. Requirements should be displayed in yellow card
4. Requirements should be formatted as bullet points if multiline

### Test Form Validation:
1. Try to submit form with empty fields
2. Error messages should appear for each empty field
3. Try invalid email format
4. Error message should appear for email field
5. Fill all fields correctly and submit
6. Application should be saved successfully

## Next Steps

1. **Publish Firebase Rules**: Update Firebase Realtime Database rules in Firebase Console
2. **Create Job Postings**: Add job postings in Firebase or via web dashboard
3. **Test Application Flow**: Test the complete flow from viewing postings to submitting applications
4. **View Applications**: Check applications in web dashboard's Job Applications page

## Notes

- Applications can be submitted without user authentication (public write access)
- Only admins can view applications in the web dashboard
- Requirements are displayed prominently at the top of the application form
- All form fields are required and validated before submission
- Applications are automatically assigned "pending" status
- Application ID is generated automatically using UUID

