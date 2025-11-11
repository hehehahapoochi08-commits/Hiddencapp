# Job Applications Web Integration

## Overview
Job applications submitted from the Android app are now automatically visible in the web dashboard. The Flask backend fetches job applications directly from Firebase Realtime Database.

## Implementation

### Firebase Data Structure
Job applications are stored in Firebase Realtime Database at `/job_application/{applicationId}` with the following structure:
- `id`: Application ID (e.g., "APP-XXXXXXXX")
- `jobPostingId`: ID of the job posting
- `jobTitle`: Position/job title applied for
- `department`: Department of the job
- `fullName`: Full name of applicant
- `email`: Email address
- `phone`: Phone number
- `experience`: Work experience (optional, hidden for cook/rider)
- `education`: Education (optional, hidden for cook/rider)
- `coverLetter`: Cover letter (optional, hidden for cook/rider)
- `status`: Application status (pending, reviewing, accepted, rejected)
- `appliedAt`: Timestamp when applied (milliseconds since epoch)
- `reviewedAt`: Timestamp when reviewed (milliseconds since epoch, 0 if not reviewed)
- `reviewerName`: Name of the reviewer
- `notes`: Reviewer notes
- Document URLs:
  - `resumeUrl`: Resume document URL
  - `diplomaUrl`: Diploma document URL (for cashier)
  - `idUrl`: ID document URL (for rider)
  - `tinUrl`: TIN document URL (for rider)
  - `driverLicenseUrl`: Driver's license URL (for rider)
  - `nbiClearanceUrl`: NBI clearance URL (for rider)
  - `orcrUrl`: OR/CR document URL (for rider)
  - `vaccinationProofUrl`: Vaccination proof URL (for rider)
  - `drugTestClearanceUrl`: Drug test clearance URL (for rider)

### Flask API Endpoints

#### 1. GET /api/job-applications
- **Purpose**: Fetch all job applications from Firebase
- **Authentication**: Admin required
- **Returns**: List of all job applications
- **Data Transformation**:
  - `fullName` is split into `first_name` and `last_name`
  - `jobTitle` is mapped to `position` (for filtering)
  - `appliedAt` timestamp is converted to ISO format
  - `reviewedAt` timestamp is converted to ISO format (if exists)
  - All document URLs are included

#### 2. GET /api/job-applications/<app_id>
- **Purpose**: Fetch a single job application by ID
- **Authentication**: Admin required
- **Returns**: Single job application details
- **Data Transformation**: Same as GET all applications

#### 3. PUT /api/job-applications/<app_id>
- **Purpose**: Update job application status or notes
- **Authentication**: Admin required
- **Request Body**:
  ```json
  {
    "status": "reviewing|accepted|rejected",
    "notes": "Reviewer notes"
  }
  ```
- **Auto-updates**:
  - When status changes, `reviewedAt` is set to current timestamp
  - `reviewerName` is set to current admin's username or email

#### 4. DELETE /api/job-applications/<app_id>
- **Purpose**: Delete a job application
- **Authentication**: Admin required
- **Action**: Removes the application from Firebase

### Data Mapping

#### Firebase → Web Dashboard
| Firebase Field | Web Dashboard Field | Notes |
|---------------|---------------------|-------|
| `fullName` | `first_name`, `last_name` | Split by first space |
| `jobTitle` | `position` | Used for filtering |
| `department` | `department` | For display |
| `appliedAt` | `applied_at` | Converted from timestamp to ISO |
| `reviewedAt` | `reviewed_at` | Converted from timestamp to ISO |
| `reviewerName` | `reviewer_name` | Direct mapping |
| `coverLetter` | `cover_letter` | Snake case conversion |
| All `*Url` fields | `*_url` fields | Snake case conversion |

### Web Dashboard Features

1. **View All Applications**: Lists all job applications with filters
2. **Filter by Status**: pending, reviewing, accepted, rejected
3. **Filter by Position**: Filter by job title/position
4. **Search**: Search by name, email, or phone
5. **View Details**: View full application details including documents
6. **Update Status**: Change application status and add notes
7. **Delete Application**: Remove applications from the system

### Testing

1. **Submit Application from Android App**:
   - Open the app and click "We're Hiring!"
   - Select a job posting and click "Inquire"
   - Fill out the application form and submit
   - Application should be saved to Firebase at `/job_application/{appId}`

2. **View in Web Dashboard**:
   - Login to web dashboard as admin
   - Navigate to "Job Applications" page
   - The application should appear in the list
   - Click "View" to see full details
   - Click "Edit" to update status

3. **Update Status**:
   - Click "Edit" on an application
   - Select new status (reviewing, accepted, rejected)
   - Add notes if needed
   - Click "Save"
   - Status should update in Firebase
   - `reviewedAt` and `reviewerName` should be automatically set

### Troubleshooting

1. **Applications not showing in web dashboard**:
   - Check Flask server logs for errors
   - Verify Firebase is initialized correctly
   - Check Firebase Realtime Database rules allow admin read access
   - Verify the application was saved to Firebase (check Firebase Console)

2. **Status update not working**:
   - Check Flask server logs for errors
   - Verify admin token is valid
   - Check Firebase Realtime Database rules allow admin write access
   - Verify the application ID exists in Firebase

3. **Documents not displaying**:
   - Check if document URLs are stored in Firebase
   - Verify Firebase Storage rules allow reading documents
   - Check if documents were uploaded successfully from Android app

### Firebase Rules

Ensure Firebase Realtime Database rules allow admin access:

```json
{
  "job_application": {
    ".read": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'",
    ".write": true,
    "$applicationId": {
      ".read": "auth != null && root.child('user').child(auth.uid).child('role').val() == 'admin'",
      ".write": true
    }
  }
}
```

Note: The `.write: true` allows public write access (for Android app submissions), while read access is restricted to admins only.

### Next Steps

1. **Real-time Updates**: Consider adding real-time listeners to automatically refresh the web dashboard when new applications are submitted
2. **Email Notifications**: Send email notifications to admins when new applications are submitted
3. **Application Status History**: Track status changes over time
4. **Bulk Actions**: Allow bulk status updates for multiple applications
5. **Export**: Add ability to export applications to CSV/Excel

