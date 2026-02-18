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
   - Submitted By
   - Aadhaar Type (NEW - Column L)

## Step 2: Create Google Apps Script

1. In your Google Sheet, go to **Extensions** → **Apps Script**
2. Delete any existing code
3. Paste the following code:

```javascript
// Configuration: Set the ID of your existing Aadhaar sheet
// You can find this in the sheet URL: https://docs.google.com/spreadsheets/d/SHEET_ID_HERE/edit
var EXISTING_AADHAAR_SHEET_ID = '1xd85s8Zx29nFUf59Jd47hOCKlNmgH4pQpJFtyMoQd60';
// Set the name of the specific sheet tab to check (check the tab name at the bottom of the sheet)
// If null, will use the first sheet
var EXISTING_AADHAAR_SHEET_NAME = null; // e.g., 'Sheet1', 'Data', etc. - Update this with your actual sheet tab name
var EXISTING_AADHAAR_COLUMN_INDEX = 4; // Column D in the existing sheet

// Configuration for current sheet (where new KYC data is submitted and fetched for history)
// IMPORTANT: Set the Sheet ID where KYC data is saved and fetched for history
// You can find this in the sheet URL: https://docs.google.com/spreadsheets/d/SHEET_ID_HERE/edit
var KYC_DATA_SHEET_ID = '1SIlsbjTz1kV9CdtkhpszpPLyA_QGDVId2zz7tctlYAs';
var CURRENT_SHEET_AADHAAR_COLUMN_INDEX = 2; // Column B in the current sheet (based on row structure)
// IMPORTANT: Set the name of the sheet tab where KYC data is saved/fetched
// Check the tab name at the bottom of your Google Sheet and update this value
var KYC_DATA_SHEET_NAME = 'Sheet1'; // e.g., 'Sheet1', 'KYC Data', etc. - If null, uses first sheet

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
    
    // Check if this is a get Aadhaar data request (for autofill)
    if (data.action === 'getAadhaarData' && data.aadhaarNumber) {
      return getAadhaarData(data.aadhaarNumber);
    }
    
    // Check if this is a records fetch request
    if (data.action === 'getKycData') {
      return getKycData(data.userEmail);
    }
    
    // Check if this is an update KYC request (for editing existing records)
    if (data.action === 'updateKyc' && data.rowIndex) {
      return updateKycData(data);
    }
    
    // Check if this is a delete KYC request
    if (data.action === 'deleteKyc' && data.rowIndex) {
      return deleteKycData(data.rowIndex);
    }
    
    // Otherwise, submit KYC data
    // Note: We allow duplicates in the current sheet, but check existing sheet for Aadhaar type
    var spreadsheet = SpreadsheetApp.openById(KYC_DATA_SHEET_ID);
    var sheet = KYC_DATA_SHEET_NAME 
      ? spreadsheet.getSheetByName(KYC_DATA_SHEET_NAME) 
      : spreadsheet.getSheets()[0];
    
    if (!sheet) {
      sheet = spreadsheet.getSheets()[0]; // Fallback to first sheet
    }
    
    // Proceed with saving (no duplicate check - allowing multiple entries in current sheet)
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
      data.submittedBy,
      data.aadhaarType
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
    
    // Normalize the Aadhaar number for comparison (remove spaces, convert to string)
    var searchAadhaar = String(aadhaarNumber).trim().replace(/\s+/g, '');
    
    // Check only the existing Aadhaar sheet (not the current submission sheet)
    // This checks ONLY the specified sheet tab in the existing Aadhaar spreadsheet
    try {
      var existingSpreadsheet = SpreadsheetApp.openById(EXISTING_AADHAAR_SHEET_ID);
      // Get the specific sheet tab by name if configured, otherwise use first sheet
      var existingSheet = null;
      if (EXISTING_AADHAAR_SHEET_NAME) {
        existingSheet = existingSpreadsheet.getSheetByName(EXISTING_AADHAAR_SHEET_NAME);
        if (!existingSheet) {
          Logger.log('Sheet with name "' + EXISTING_AADHAAR_SHEET_NAME + '" not found. Using first sheet.');
          existingSheet = existingSpreadsheet.getSheets()[0];
        }
      } else {
        // Use first sheet if name not specified
        existingSheet = existingSpreadsheet.getSheets()[0];
      }
      
      if (!existingSheet) {
        throw new Error('Could not access existing Aadhaar sheet');
      }
      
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
    var message = exists 
      ? 'This Aadhaar number exists in the existing sheet' 
      : 'Aadhaar number is new (not found in existing sheet)';
    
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
    var searchEmail = String(email).toLowerCase().trim();
    var authSheet = SpreadsheetApp.openById(AUTHORIZED_EMAILS_SHEET_ID).getActiveSheet();
    var values = authSheet.getRange(1, AUTHORIZED_EMAILS_COLUMN_INDEX, authSheet.getLastRow(), 1).getValues();
    var isAuthorized = values.some(row => String(row[0]).toLowerCase().trim() === searchEmail);
    
    return ContentService.createTextOutput(JSON.stringify({
      'isAuthorized': isAuthorized,
      'message': isAuthorized ? 'Email authorized' : 'Email not authorized'
    })).setMimeType(ContentService.MimeType.JSON);
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({'isAuthorized': false, 'message': error.toString()})).setMimeType(ContentService.MimeType.JSON);
  }
}

// Fetch KYC records (optionally filtered by user email)
function getKycData(userEmail) {
  try {
    var spreadsheet = SpreadsheetApp.openById(KYC_DATA_SHEET_ID);
    // Use specific sheet by name if configured, otherwise use first sheet
    // This ensures we always get the correct sheet, not just the "active" one
    var sheet = KYC_DATA_SHEET_NAME 
      ? spreadsheet.getSheetByName(KYC_DATA_SHEET_NAME) 
      : spreadsheet.getSheets()[0];
    
    if (!sheet) {
      sheet = spreadsheet.getSheets()[0]; // Fallback to first sheet
    }
    
    var data = sheet.getDataRange().getValues();
    var records = [];
    
    // Normalize user email for comparison (if provided)
    var filterEmail = userEmail ? String(userEmail).toLowerCase().trim() : null;
    
    // Skip header row (i starts at 1, but row index in sheet is i+1 since sheets are 1-indexed)
    for (var i = 1; i < data.length; i++) {
      var row = data[i];
      // Only add records that have at least a candidate name (to skip empty rows)
      if (row[0] && String(row[0]).trim() !== '') {
        // Get the submittedBy value (Column K, index 10)
        var submittedBy = String(row[10] || '').toLowerCase().trim();
        
        // If userEmail filter is provided, only include records submitted by that user
        if (filterEmail && submittedBy !== filterEmail) {
          continue; // Skip records not submitted by this user
        }
        
        records.push({
          rowIndex: i + 1,  // Actual row number in the sheet (1-indexed, so row 2 is first data row)
          candidateName: String(row[0] || ''),
          aadhaarNumber: String(row[1] || ''),
          dateOfBirth: String(row[2] || ''),
          rationCardNumber: String(row[3] || ''),
          villageLocality: String(row[4] || ''),
          mobileNumber: String(row[5] || ''),
          nomineeName: String(row[6] || ''),
          nomineeDateOfBirth: String(row[7] || ''),
          nomineeAadhaarNumber: String(row[8] || ''),
          relationWithCandidate: String(row[9] || ''),
          submittedBy: String(row[10] || ''),
          aadhaarType: String(row[11] || ''),
          relationshipId: String(row[12] || ''),
          skycFlag: String(row[13] || ''),
          number: String(row[14] || ''),
          svFlag: String(row[15] || ''),
          installation: String(row[16] || ''),
          remarks: String(row[17] || '')
        });
      }
    }
    
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'success',
      'records': records
    })).setMimeType(ContentService.MimeType.JSON);
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'error',
      'message': error.toString()
    })).setMimeType(ContentService.MimeType.JSON);
  }
}

// Fetch data for a specific Aadhaar number (for autofill feature)
function getAadhaarData(aadhaarNumber) {
  try {
    var searchAadhaar = String(aadhaarNumber).trim().replace(/\s+/g, '');
    var existingSpreadsheet = SpreadsheetApp.openById(EXISTING_AADHAAR_SHEET_ID);
    
    // Get the specific sheet tab by name if configured, otherwise use first sheet
    var existingSheet = null;
    if (EXISTING_AADHAAR_SHEET_NAME) {
      existingSheet = existingSpreadsheet.getSheetByName(EXISTING_AADHAAR_SHEET_NAME);
      if (!existingSheet) {
        existingSheet = existingSpreadsheet.getSheets()[0];
      }
    } else {
      existingSheet = existingSpreadsheet.getSheets()[0];
    }
    
    if (!existingSheet) {
      return ContentService.createTextOutput(JSON.stringify({
        'status': 'error',
        'message': 'Could not access existing Aadhaar sheet'
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    var lastRow = existingSheet.getLastRow();
    if (lastRow < 2) {
      return ContentService.createTextOutput(JSON.stringify({
        'status': 'error',
        'message': 'No data found in existing sheet'
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    // Get all data from the sheet (assuming headers are in row 1)
    var dataRange = existingSheet.getRange(1, 1, lastRow, existingSheet.getLastColumn());
    var allData = dataRange.getValues();
    
    // Find the row with matching Aadhaar number
    // Assuming Aadhaar is in column D (index 3, since arrays are 0-indexed)
    var aadhaarColumnIndex = EXISTING_AADHAAR_COLUMN_INDEX - 1; // Convert to 0-based index
    
    for (var i = 1; i < allData.length; i++) { // Start from row 2 (skip header)
      var rowAadhaar = String(allData[i][aadhaarColumnIndex] || '').trim().replace(/\s+/g, '');
      if (rowAadhaar === searchAadhaar) {
        // Found the matching row - return all data
        // Column mapping based on actual sheet structure (ignoring Column A - Email):
        // Column A (0): Email - IGNORED
        // Column B (1): Candidate Mobile
        // Column C (2): Candidate Name
        // Column D (3): Candidate Aadhaar
        // Column E (4): Relationship (WO/DO format) - Guardian/Husband/Father name
        // Column F (5): Nominee Name
        // Column G (6): Address
        // Column H (7): Date of Birth
        var rowData = allData[i];
        
        // Format date if it exists (handle different date formats)
        var dateOfBirth = '';
        if (rowData[7]) {
          var dobValue = rowData[7];
          // If it's a Date object, format it as dd-mm-yyyy
          if (dobValue instanceof Date) {
            var day = String(dobValue.getDate()).padStart(2, '0');
            var month = String(dobValue.getMonth() + 1).padStart(2, '0');
            var year = dobValue.getFullYear();
            dateOfBirth = day + '-' + month + '-' + year;
          } else {
            // If it's already a string, validate and use it
            var dobString = String(dobValue).trim();
            // Check if it looks like a date (contains numbers and separators)
            // Accept formats like: dd-mm-yyyy, dd/mm/yyyy, yyyy-mm-dd, etc.
            if (dobString.match(/\d{1,2}[-\/]\d{1,2}[-\/]\d{2,4}/)) {
              // If it's in yyyy-mm-dd format, convert to dd-mm-yyyy
              if (dobString.match(/^\d{4}[-\/]\d{1,2}[-\/]\d{1,2}/)) {
                var parts = dobString.split(/[-\/]/);
                dateOfBirth = parts[2] + '-' + parts[1] + '-' + parts[0];
              } else {
                dateOfBirth = dobString;
              }
            } else {
              // If it doesn't look like a date, leave it empty to avoid wrong data
              dateOfBirth = '';
            }
          }
        }
        
        return ContentService.createTextOutput(JSON.stringify({
          'status': 'success',
          'data': {
            'candidateName': rowData[2] || '',           // Column C (index 2)
            'aadhaarNumber': rowData[aadhaarColumnIndex] || '', // Column D (index 3)
            'dateOfBirth': dateOfBirth,                  // Column H (index 7) - formatted
            'rationCardNumber': '',                       // Not in this sheet - leave empty
            'villageLocality': rowData[6] || '',         // Column G (index 6) - Address
            'mobileNumber': rowData[1] || '',            // Column B (index 1)
            'nomineeName': rowData[5] || '',            // Column F (index 5) - Nominee Name
            'nomineeDateOfBirth': '',                    // Not in this sheet - leave empty
            'nomineeAadhaarNumber': '',                  // Not in this sheet - leave empty
            'relationWithCandidate': rowData[4] || ''   // Column E (index 4) - Relationship
          }
        })).setMimeType(ContentService.MimeType.JSON);
      }
    }
    
    // Aadhaar not found
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'error',
      'message': 'Aadhaar number not found in existing sheet'
    })).setMimeType(ContentService.MimeType.JSON);
    
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'error',
      'message': 'Error fetching Aadhaar data: ' + error.toString()
    })).setMimeType(ContentService.MimeType.JSON);
  }
}

// Update existing KYC record (for edit functionality)
function updateKycData(data) {
  try {
    var spreadsheet = SpreadsheetApp.openById(KYC_DATA_SHEET_ID);
    var sheet = KYC_DATA_SHEET_NAME 
      ? spreadsheet.getSheetByName(KYC_DATA_SHEET_NAME) 
      : spreadsheet.getSheets()[0];
    
    if (!sheet) {
      sheet = spreadsheet.getSheets()[0]; // Fallback to first sheet
    }
    
    var rowIndex = parseInt(data.rowIndex);
    
    // Validate row index
    if (isNaN(rowIndex) || rowIndex < 2) {
      return ContentService.createTextOutput(JSON.stringify({
        'status': 'error',
        'message': 'Invalid row index'
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    // Check if row exists
    var lastRow = sheet.getLastRow();
    if (rowIndex > lastRow) {
      return ContentService.createTextOutput(JSON.stringify({
        'status': 'error',
        'message': 'Row not found'
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    // Update the row with new data
    var rowData = [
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
      data.submittedBy,
      data.aadhaarType
    ];
    
    // Update the row (columns A to L, which is 12 columns)
    sheet.getRange(rowIndex, 1, 1, 12).setValues([rowData]);
    
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'success',
      'message': 'Data updated successfully'
    })).setMimeType(ContentService.MimeType.JSON);
    
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'error',
      'message': 'Error updating data: ' + error.toString()
    })).setMimeType(ContentService.MimeType.JSON);
  }
}

// Delete KYC record (for delete functionality)
function deleteKycData(rowIndex) {
  try {
    var spreadsheet = SpreadsheetApp.openById(KYC_DATA_SHEET_ID);
    var sheet = KYC_DATA_SHEET_NAME 
      ? spreadsheet.getSheetByName(KYC_DATA_SHEET_NAME) 
      : spreadsheet.getSheets()[0];
    
    if (!sheet) {
      sheet = spreadsheet.getSheets()[0]; // Fallback to first sheet
    }
    
    var row = parseInt(rowIndex);
    
    // Validate row index
    if (isNaN(row) || row < 2) {
      return ContentService.createTextOutput(JSON.stringify({
        'status': 'error',
        'message': 'Invalid row index'
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    // Check if row exists
    var lastRow = sheet.getLastRow();
    if (row > lastRow) {
      return ContentService.createTextOutput(JSON.stringify({
        'status': 'error',
        'message': 'Row not found'
      })).setMimeType(ContentService.MimeType.JSON);
    }
    
    // Delete the row
    sheet.deleteRow(row);
    
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'success',
      'message': 'Record deleted successfully'
    })).setMimeType(ContentService.MimeType.JSON);
    
  } catch (error) {
    return ContentService.createTextOutput(JSON.stringify({
      'status': 'error',
      'message': 'Error deleting data: ' + error.toString()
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

2. **Set the Existing Aadhaar Sheet ID and Sheet Tab Name:**
   - Open your existing Google Sheet that contains Aadhaar numbers
   - Copy the Sheet ID from the URL (the long string between `/d/` and `/edit`)
   - Replace the value in `EXISTING_AADHAAR_SHEET_ID` with your Sheet ID
   - Example: If your URL is `https://docs.google.com/spreadsheets/d/1ABC123XYZ/edit`, then `1ABC123XYZ` is your Sheet ID
   - **IMPORTANT:** If your spreadsheet has multiple tabs, check the tab name at the bottom of the sheet (e.g., "Sheet1", "Data", "Aadhaar List")
   - Update `EXISTING_AADHAAR_SHEET_NAME` with the exact tab name (case-sensitive)
   - Example: `var EXISTING_AADHAAR_SHEET_NAME = 'Sheet1';`
   - If you leave it as `null`, it will use the first sheet in the spreadsheet

3. **Set the Aadhaar Column Indexes:**
   - **Existing Sheet Column:** Determine which column contains the Aadhaar numbers in your existing sheet
     - Column A = 1, Column B = 2, Column C = 3, Column D = 4, etc.
     - Update `EXISTING_AADHAAR_COLUMN_INDEX` accordingly
     - Default is set to 4 (Column D)
   
   - **Current Sheet Column:** The column in the current sheet where Aadhaar numbers are stored
     - Based on the row structure: Candidate Name (A=1), Aadhaar Number (B=2), etc.
     - Update `CURRENT_SHEET_AADHAAR_COLUMN_INDEX` if your structure is different
     - Default is set to 2 (Column B)

4. **Set the KYC Data Sheet Name (IMPORTANT for History feature):**
   - The `KYC_DATA_SHEET_NAME` variable controls which sheet tab is used for:
     - Saving new KYC submissions
     - Fetching records for the "Submission History" screen
   - Check the tab name at the bottom of your KYC spreadsheet (e.g., "Sheet1", "KYC Data")
   - Update `KYC_DATA_SHEET_NAME` with the exact tab name (case-sensitive)
   - Example: `var KYC_DATA_SHEET_NAME = 'Sheet1';`
   - If you leave it as `null`, it will use the first sheet in the spreadsheet

5. **How It Works:**
   - The script checks **ONLY the existing Aadhaar sheet** (the one specified by EXISTING_AADHAAR_SHEET_ID and EXISTING_AADHAAR_SHEET_NAME)
   - It does **NOT** check the current submission sheet (where new KYC data is being saved)
   - This allows multiple entries with the same Aadhaar in the current sheet
   - If found in the existing sheet, the Aadhaar type will be set to "Existing", otherwise "New"
   - **Autofill Feature:** When an existing Aadhaar is detected, the app automatically fetches and fills in all form fields from the existing sheet
   - **History Feature:** The app fetches all records from the KYC data sheet specified by `KYC_DATA_SHEET_NAME`
   - **Edit Feature:** Users can edit existing records from the Submission History screen. The edit button on each card loads the record into the form for editing.

6. **Configure Column Indices for Autofill (IMPORTANT):**
   - The `getAadhaarData` function is configured based on your actual sheet structure:
     - Column A (index 0): Email Address - **IGNORED**
     - Column B (index 1): Candidate Mobile → `mobileNumber`
     - Column C (index 2): Candidate Name → `candidateName`
     - Column D (index 3): Candidate Aadhaar → `aadhaarNumber` (matches EXISTING_AADHAAR_COLUMN_INDEX = 4)
     - Column E (index 4): Relationship (WO- Guardian...) → `relationWithCandidate`
     - Column F (index 5): Nominee Name → `nomineeName`
     - Column G (index 6): Address → `villageLocality`
     - Column H (index 7): Date of Birth → `dateOfBirth` (formatted as dd-mm-yyyy)
   - **Note:** Fields not present in your sheet (rationCardNumber, nomineeDateOfBirth, nomineeAadhaarNumber) will be left empty and can be filled manually
   - **Note:** Array indices are 0-based, so Column A = 0, Column B = 1, Column C = 2, etc.
   - **Date Formatting:** The script automatically handles Date objects and converts them to dd-mm-yyyy format. String dates are validated to ensure they look like dates before being used.

7. Click **Save** (or press Ctrl+S / Cmd+S)
8. Name your project (e.g., "Ujjawala KYC Handler")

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

