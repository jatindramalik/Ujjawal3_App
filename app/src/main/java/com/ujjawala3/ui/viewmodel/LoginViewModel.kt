package com.ujjawala3.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ujjawala3.data.GoogleSheetsService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

class LoginViewModel : ViewModel() {
    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // TODO: Replace with your Google Apps Script URL (should match KycViewModel)
    private val sheetsService = GoogleSheetsService(
        scriptUrl = "https://script.google.com/macros/s/AKfycbx4Bz6n552aQ18K6mm5g1YkZMir3ULmZREbEi2ZM6Tp_uf_iTjHVdSWwON2CSSQGSh9/exec"
    )

    fun updateEmail(email: String) {
        _email.value = email
        _errorMessage.value = null
    }

    fun login(context: Context) {
        val emailValue = _email.value.trim()
        
        if (emailValue.isBlank()) {
            _errorMessage.value = "Please enter your email address"
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) {
            _errorMessage.value = "Please enter a valid email address"
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                // Bridge the callback-based API to a suspend function
                val (isAuthorized, message) = suspendCancellableCoroutine<Pair<Boolean, String?>> { continuation ->
                    sheetsService.validateEmail(emailValue.lowercase()) { isAuth, msg ->
                        if (continuation.isActive) {
                            continuation.resume(isAuth to msg)
                        }
                    }
                }

                if (isAuthorized) {
                    _errorMessage.value = null
                    saveLoginState(context, emailValue.lowercase())
                    _isLoggedIn.value = true
                } else {
                    Log.w("LoginViewModel", "Login authorization failed. Message: $message")
                    val errorMsg = when {
                        message == null -> "Email not authorized. Please contact administrator."
                        message.contains("successfully", ignoreCase = true) -> "Email not authorized. Please contact administrator."
                        message.contains("saved", ignoreCase = true) -> "Email not authorized. Please contact administrator."
                        message.contains("KYC", ignoreCase = true) && message.contains("success", ignoreCase = true) -> "Email not authorized. Please contact administrator."
                        else -> message
                    }
                    _errorMessage.value = errorMsg
                }
            } catch (e: Exception) {
                Log.e("LoginViewModel", "Exception during login", e)
                _errorMessage.value = "An unexpected error occurred. Please try again."
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun saveLoginState(context: Context, email: String) {
        val dataStore = context.dataStore
        dataStore.edit { preferences ->
            preferences[EMAIL_KEY] = email
            preferences[IS_LOGGED_IN_KEY] = "true"
        }
    }

    fun checkLoginState(context: Context) {
        viewModelScope.launch {
            try {
                val dataStore = context.dataStore
                val preferences = dataStore.data.first()
                val savedEmail = preferences[EMAIL_KEY] ?: ""
                val isLoggedInValue = preferences[IS_LOGGED_IN_KEY] == "true"
                
                if (isLoggedInValue && savedEmail.isNotEmpty()) {
                    _email.value = savedEmail
                    _isLoggedIn.value = true
                } else {
                    _isLoggedIn.value = false
                }
            } catch (e: Exception) {
                // If there's an error reading preferences, user needs to login again
                _isLoggedIn.value = false
            }
        }
    }

    fun logout(context: Context) {
        viewModelScope.launch {
            val dataStore = context.dataStore
            dataStore.edit { preferences ->
                preferences.remove(EMAIL_KEY)
                preferences.remove(IS_LOGGED_IN_KEY)
            }
            _isLoggedIn.value = false
            _email.value = ""
            _errorMessage.value = null
        }
    }

    companion object {
        private val EMAIL_KEY = stringPreferencesKey("user_email")
        private val IS_LOGGED_IN_KEY = stringPreferencesKey("is_logged_in")
    }
}
