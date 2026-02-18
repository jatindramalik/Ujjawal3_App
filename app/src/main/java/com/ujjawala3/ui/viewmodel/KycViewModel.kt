package com.ujjawala3.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ujjawala3.data.AadhaarCheckStatus
import com.ujjawala3.data.AadhaarScanResult
import com.ujjawala3.data.AadhaarScanTarget
import com.ujjawala3.data.Constants
import com.ujjawala3.data.GoogleSheetsService
import com.ujjawala3.data.KycData
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class KycViewModel : ViewModel() {
    private val _kycData = MutableStateFlow(KycData())
    val kycData: StateFlow<KycData> = _kycData.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _submitMessage = MutableStateFlow<String?>(null)
    val submitMessage: StateFlow<String?> = _submitMessage.asStateFlow()

    // Aadhaar validation state
    private val _aadhaarCheckStatus = MutableStateFlow<AadhaarCheckStatus?>(null)
    val aadhaarCheckStatus: StateFlow<AadhaarCheckStatus?> = _aadhaarCheckStatus.asStateFlow()

    private val _isCheckingAadhaar = MutableStateFlow(false)
    val isCheckingAadhaar: StateFlow<Boolean> = _isCheckingAadhaar.asStateFlow()

    // Date of Birth validation state
    private val _dobValidationError = MutableStateFlow<String?>(null)
    val dobValidationError: StateFlow<String?> = _dobValidationError.asStateFlow()

    // Edit mode state
    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()
    
    private var originalAadhaarNumber: String = "" // Store original Aadhaar for edit mode

    private var aadhaarCheckJob: Job? = null

    private val sheetsService = GoogleSheetsService(
        scriptUrl = Constants.GOOGLE_SCRIPT_URL
    )
    
    // Load record for editing
    fun loadRecordForEdit(record: KycData) {
        _isEditMode.value = true
        originalAadhaarNumber = record.aadhaarNumber
        _kycData.value = record
        _submitMessage.value = null
        _dobValidationError.value = null
        // Set Aadhaar status as existing since we're editing
        _aadhaarCheckStatus.value = AadhaarCheckStatus(
            exists = true,
            message = "Editing existing record"
        )
    }
    
    // Cancel edit mode
    fun cancelEdit() {
        _isEditMode.value = false
        originalAadhaarNumber = ""
        clearForm()
    }

    fun updateCandidateName(name: String) {
        // Only allow letters and spaces
        val filteredName = name.filter { it.isLetter() || it.isWhitespace() }
        _kycData.value = _kycData.value.copy(candidateName = filteredName)
    }

    fun updateAadhaarNumber(number: String) {
        _kycData.value = _kycData.value.copy(aadhaarNumber = number)
        
        // Cancel previous check
        aadhaarCheckJob?.cancel()
        
        // Clear any previous success messages when Aadhaar changes
        if (_submitMessage.value?.contains("successfully", ignoreCase = true) == true) {
            _submitMessage.value = null
        }
        
        // Reset status if number is incomplete
        if (number.length != 12 || !number.all { it.isDigit() }) {
            _aadhaarCheckStatus.value = null
            _isCheckingAadhaar.value = false
            _kycData.value = _kycData.value.copy(aadhaarType = "")
            return
        }

        // In edit mode, skip duplicate check if Aadhaar number hasn't changed
        if (_isEditMode.value && number == originalAadhaarNumber) {
            _aadhaarCheckStatus.value = AadhaarCheckStatus(
                exists = true,
                message = "Editing existing record"
            )
            return
        }

        // Debounce: Wait 500ms after user stops typing before checking
        _isCheckingAadhaar.value = true
        aadhaarCheckJob = viewModelScope.launch {
            delay(500)
            
            sheetsService.checkAadhaarNumber(number) { exists, message ->
                _isCheckingAadhaar.value = false
                _aadhaarCheckStatus.value = AadhaarCheckStatus(
                    exists = exists,
                    message = message ?: if (exists) {
                        "This Aadhaar number is already registered"
                    } else {
                        "Aadhaar number is available"
                    }
                )
                
                // Automatically set Aadhaar type based on validation result
                val aadhaarType = if (exists) "Existing" else "New"
                _kycData.value = _kycData.value.copy(aadhaarType = aadhaarType)
                
                // If Aadhaar exists and not in edit mode, fetch and autofill the data
                if (exists && !_isEditMode.value) {
                    fetchAndAutofillAadhaarData(number)
                }
            }
        }
    }

    private fun fetchAndAutofillAadhaarData(aadhaarNumber: String) {
        viewModelScope.launch {
            sheetsService.getAadhaarData(aadhaarNumber) { fetchedData, error ->
                if (fetchedData != null) {
                    // Autofill the form with fetched data
                    // Preserve the current Aadhaar number and type
                    _kycData.value = fetchedData.copy(
                        aadhaarNumber = aadhaarNumber,
                        aadhaarType = "Existing"
                    )
                    _submitMessage.value = "Form auto-filled with existing data"
                } else {
                    // Error fetching data, but don't show error to user
                    // They can still manually fill the form
                    Log.d("KycViewModel", "Could not autofill: $error")
                }
            }
        }
    }

    fun updateAadhaarType(type: String) {
        _kycData.value = _kycData.value.copy(aadhaarType = type)
    }

    fun updateDateOfBirth(dob: String) {
        _kycData.value = _kycData.value.copy(dateOfBirth = dob)
        
        // Real-time validation
        if (dob.isBlank()) {
            _dobValidationError.value = null
        } else if (!isValidDateFormat(dob)) {
            _dobValidationError.value = "Date must be in dd-mm-yyyy format"
        } else if (!isAtLeast18YearsOld(dob)) {
            _dobValidationError.value = "Candidate must be at least 18 years old (as of 26-10-2023)"
        } else {
            _dobValidationError.value = null
        }
    }

    fun updateRationCardNumber(number: String) {
        // Only allow digits and limit to 11 characters
        val filteredNumber = number.filter { it.isDigit() }.take(11)
        _kycData.value = _kycData.value.copy(rationCardNumber = filteredNumber)
    }

    fun updateVillageLocality(village: String) {
        // Only allow letters and spaces
        val filteredVillage = village.filter { it.isLetter() || it.isWhitespace() }
        _kycData.value = _kycData.value.copy(villageLocality = filteredVillage)
    }

    fun updateMobileNumber(number: String) {
        // Only allow digits and limit to 10 characters
        val filteredNumber = number.filter { it.isDigit() }.take(10)
        _kycData.value = _kycData.value.copy(mobileNumber = filteredNumber)
    }

    fun updateNomineeName(name: String) {
        // Only allow letters and spaces
        val filteredName = name.filter { it.isLetter() || it.isWhitespace() }
        _kycData.value = _kycData.value.copy(nomineeName = filteredName)
    }

    fun updateNomineeDateOfBirth(dob: String) {
        _kycData.value = _kycData.value.copy(nomineeDateOfBirth = dob)
    }

    fun updateNomineeAadhaarNumber(number: String) {
        _kycData.value = _kycData.value.copy(nomineeAadhaarNumber = number)
    }

    fun updateRelationWithCandidate(relation: String) {
        _kycData.value = _kycData.value.copy(relationWithCandidate = relation)
    }

    fun validateForm(): String? {
        val data = _kycData.value
        
        if (data.candidateName.isBlank()) return "Candidate Name is required"
        if (data.aadhaarNumber.length != 12 || !data.aadhaarNumber.all { it.isDigit() }) {
            return "Aadhaar Number must be 12 digits"
        }
        
        // Check if Aadhaar validation is still in progress
        if (_isCheckingAadhaar.value) {
            return "Please wait, Aadhaar number is being validated..."
        }
        
        // Note: We allow submission for existing Aadhaar (will be marked as "Existing")
        // Server-side validation will prevent duplicates in the current sheet
        
        if (data.dateOfBirth.isBlank()) return "Date of Birth is required"
        if (!isValidDateFormat(data.dateOfBirth)) {
            return "Date of Birth must be in dd-mm-yyyy format"
        }
        if (!isAtLeast18YearsOld(data.dateOfBirth)) {
            return "Candidate must be at least 18 years old (as of 26-10-2023)"
        }
        if (data.rationCardNumber.isNotBlank() && (data.rationCardNumber.length != 11 || !data.rationCardNumber.all { it.isDigit() })) {
            return "Ration Card Number must be 11 digits"
        }
        if (data.villageLocality.isBlank()) return "Village/Locality is required"
        if (data.mobileNumber.length != 10 || !data.mobileNumber.all { it.isDigit() }) {
            return "Mobile Number must be 10 digits"
        }
        if (data.nomineeName.isBlank()) return "Nominee Name is required"
        if (data.nomineeDateOfBirth.isBlank()) return "Nominee Date of Birth is required"
        if (!isValidDateFormat(data.nomineeDateOfBirth)) {
            return "Nominee Date of Birth must be in dd-mm-yyyy format"
        }
        if (data.nomineeAadhaarNumber.length != 12 || !data.nomineeAadhaarNumber.all { it.isDigit() }) {
            return "Nominee Aadhaar Number must be 12 digits"
        }
        if (data.relationWithCandidate.isBlank()) return "Relation with Candidate is required"
        
        return null
    }
    
    private fun isValidDateFormat(date: String): Boolean {
        return try {
            val parts = date.split("-")
            if (parts.size != 3) return false
            val day = parts[0].toInt()
            val month = parts[1].toInt()
            val year = parts[2].toInt()
            day in 1..31 && month in 1..12 && year > 1900 && year < 2100
        } catch (e: Exception) {
            false
        }
    }
    
    // Check if candidate is at least 18 years old as of 26-10-2023
    private fun isAtLeast18YearsOld(dateOfBirth: String): Boolean {
        return try {
            val parts = dateOfBirth.split("-")
            if (parts.size != 3) return false
            val day = parts[0].toInt()
            val month = parts[1].toInt()
            val year = parts[2].toInt()
            
            // Reference date: 26-10-2023
            val refDay = 26
            val refMonth = 10
            val refYear = 2023
            
            // Calculate age
            var age = refYear - year
            
            // Adjust if birthday hasn't occurred yet in the reference year
            if (month > refMonth || (month == refMonth && day > refDay)) {
                age--
            }
            
            age >= 18
        } catch (e: Exception) {
            false
        }
    }

    fun submitForm(submittedBy: String) {
        val error = validateForm()
        if (error != null) {
            _submitMessage.value = error
            return
        }

        // Force a final Aadhaar check before submission if status is null or unclear
        val data = _kycData.value
        if (data.aadhaarNumber.length == 12 && data.aadhaarNumber.all { it.isDigit() }) {
            val currentStatus = _aadhaarCheckStatus.value
            if (currentStatus == null || _isCheckingAadhaar.value) {
                // Re-check if status is not available or still checking
                _isSubmitting.value = true
                _submitMessage.value = "Validating Aadhaar number before submission..."
                
                viewModelScope.launch {
                    sheetsService.checkAadhaarNumber(data.aadhaarNumber) { exists, message ->
                        // Set Aadhaar type based on validation result
                        val aadhaarType = if (exists) "Existing" else "New"
                        _kycData.value = _kycData.value.copy(aadhaarType = aadhaarType)
                        _aadhaarCheckStatus.value = AadhaarCheckStatus(
                            exists = exists,
                            message = message ?: if (exists) {
                                "This Aadhaar number is already registered"
                            } else {
                                "Aadhaar number is available"
                            }
                        )
                        // Proceed with submission regardless of existence
                        // Server-side validation will prevent duplicates in current sheet
                        proceedWithSubmission(submittedBy)
                    }
                }
                return
            } else {
                // Ensure Aadhaar type is set based on current status
                if (currentStatus != null) {
                    val aadhaarType = if (currentStatus.exists) "Existing" else "New"
                    _kycData.value = _kycData.value.copy(aadhaarType = aadhaarType)
                } else {
                    // Default to "New" if status is unknown
                    _kycData.value = _kycData.value.copy(aadhaarType = "New")
                }
            }
        }

        proceedWithSubmission(submittedBy)
    }
    
    private fun proceedWithSubmission(submittedBy: String) {
        _isSubmitting.value = true
        _submitMessage.value = null

        viewModelScope.launch {
            if (_isEditMode.value) {
                // Update existing record
                sheetsService.updateKycData(
                    kycData = _kycData.value,
                    submittedBy = submittedBy,
                    onSuccess = {
                        _isSubmitting.value = false
                        _submitMessage.value = "KYC data updated successfully!"
                        // Reset form and edit mode after successful update
                        _isEditMode.value = false
                        originalAadhaarNumber = ""
                        _kycData.value = KycData()
                        _aadhaarCheckStatus.value = null
                    },
                    onError = { errorMessage ->
                        _isSubmitting.value = false
                        _submitMessage.value = "Error: $errorMessage"
                    }
                )
            } else {
                // Submit new record
                sheetsService.submitKycData(
                    kycData = _kycData.value,
                    submittedBy = submittedBy,
                    onSuccess = {
                        _isSubmitting.value = false
                        _submitMessage.value = "KYC data submitted successfully!"
                        // Reset form after successful submission
                        _kycData.value = KycData()
                        _aadhaarCheckStatus.value = null
                    },
                    onError = { errorMessage ->
                        _isSubmitting.value = false
                        _submitMessage.value = "Error: $errorMessage"
                    }
                )
            }
        }
    }

    fun clearMessage() {
        _submitMessage.value = null
    }

    fun clearForm() {
        aadhaarCheckJob?.cancel()
        _kycData.value = KycData()
        _submitMessage.value = null
        _aadhaarCheckStatus.value = null
        _isCheckingAadhaar.value = false
        _dobValidationError.value = null
        _isEditMode.value = false
        originalAadhaarNumber = ""
    }
    
    // ========== Aadhaar Scan Integration ==========
    
    /**
     * Handle scan result for candidate Aadhaar
     */
    fun updateCandidateFromAadhaarScan(scanResult: AadhaarScanResult) {
        Log.d("KycViewModel", "Processing candidate scan result: aadhaar=${scanResult.aadhaarNumber}, qrData=${scanResult.qrData}")
        
        // First update QR data fields if available
        scanResult.qrData?.let { qr ->
            val currentData = _kycData.value
            _kycData.value = currentData.copy(
                candidateName = qr.name.ifBlank { currentData.candidateName },
                dateOfBirth = qr.getFormattedDob().ifBlank { currentData.dateOfBirth },
                villageLocality = qr.getFullAddress().ifBlank { currentData.villageLocality }
            )
            Log.d("KycViewModel", "Updated from QR: name=${qr.name}, dob=${qr.getFormattedDob()}, address=${qr.getFullAddress()}")
            
            // Validate DOB if we got one from QR
            if (qr.getFormattedDob().isNotBlank()) {
                updateDateOfBirth(qr.getFormattedDob())
            }
        }
        
        // Then update Aadhaar number (this triggers duplicate check and may update the state again)
        if (scanResult.aadhaarNumber.isNotBlank()) {
            Log.d("KycViewModel", "Updating Aadhaar number: ${scanResult.aadhaarNumber}")
            updateAadhaarNumber(scanResult.aadhaarNumber)
        }
        
        _submitMessage.value = if (scanResult.qrData != null) {
            "Candidate details auto-filled from Aadhaar scan"
        } else if (scanResult.aadhaarNumber.isNotBlank()) {
            "Candidate Aadhaar number captured"
        } else {
            "No data extracted from scan"
        }
    }
    
    /**
     * Handle scan result for nominee Aadhaar
     */
    fun updateNomineeFromAadhaarScan(scanResult: AadhaarScanResult) {
        Log.d("KycViewModel", "Processing nominee scan result: aadhaar=${scanResult.aadhaarNumber}, qrData=${scanResult.qrData}")
        
        val currentData = _kycData.value
        
        // Build updated data with all fields
        var updatedData = currentData.copy(
            nomineeAadhaarNumber = scanResult.aadhaarNumber.ifBlank { currentData.nomineeAadhaarNumber }
        )
        
        // Update other nominee fields from QR data if available
        scanResult.qrData?.let { qr ->
            updatedData = updatedData.copy(
                nomineeName = qr.name.ifBlank { currentData.nomineeName },
                nomineeDateOfBirth = qr.getFormattedDob().ifBlank { currentData.nomineeDateOfBirth },
                // Try to auto-detect relation from QR's careOf field
                relationWithCandidate = qr.getRelationType() ?: currentData.relationWithCandidate
            )
            Log.d("KycViewModel", "Updated nominee from QR: name=${qr.name}, dob=${qr.getFormattedDob()}, relation=${qr.getRelationType()}")
        }
        
        _kycData.value = updatedData
        Log.d("KycViewModel", "Final nominee data: name=${updatedData.nomineeName}, aadhaar=${updatedData.nomineeAadhaarNumber}")
        
        _submitMessage.value = if (scanResult.qrData != null) {
            "Nominee details auto-filled from Aadhaar scan"
        } else if (scanResult.aadhaarNumber.isNotBlank()) {
            "Nominee Aadhaar number captured"
        } else {
            "No data extracted from scan"
        }
    }
    
    /**
     * Process scan result based on target
     */
    fun processScanResult(scanTarget: AadhaarScanTarget, scanResult: AadhaarScanResult) {
        when (scanTarget) {
            AadhaarScanTarget.CANDIDATE -> updateCandidateFromAadhaarScan(scanResult)
            AadhaarScanTarget.NOMINEE -> updateNomineeFromAadhaarScan(scanResult)
        }
    }
}

