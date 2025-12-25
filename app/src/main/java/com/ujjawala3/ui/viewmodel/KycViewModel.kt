package com.ujjawala3.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ujjawala3.data.AadhaarCheckStatus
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

    private var aadhaarCheckJob: Job? = null

    // TODO: Replace with your Google Apps Script URL
    private val sheetsService = GoogleSheetsService(
        scriptUrl = "https://script.google.com/macros/s/AKfycbx4Bz6n552aQ18K6mm5g1YkZMir3ULmZREbEi2ZM6Tp_uf_iTjHVdSWwON2CSSQGSh9/exec"
    )

    fun updateCandidateName(name: String) {
        _kycData.value = _kycData.value.copy(candidateName = name)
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
            }
        }
    }

    fun updateDateOfBirth(dob: String) {
        _kycData.value = _kycData.value.copy(dateOfBirth = dob)
    }

    fun updateRationCardNumber(number: String) {
        _kycData.value = _kycData.value.copy(rationCardNumber = number)
    }

    fun updateVillageLocality(village: String) {
        _kycData.value = _kycData.value.copy(villageLocality = village)
    }

    fun updateMobileNumber(number: String) {
        _kycData.value = _kycData.value.copy(mobileNumber = number)
    }

    fun updateNomineeName(name: String) {
        _kycData.value = _kycData.value.copy(nomineeName = name)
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
        
        // Check if Aadhaar number already exists (duplicate)
        val aadhaarStatus = _aadhaarCheckStatus.value
        if (aadhaarStatus != null && aadhaarStatus.exists) {
            return aadhaarStatus.message ?: "This Aadhaar number is already registered. Cannot submit duplicate entry."
        }
        
        if (data.dateOfBirth.isBlank()) return "Date of Birth is required"
        if (!isValidDateFormat(data.dateOfBirth)) {
            return "Date of Birth must be in dd-mm-yyyy format"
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
                        if (exists) {
                            _isSubmitting.value = false
                            _aadhaarCheckStatus.value = AadhaarCheckStatus(
                                exists = true,
                                message = message ?: "This Aadhaar number is already registered"
                            )
                            _submitMessage.value = message ?: "This Aadhaar number is already registered. Cannot submit duplicate entry."
                        } else {
                            proceedWithSubmission(submittedBy)
                        }
                    }
                }
                return
            } else if (currentStatus.exists) {
                _submitMessage.value = currentStatus.message ?: "This Aadhaar number is already registered. Cannot submit duplicate entry."
                return
            }
        }

        proceedWithSubmission(submittedBy)
    }
    
    private fun proceedWithSubmission(submittedBy: String) {
        _isSubmitting.value = true
        _submitMessage.value = null

        viewModelScope.launch {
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

    fun clearMessage() {
        _submitMessage.value = null
    }

    fun clearForm() {
        aadhaarCheckJob?.cancel()
        _kycData.value = KycData()
        _submitMessage.value = null
        _aadhaarCheckStatus.value = null
        _isCheckingAadhaar.value = false
    }
}

