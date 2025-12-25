# Google Sheets Integration Setup

This app submits KYC data to Google Sheets using Google Apps Script. Follow these steps to set up the integration:

## Step 1: Create a Google Sheet

1. Go to [Google Sheets](https://sheets.google.com)
2. Create a new spreadsheet
3. Name it "Ujjawala 3.0 KYC Data" (or any name you prefer)
4. Add the following headers in the first row (Row 1):
   - Candidate Name
   - Aadhaar Number
   - Date of Birth
   - Ration Card Number
   - Village/Locality
   - Mobile Number
   - Nominee Name
   - Nominee Date of Birth
   - Nominee Aadhaar Number
   - Relation with Candidate

## Step 2: Create Google Apps Script

1. In your Google Sheet, go to **Extensions** → **Apps Script**
2. Delete any existing code
3. Paste the following code:

```javascript
// Configuration: Set the ID of your existing Aadhaar sheet
// You can find this in the sheet URL: https://docs.google.com/spreadsheets/d/SHEET_ID_HERE/edit
var EXISTING_AADHAAR_SHEET_ID = '1xd85s8Zx29nFUf59Jd47hOCKlNmgH4pQpJFtyMoQd60';
var EXISTING_AADHAAR_COLUMN_INDEX = 4; // Column D in the existing sheet

// Configuration for current sheet (where new KYC data is submitted)
var CURRENT_SHEET_AADHAAR_COLUMN_INDEX = 2; // Column B in the current sheet (based on row structure)

// Configuration: Email authorization sheet
// Create a new Google Sheet with authorized email addresses in Column A
// Copy the Sheet ID from the URL and paste it below
var AUTHORIZED_EMAILS_SHEET_ID = '12LIS2U0z_CZ7FaEs2EgDcIoUaWWLkWCd8hvZbz_iYg4';
var AUTHORIZED_EMAILS_COLUMN_INDEX = 1; // Column A (1 = A, 2 = B, etc.) 

function doPost(e) {
  try {
    // Check if request has data
    if (!e.postData || !e.postData.contents) {
      return ContentService.createTextOutput(JSON.stringify({
        'isAuthorized': false,
        'message': 'No data received'
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    var data = JSON.parse(e.postData.contents);
    
    // IMPORTANT: Check email validation FIRST before other actions
    // Check if this is an email validation request
    if (data.action === 'validateEmail' && data.email) {
      return validateEmail(data.email);
    }
    
    // Check if this is an Aadhaar check request
    if (data.action === 'checkAadhaar' && data.aadhaarNumber) {
      return checkAadhaarExists(data.aadhaarNumber);
    }
    
    // Otherwise, submit KYC data - but first check for duplicates
    var sheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
    
    // Check if Aadhaar number already exists before saving (inline check)
    var exists = false;
    var foundIn = [];
    
    // Normalize the Aadhaar number for comparison (remove spaces, convert to string)
    var searchAadhaar = String(data.aadhaarNumber).trim().replace(/\s+/g, '');
    
    // Check 1: Current sheet
    try {
      var currentLastRow = sheet.getLastRow();
      if (currentLastRow >= 2) {
        var currentAadhaarRange = sheet.getRange(2, CURRENT_SHEET_AADHAAR_COLUMN_INDEX, currentLastRow - 1, 1);
        var currentAadhaarValues = currentAadhaarRange.getValues();
        for (var i = 0; i < currentAadhaarValues.length; i++) {
          // Convert to string and normalize for comparison
          var cellValue = currentAadhaarValues[i][0];
          if (cellValue != null && cellValue !== '') {
            var cellAadhaar = String(cellValue).trim().replace(/\s+/g, '');
            if (cellAadhaar === searchAadhaar) {
              exists = true;
              foundIn.push('current sheet');
              break;
            }
          }
        }
      }
    } catch (currentError) {
      Logger.log('Error checking current sheet: ' + currentError.toString());
    }
    
    // Check 2: Existing Aadhaar sheet
    try {
      var existingSheet = SpreadsheetApp.openById(EXISTING_AADHAAR_SHEET_ID).getActiveSheet();
      var existingLastRow = existingSheet.getLastRow();
      if (existingLastRow >= 2) {
        var existingAadhaarRange = existingSheet.getRange(2, EXISTING_AADHAAR_COLUMN_INDEX, existingLastRow - 1, 1);
        var existingAadhaarValues = existingAadhaarRange.getValues();
        for (var j = 0; j < existingAadhaarValues.length; j++) {
          // Convert to string and normalize for comparison
          var cellValue = existingAadhaarValues[j][0];
          if (cellValue != null && cellValue !== '') {
            var cellAadhaar = String(cellValue).trim().replace(/\s+/g, '');
            if (cellAadhaar === searchAadhaar) {
              exists = true;
              foundIn.push('existing sheet');
              break;
            }
          }
        }
      }
    } catch (existingError) {
      Logger.log('Error checking existing sheet: ' + existingError.toString());
    }
    
    // If duplicate found, return error
    if (exists) {
      var message = '';
      if (foundIn.length === 2) {
        message = 'This Aadhaar number is already registered in both sheets';
      } else if (foundIn.includes('current sheet')) {
        message = 'This Aadhaar number is already registered in the current sheet';
      } else if (foundIn.includes('existing sheet')) {
        message = 'This Aadhaar number is already registered in the existing sheet';
      } else {
        message = 'This Aadhaar number is already registered';
      }
      
      return ContentService.createTextOutput(JSON.stringify({
        'status': 'error',
        'message': message
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    // No duplicate found - proceed with saving
    var row = [
      data.candidateName,
      data.aadhaarNumber,
      data.dateOfBirth,
      data.rationCardNumber,
      data.villageLocality,
      data.mobileNumber,
      data.nomineeName,
      data.nomineeDateOfBirth,
      data.nomineeAadhaarNumber,
      data.relationWithCandidate,
      data.submittedBy
    ];
    
    sheet.appendRow(row);
    
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'success',
      'message': 'Data saved successfully'
    })).setMimeType(ContentService.MimeType.JSON);
    
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'error',
      'message': error.toString()
    })).setMimeType(ContentService.MimeType.JSON);
  }
}

function checkAadhaarExists(aadhaarNumber) {
  try {
    var exists = false;
    var foundIn = [];
    
    // Normalize the Aadhaar number for comparison (remove spaces, convert to string)
    var searchAadhaar = String(aadhaarNumber).trim().replace(/\s+/g, '');
    
    // Check 1: Current sheet (where new KYC data is being submitted)
    try {
      var currentSheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
      var currentLastRow = currentSheet.getLastRow();
      
      if (currentLastRow >= 2) {
        var currentAadhaarRange = currentSheet.getRange(2, CURRENT_SHEET_AADHAAR_COLUMN_INDEX, currentLastRow - 1, 1);
        var currentAadhaarValues = currentAadhaarRange.getValues();
        
        for (var i = 0; i < currentAadhaarValues.length; i++) {
          // Convert to string and normalize for comparison
          var cellValue = currentAadhaarValues[i][0];
          if (cellValue != null && cellValue !== '') {
            var cellAadhaar = String(cellValue).trim().replace(/\s+/g, '');
            if (cellAadhaar === searchAadhaar) {
              exists = true;
              foundIn.push('current sheet');
              break;
            }
          }
        }
      }
    } catch (currentError) {
      // If there's an error checking current sheet, continue to check existing sheet
      Logger.log('Error checking current sheet: ' + currentError.toString());
    }
    
    // Check 2: Existing Aadhaar sheet
    try {
      var existingSheet = SpreadsheetApp.openById(EXISTING_AADHAAR_SHEET_ID).getActiveSheet();
      var existingLastRow = existingSheet.getLastRow();
      
      if (existingLastRow >= 2) {
        var existingAadhaarRange = existingSheet.getRange(2, EXISTING_AADHAAR_COLUMN_INDEX, existingLastRow - 1, 1);
        var existingAadhaarValues = existingAadhaarRange.getValues();
        
        for (var j = 0; j < existingAadhaarValues.length; j++) {
          // Convert to string and normalize for comparison
          var cellValue = existingAadhaarValues[j][0];
          if (cellValue != null && cellValue !== '') {
            var cellAadhaar = String(cellValue).trim().replace(/\s+/g, '');
            if (cellAadhaar === searchAadhaar) {
              exists = true;
              foundIn.push('existing sheet');
              break;
            }
          }
        }
      }
    } catch (existingError) {
      // If there's an error checking existing sheet, log it but don't fail
      Logger.log('Error checking existing sheet: ' + existingError.toString());
    }
    
    // Prepare response message
    var message = '';
    if (exists) {
      if (foundIn.length === 2) {
        message = 'This Aadhaar number is already registered in both sheets';
      } else if (foundIn.includes('current sheet')) {
        message = 'This Aadhaar number is already registered in the current sheet';
      } else if (foundIn.includes('existing sheet')) {
        message = 'This Aadhaar number is already registered in the existing sheet';
      }
    } else {
      message = 'Aadhaar number is available';
    }
    
    return ContentService.createTextOutput(JSON.stringify({
      'exists': exists,
      'message': message
    })).setMimeType(ContentService.MimeType.JSON);
    
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      'exists': false,
      'message': 'Error checking Aadhaar: ' + error.toString()
    })).setMimeType(ContentService.MimeType.JSON);
  }
}

// Email validation function
function validateEmail(email) {
  try {
    // Normalize email (lowercase, trim)
    var searchEmail = String(email).toLowerCase().trim();
    
    // Open the authorized emails sheet
    var authSheet = SpreadsheetApp.openById(AUTHORIZED_EMAILS_SHEET_ID).getActiveSheet();
    var lastRow = authSheet.getLastRow();
    
    if (lastRow < 1) {
      return ContentService.createTextOutput(JSON.stringify({
        'isAuthorized': false,
        'message': 'No authorized emails found. Please contact administrator.'
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    // Get all authorized emails from the specified column
    var emailRange = authSheet.getRange(1, AUTHORIZED_EMAILS_COLUMN_INDEX, lastRow, 1);
    var emailValues = emailRange.getValues();
    
    // Check if the email exists in the list
    var isAuthorized = false;
    for (var i = 0; i < emailValues.length; i++) {
      var cellEmail = String(emailValues[i][0]).toLowerCase().trim();
      if (cellEmail === searchEmail && cellEmail !== '') {
        isAuthorized = true;
        break;
      }
    }
    
    return ContentService.createTextOutput(JSON.stringify({
      'isAuthorized': isAuthorized,
      'message': isAuthorized ? 'Email authorized' : 'Email not authorized. Please contact administrator.'
    })).setMimeType(ContentService.MimeType.JSON);
    
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      'isAuthorized': false,
      'message': 'Error validating email: ' + error.toString()
    })).setMimeType(ContentService.MimeType.JSON);
  }
}

// Optional: Handle OPTIONS request for CORS preflight
function doOptions() {
  return ContentService.createTextOutput('')
    .setMimeType(ContentService.MimeType.JSON);
}
```

**Important Configuration Steps:**

1. **Set up Authorized Emails Sheet (NEW - Required for Login):**
   - Create a new Google Sheet (or use an existing one)
   - In Column A, list all authorized email addresses (one per row)
   - Example:
     ```
     Column A
     user1@example.com
     user2@example.com
     admin@example.com
     ```
   - Copy the Sheet ID from the URL (the long string between `/d/` and `/edit`)
   - Update `AUTHORIZED_EMAILS_SHEET_ID` in the script with your Sheet ID
   - Update `AUTHORIZED_EMAILS_COLUMN_INDEX` if your emails are in a different column

2. **Set the Existing Aadhaar Sheet ID:**
   - Open your existing Google Sheet that contains Aadhaar numbers
   - Copy the Sheet ID from the URL (the long string between `/d/` and `/edit`)
   - Replace the value in `EXISTING_AADHAAR_SHEET_ID` with your Sheet ID
   - Example: If your URL is `https://docs.google.com/spreadsheets/d/1ABC123XYZ/edit`, then `1ABC123XYZ` is your Sheet ID

2. **Set the Aadhaar Column Indexes:**
   - **Existing Sheet Column:** Determine which column contains the Aadhaar numbers in your existing sheet
     - Column A = 1, Column B = 2, Column C = 3, Column D = 4, etc.
     - Update `EXISTING_AADHAAR_COLUMN_INDEX` accordingly
     - Default is set to 4 (Column D)
   
   - **Current Sheet Column:** The column in the current sheet where Aadhaar numbers are stored
     - Based on the row structure: Candidate Name (A=1), Aadhaar Number (B=2), etc.
     - Update `CURRENT_SHEET_AADHAAR_COLUMN_INDEX` if your structure is different
     - Default is set to 2 (Column B)

3. **How It Works:**
   - The script checks **both sheets** when validating an Aadhaar number
   - If found in either sheet, it will show that the Aadhaar number is already registered
   - The message will indicate which sheet(s) contain the Aadhaar number

4. Click **Save** (or press Ctrl+S / Cmd+S)
5. Name your project (e.g., "Ujjawala KYC Handler")

## Step 3: Deploy as Web App

1. Click **Deploy** → **New deployment**
2. Click the gear icon (⚙️) next to "Select type" and choose **Web app**
3. Set the following:
   - **Description**: "Ujjawala KYC Data Handler"
   - **Execute as**: "Me"
   - **Who has access**: **"Anyone"** ⚠️ **IMPORTANT: This must be set to "Anyone" to avoid 401 errors**
4. Click **Deploy**
5. **Copy the Web App URL** that appears (it will look like: `https://script.google.com/macros/s/.../exec`)
6. Click **Done**

⚠️ **IMPORTANT FOR 401 ERRORS:**
- If you get a 401 error, make sure "Who has access" is set to **"Anyone"** (not "Anyone with Google account")
- After changing permissions, you must create a **NEW deployment** (don't just update the existing one)
- Delete the old deployment and create a new one with "Anyone" access

## Step 4: Update the App

1. Open the file: `app/src/main/java/com/ujjawala3/ui/viewmodel/KycViewModel.kt`
2. Find the line: `scriptUrl = "YOUR_GOOGLE_APPS_SCRIPT_URL_HERE"`
3. Replace `YOUR_GOOGLE_APPS_SCRIPT_URL_HERE` with the Web App URL you copied in Step 3
4. Rebuild and run the app

## Step 5: Test

1. Fill out the KYC form in the app
2. Click Submit
3. Check your Google Sheet - the data should appear in a new row

## Troubleshooting

### Login Error: "Invalid response format" or "Email not authorized"

If you're getting these errors during login, check the following:

1. **Verify Google Apps Script is Updated:**
   - Make sure your Google Apps Script has the `validateEmail` function
   - Check that the `doPost` function checks for `data.action === 'validateEmail'` first
   - The script should return `{isAuthorized: true/false, message: "..."}` format

2. **Check Authorized Emails Sheet:**
   - Verify the `AUTHORIZED_EMAILS_SHEET_ID` is correct in your script
   - Make sure the sheet has email addresses in Column A
   - Check that the emails are in lowercase (the script normalizes them)

3. **Test the Script Manually:**
   - In Google Apps Script editor, create a test function:
   ```javascript
   function testEmailValidation() {
     var testData = {
       action: 'validateEmail',
       email: 'your-test-email@example.com'
     };
     var mockEvent = {
       postData: {
         contents: JSON.stringify(testData)
       }
     };
     var result = doPost(mockEvent);
     Logger.log(result.getContent());
   }
   ```
   - Run this function and check the logs (View → Logs)
   - The output should be: `{"isAuthorized":true/false,"message":"..."}`

4. **Check Script Permissions:**
   - Make sure the script has permission to access your authorized emails sheet
   - When you first run it, you'll be asked to authorize it

5. **Verify Deployment:**
   - Make sure you've deployed the script as a Web App
   - Copy the deployment URL (ends with `/exec`)
   - Update the URL in both `LoginViewModel.kt` and `KycViewModel.kt`

### 401 Unauthorized Error (Most Common)

If you're getting a **401 error**, follow these steps:

1. **Check Deployment Settings:**
   - Go to your Google Apps Script project
   - Click **Deploy** → **Manage deployments**
   - Click the edit icon (pencil) on your deployment
   - Make sure **"Who has access"** is set to **"Anyone"** (NOT "Anyone with Google account")
   - If it's not set to "Anyone", you need to create a NEW deployment:
     - Delete the old deployment
     - Create a new deployment with "Anyone" access
     - Copy the new URL

2. **Verify Script Permissions:**
   - The script needs permission to access your Google Sheet
   - When you first run it, you'll be asked to authorize it
   - Make sure you click "Allow" when prompted

3. **Check the Script URL:**
   - Make sure you're using the URL that ends with `/exec` (not `/dev`)
   - The URL should look like: `https://script.google.com/macros/s/.../exec`

4. **Test the Script:**
   - You can test the script directly in the Apps Script editor
   - Run the `doPost` function manually to check for errors

### Other Errors

- **"Network error"**: Check your internet connection
- **"Error: 405"**: Make sure the Web App is deployed and the URL is correct
- **"Error: 404"**: The script URL is incorrect or the deployment was deleted
- **Data not appearing**: Check the Apps Script execution log (View → Executions) for errors

## Security Note

For production use, consider:
- Restricting access to specific users
- Adding authentication
- Using a service account instead of a web app
- Implementing rate limiting

