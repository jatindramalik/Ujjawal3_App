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

enum class SearchType {
    NAME, AADHAAR
}

class RecordsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<RecordsState>(RecordsState.Loading)
    val uiState: StateFlow<RecordsState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchType = MutableStateFlow(SearchType.NAME)
    val searchType: StateFlow<SearchType> = _searchType.asStateFlow()

    private var allRecords: List<KycData> = emptyList()

    private val sheetsService = GoogleSheetsService(
        scriptUrl = Constants.GOOGLE_SCRIPT_URL
    )

    private var currentUserEmail: String? = null

    fun setUserEmail(email: String) {
        currentUserEmail = email
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        filterRecords()
    }

    fun updateSearchType(type: SearchType) {
        _searchType.value = type
        filterRecords()
    }

    private fun filterRecords() {
        val query = _searchQuery.value.trim().lowercase()
        if (query.isEmpty()) {
            _uiState.value = RecordsState.Success(allRecords)
            return
        }

        val filtered = allRecords.filter { record ->
            when (_searchType.value) {
                SearchType.NAME -> record.candidateName.lowercase().contains(query)
                SearchType.AADHAAR -> record.aadhaarNumber.contains(query)
            }
        }
        _uiState.value = RecordsState.Success(filtered)
    }

    fun fetchRecords() {
        _uiState.value = RecordsState.Loading
        sheetsService.fetchKycData(userEmail = currentUserEmail) { records, error ->
            if (records != null) {
                allRecords = records
                filterRecords()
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

