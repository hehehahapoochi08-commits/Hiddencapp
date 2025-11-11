# Job Posting Feature Setup

## Overview
The Android app now displays a "We're Hiring!" button on the login screen that appears only when there are active job postings in Firebase Realtime Database. When clicked, it shows all active job postings in a dialog.

## Features

### 1. Dynamic Button Visibility
- The "We're Hiring!" button is **only visible** when there are active job postings in Firebase
- Button is automatically hidden when no active job postings exist
- Button appears in the top-right corner of the login screen

### 2. Job Posting Display
- When clicked, the button fetches all active job postings from Firebase
- Displays job details including:
  - Job Title
  - Department
  - Location
  - Job Type
  - Salary
  - Description (truncated to 100 characters)
  - Application Deadline
  - Contact Information (Email and Phone)

### 3. Contact Actions
- **Contact Us** button: Opens email app with pre-filled job application email
- **Call Us** button: Opens phone dialer with contact number
- Contact information is taken from the job postings or uses default values

## Firebase Structure

Job postings are stored in Firebase Realtime Database at:
```
/job_posting/{jobId}
```

### Required Fields:
- `title` (String): Job title
- `description` (String): Job description
- `status` (String): "active", "inactive", or "closed" (default: "active")
- `applicationDeadline` (Number): Timestamp in milliseconds (optional, 0 = no deadline)

### Optional Fields:
- `requirements` (String): Job requirements
- `location` (String): Job location
- `jobType` (String): Type of job (full-time, part-time, etc.)
- `salary` (String): Salary information
- `department` (String): Department name
- `contactEmail` (String): Contact email
- `contactPhone` (String): Contact phone number
- `postedBy` (String): Who posted the job
- `createdAt` (Number): Creation timestamp
- `updatedAt` (Number): Update timestamp

## Firebase Rules

The Firebase Realtime Database rules allow:
- **Read**: Anyone (public read access for job postings)
- **Write**: Only admins can create/update/delete job postings

```json
"job_posting": {
  ".read": true,
  ".write": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'",
  "$jobId": {
    ".read": true,
    ".write": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'"
  }
}
```

## Active Job Posting Criteria

A job posting is considered **active** if:
1. `status` field is "active" (case-insensitive)
2. `applicationDeadline` has not passed (if set)
3. `applicationDeadline` is 0 or not set (no deadline = always active)

## How to Post a Job

### From Web Dashboard:
1. Navigate to the Job Postings section in the admin dashboard
2. Click "Add New Job Posting"
3. Fill in the job details:
   - Title (required)
   - Description (required)
   - Department (required)
   - Job Type (required)
   - Location, Salary, Requirements (optional)
   - Contact Email and Phone (optional)
   - Application Deadline (optional)
4. Set Status to "active"
5. Click "Save"

### The job posting will automatically appear in the Android app:
- The "We're Hiring!" button will appear on the login screen
- Users can click the button to view job details
- Users can contact you directly via email or phone

## Testing

### Test Job Posting Creation:
1. Create a job posting in Firebase with status "active"
2. Open the Android app login screen
3. The "We're Hiring!" button should appear
4. Click the button to see the job posting details

### Test Job Posting Deletion/Deactivation:
1. Set a job posting's status to "inactive" or "closed" in Firebase
2. Or delete the job posting
3. Open the Android app login screen
4. The "We're Hiring!" button should disappear

### Test Application Deadline:
1. Create a job posting with `applicationDeadline` set to a past date
2. The job posting should not appear as active
3. The "We're Hiring!" button should not appear

## Files Modified

1. **`app/src/main/java/com/example/hiddencapp/models/JobPosting.kt`**
   - New data class for job posting model

2. **`app/src/main/java/com/example/hiddencapp/utils/FirebaseDatabaseHelper.kt`**
   - Added `getJobPostings()` function to fetch job postings from Firebase
   - Added `hasActiveJobPostings()` function to check if there are active job postings

3. **`app/src/main/java/com/example/hiddencapp/ui/activities/SimpleLoginActivity.kt`**
   - Added `checkJobPostings()` function to check for active job postings on startup
   - Updated `showJobHiringDialog()` to fetch and display job postings from Firebase
   - Button visibility is now dynamic based on Firebase data

4. **`app/src/main/res/layout/activity_login.xml`**
   - Added "We're Hiring!" button (initially hidden)
   - Button is shown/hidden based on Firebase job postings

5. **`firebase-database-rules.json`**
   - Added rules for `job_posting` path
   - Public read access, admin write access

## Notes

- The button check happens asynchronously when the login screen loads
- If there's an error fetching job postings, the button will remain hidden
- Job postings are filtered to show only active ones
- Application deadlines are checked in milliseconds (timestamp format)
- Contact information from job postings is used, with fallback to default values

## Troubleshooting

### Button Not Appearing:
1. Check if job postings exist in Firebase at `/job_posting`
2. Verify job posting has `status: "active"`
3. Check if `applicationDeadline` has passed (if set)
4. Check Android logcat for errors: `SimpleLoginActivity` and `FirebaseDatabaseHelper`

### Job Postings Not Showing in Dialog:
1. Check Firebase rules allow reading from `/job_posting`
2. Verify job posting data structure matches the model
3. Check Android logcat for parsing errors

### Contact Buttons Not Working:
1. Verify email/phone fields in job posting
2. Check if device has email/phone apps installed
3. Check Android logcat for intent errors

