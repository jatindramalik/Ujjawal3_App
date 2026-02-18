package com.ujjawala3.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.ujjawala3.data.Constants
import com.ujjawala3.data.GoogleSheetsService
import com.ujjawala3.data.KycData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class RecordsState {
    object Loading : RecordsState()
    data class Success(val records: List<KycData>) : RecordsState()
    data class Error(val message: String) : RecordsState()
}

class RecordsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<RecordsState>(RecordsState.Loading)
    val uiState: StateFlow<RecordsState> = _uiState.asStateFlow()

    private val sheetsService = GoogleSheetsService(
        scriptUrl = Constants.GOOGLE_SCRIPT_URL
    )

    private var currentUserEmail: String? = null

    fun setUserEmail(email: String) {
        currentUserEmail = email
    }

    fun fetchRecords() {
        _uiState.value = RecordsState.Loading
        sheetsService.fetchKycData(userEmail = currentUserEmail) { records, error ->
            if (records != null) {
                _uiState.value = RecordsState.Success(records)
            } else {
                _uiState.value = RecordsState.Error(error ?: "Unknown error occurred")
            }
        }
    }

    fun deleteRecord(rowIndex: Int) {
        _uiState.value = RecordsState.Loading
        sheetsService.deleteKycData(
            rowIndex = rowIndex,
            onSuccess = { fetchRecords() },
            onError = { error -> _uiState.value = RecordsState.Error(error) }
        )
    }
}

