package com.ujjawala3.ui.viewmodel

import androidx.lifecycle.ViewModel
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
        scriptUrl = "https://script.google.com/macros/s/AKfycbx4Bz6n552aQ18K6mm5g1YkZMir3ULmZREbEi2ZM6Tp_uf_iTjHVdSWwON2CSSQGSh9/exec"
    )

    fun fetchRecords() {
        _uiState.value = RecordsState.Loading
        sheetsService.fetchKycData { records, error ->
            if (records != null) {
                _uiState.value = RecordsState.Success(records)
            } else {
                _uiState.value = RecordsState.Error(error ?: "Unknown error occurred")
            }
        }
    }
}

