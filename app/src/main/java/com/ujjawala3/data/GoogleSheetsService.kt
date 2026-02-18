package com.ujjawala3.data

import android.os.Handler
import android.os.Looper
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale

class GoogleSheetsService(
    private val scriptUrl: String = "" // Will be set by user
) {
    
    // Date formats to try when parsing dates from Google Sheets
    private val inputDateFormats = listOf(
        SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT'Z", Locale.ENGLISH),  // "Sat Jan 08 2000 00:00:00 GMT+0530"
        SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss z", Locale.ENGLISH),       // "Sat Jan 08 2000 00:00:00 IST"
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH),     // ISO format
        SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH),                        // "2000-01-08"
        SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH),                        // "08/01/2000"
        SimpleDateFormat("MM/dd/yyyy", Locale.ENGLISH),                        // "01/08/2000"
        SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH)                         // Already correct format
    )
    
    private val outputDateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH)
    
    /**
     * Normalizes various date string formats to dd-MM-yyyy format.
     * Handles JavaScript Date.toString() format like "Sat Jan 08 2000 00:00:00 GMT+0530"
     */
    private fun normalizeDateFormat(dateString: String?): String {
        if (dateString.isNullOrBlank()) return ""
        
        // If already in correct format (dd-MM-yyyy), return as is
        if (dateString.matches(Regex("\\d{2}-\\d{2}-\\d{4}"))) {
            return dateString
        }
        
        // Handle JavaScript Date string with timezone like "Sat Jan 08 2000 00:00:00 GMT+0530 (India Standard Time)"
        // Remove any parenthetical timezone name at the end
        val cleanedDate = dateString.replace(Regex("\\s*\\([^)]*\\)\\s*$"), "").trim()
        
        for (format in inputDateFormats) {
            try {
                format.isLenient = false
                val date = format.parse(cleanedDate)
                if (date != null) {
                    return outputDateFormat.format(date)
                }
            } catch (e: Exception) {
                // Try next format
            }
        }
        
        // If no format matched, return original (will fail validation later)
        return dateString
    }
    
    /**
     * Normalizes date fields in a KycData object
     */
    private fun normalizeKycDataDates(kycData: KycData): KycData {
        return kycData.copy(
            dateOfBirth = normalizeDateFormat(kycData.dateOfBirth),
            nomineeDateOfBirth = normalizeDateFormat(kycData.nomineeDateOfBirth)
        )
    }
    
    // Configure OkHttpClient to follow redirects and handle Google Apps Script properly
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
    
    private val gson = Gson()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    fun submitKycData(
        kycData: KycData,
        submittedBy: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (scriptUrl.isEmpty()) {
            onError("Google Sheets script URL not configured")
            return
        }

        val jsonObject = JsonObject().apply {
            addProperty("candidateName", kycData.candidateName)
            addProperty("aadhaarNumber", kycData.aadhaarNumber)
            addProperty("dateOfBirth", kycData.dateOfBirth)
            addProperty("rationCardNumber", kycData.rationCardNumber)
            addProperty("villageLocality", kycData.villageLocality)
            addProperty("mobileNumber", kycData.mobileNumber)
            addProperty("nomineeName", kycData.nomineeName)
            addProperty("nomineeDateOfBirth", kycData.nomineeDateOfBirth)
            addProperty("nomineeAadhaarNumber", kycData.nomineeAadhaarNumber)
            addProperty("relationWithCandidate", kycData.relationWithCandidate)
            addProperty("submittedBy", submittedBy)
            addProperty("aadhaarType", kycData.aadhaarType)
        }

        val requestBody = gson.toJson(jsonObject).toRequestBody(JSON)
        
        // Build request with proper headers for Google Apps Script
        val request = Request.Builder()
            .url(scriptUrl)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                onError("Network error: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val responseBody = it.body?.string() ?: ""
                    
                    when {
                        it.isSuccessful -> {
                            // Parse response to check if it's actually a success or error
                            try {
                                val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
                                val status = jsonResponse.get("status")?.asString
                                val message = jsonResponse.get("message")?.asString
                                
                                if (status != null && (status.equals("error", ignoreCase = true) || status.equals("Error", ignoreCase = true))) {
                                    // Server returned an error (e.g., duplicate Aadhaar)
                                    Handler(Looper.getMainLooper()).post {
                                        onError(message ?: "Error saving data")
                                    }
                                } else if (status != null && status.equals("success", ignoreCase = true)) {
                                    // Explicit success status
                                    Handler(Looper.getMainLooper()).post {
                                        onSuccess()
                                    }
                                } else {
                                    // No status field or unknown status - check message content
                                    if (message != null && (message.contains("error", ignoreCase = true) || 
                                        message.contains("already registered", ignoreCase = true) ||
                                        message.contains("duplicate", ignoreCase = true))) {
                                        Handler(Looper.getMainLooper()).post {
                                            onError(message)
                                        }
                                    } else {
                                        // Assume success only if we have a valid JSON response
                                        Handler(Looper.getMainLooper()).post {
                                            onSuccess()
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                // If response is not JSON or parsing fails, treat as error to be safe
                                Handler(Looper.getMainLooper()).post {
                                    onError("Unable to parse server response. Please check your connection and try again.")
                                }
                            }
                        }
                        it.code == 401 -> {
                            // 401 Unauthorized - Usually means deployment permissions issue
                            onError("401 Unauthorized: Please check Google Apps Script deployment settings. " +
                                    "Make sure 'Who has access' is set to 'Anyone' or 'Anyone with Google account'")
                        }
                        it.code == 302 || it.code == 301 -> {
                            // Redirect - should be handled automatically, but if we get here, try again
                            onError("Redirect error: Please check the script URL")
                        }
                        else -> {
                            // Other errors
                            val errorMsg = if (responseBody.isNotEmpty()) {
                                "Error ${it.code}: $responseBody"
                            } else {
                                "Error ${it.code}: ${it.message}"
                            }
                            onError(errorMsg)
                        }
                    }
                }
            }
        })
    }

    fun checkAadhaarNumber(
        aadhaarNumber: String,
        onResult: (Boolean, String?) -> Unit // Boolean = exists, String = message
    ) {
        if (scriptUrl.isEmpty()) {
            onResult(false, "Script URL not configured")
            return
        }

        if (aadhaarNumber.length != 12 || !aadhaarNumber.all { it.isDigit() }) {
            onResult(false, null) // Invalid format, don't check
            return
        }

        val jsonObject = JsonObject().apply {
            addProperty("action", "checkAadhaar")
            addProperty("aadhaarNumber", aadhaarNumber)
        }

        val requestBody = gson.toJson(jsonObject).toRequestBody(JSON)
        
        val request = Request.Builder()
            .url(scriptUrl)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                onResult(false, "Network error: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val responseBody = it.body?.string() ?: ""
                    
                    if (it.isSuccessful) {
                        try {
                            val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
                            val exists = jsonResponse.get("exists")?.asBoolean ?: false
                            val message = jsonResponse.get("message")?.asString
                            
                            // Ensure callback is called on main thread
                            Handler(Looper.getMainLooper()).post {
                                onResult(exists, message)
                            }
                        } catch (e: Exception) {
                            Handler(Looper.getMainLooper()).post {
                                onResult(false, "Error parsing response: ${e.message}")
                            }
                        }
                    } else {
                        Handler(Looper.getMainLooper()).post {
                            onResult(false, "Error ${it.code}: ${it.message}")
                        }
                    }
                }
            }
        })
    }

    fun validateEmail(
        email: String,
        onResult: (Boolean, String?) -> Unit // Boolean = authorized, String = message
    ) {
        if (scriptUrl.isEmpty()) {
            onResult(false, "Script URL not configured")
            return
        }

        val normalizedEmail = email.lowercase().trim()
        if (normalizedEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            onResult(false, "Please enter a valid email address")
            return
        }

        val jsonObject = JsonObject().apply {
            addProperty("action", "validateEmail")
            addProperty("email", normalizedEmail)
        }

        val requestBody = gson.toJson(jsonObject).toRequestBody(JSON)
        
        val request = Request.Builder()
            .url(scriptUrl)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    onResult(false, "Network error: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val responseBody = it.body?.string() ?: ""
                    
                    if (it.isSuccessful) {
                        try {
                            // Check if response body is empty
                            if (responseBody.isBlank()) {
                                Handler(Looper.getMainLooper()).post {
                                    onResult(false, "Empty response from server. Please check Google Apps Script.")
                                }
                                return
                            }
                            
                            // Trim and clean the response
                            val cleanedResponse = responseBody.trim()
                            val jsonResponse = gson.fromJson(cleanedResponse, JsonObject::class.java)
                            
                            // Check if response has isAuthorized field (email validation response)
                            if (jsonResponse.has("isAuthorized")) {
                                val isAuthorized = try {
                                    jsonResponse.get("isAuthorized")?.asBoolean ?: false
                                } catch (e: Exception) {
                                    // Try as string if boolean fails
                                    jsonResponse.get("isAuthorized")?.asString?.toBoolean() ?: false
                                }
                                
                                var message = jsonResponse.get("message")?.asString
                                
                                // Filter out any KYC-related success messages that might have leaked
                                if (message != null) {
                                    if (message.contains("KYC", ignoreCase = true) || 
                                        message.contains("saved successfully", ignoreCase = true) ||
                                        message.contains("Data saved", ignoreCase = true)) {
                                        message = if (isAuthorized) {
                                            "Email authorized"
                                        } else {
                                            "Email not authorized. Please contact administrator."
                                        }
                                    }
                                }
                                
                                Handler(Looper.getMainLooper()).post {
                                    onResult(isAuthorized, message)
                                }
                            } else if (jsonResponse.has("status")) {
                                // This might be a KYC submission response - check if it's an error
                                val status = jsonResponse.get("status")?.asString
                                val message = jsonResponse.get("message")?.asString
                                
                                if (status?.equals("error", ignoreCase = true) == true) {
                                    Handler(Looper.getMainLooper()).post {
                                        onResult(false, message ?: "Email validation failed")
                                    }
                                } else {
                                    // Got a success response but it's not for email validation
                                    Handler(Looper.getMainLooper()).post {
                                        onResult(false, "Email not authorized. Please contact administrator.")
                                    }
                                }
                            } else {
                                // Response doesn't have expected fields
                                Handler(Looper.getMainLooper()).post {
                                    onResult(false, "Email not authorized. Please contact administrator.")
                                }
                            }
                        } catch (e: Exception) {
                            Handler(Looper.getMainLooper()).post {
                                onResult(false, "Email not authorized. Please contact administrator.")
                            }
                        }
                    } else {
                        Handler(Looper.getMainLooper()).post {
                            onResult(false, "Network error ${it.code}. Please check your connection.")
                        }
                    }
                }
            }
        })
    }

    fun fetchKycData(
        userEmail: String? = null,
        onResult: (List<KycData>?, String?) -> Unit
    ) {
        if (scriptUrl.isEmpty()) {
            onResult(null, "Script URL not configured")
            return
        }

        val jsonObject = JsonObject().apply {
            addProperty("action", "getKycData")
            if (!userEmail.isNullOrBlank()) {
                addProperty("userEmail", userEmail)
            }
        }

        val requestBody = gson.toJson(jsonObject).toRequestBody(JSON)
        val request = Request.Builder()
            .url(scriptUrl)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    onResult(null, "Network error: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val responseBody = it.body?.string() ?: ""
                    if (it.isSuccessful) {
                        try {
                            val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
                            val status = jsonResponse.get("status")?.asString
                            if (status == "success") {
                                val recordsJson = jsonResponse.getAsJsonArray("records")
                                val records = recordsJson.map { element ->
                                    val record = gson.fromJson(element, KycData::class.java)
                                    // rowIndex is now provided by the server (actual row number in sheet)
                                    // Normalize date formats from Google Sheets
                                    normalizeKycDataDates(record)
                                }
                                Handler(Looper.getMainLooper()).post {
                                    onResult(records, null)
                                }
                            } else {
                                val message = jsonResponse.get("message")?.asString
                                Handler(Looper.getMainLooper()).post {
                                    onResult(null, message ?: "Failed to fetch records")
                                }
                            }
                        } catch (e: Exception) {
                            Handler(Looper.getMainLooper()).post {
                                onResult(null, "Error parsing records: ${e.message}")
                            }
                        }
                    } else {
                        Handler(Looper.getMainLooper()).post {
                            onResult(null, "Error ${it.code}: ${it.message}")
                        }
                    }
                }
            }
        })
    }

    fun updateKycData(
        kycData: KycData,
        submittedBy: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (scriptUrl.isEmpty()) {
            onError("Google Sheets script URL not configured")
            return
        }

        if (kycData.rowIndex < 0) {
            onError("Invalid row index for update")
            return
        }

        val jsonObject = JsonObject().apply {
            addProperty("action", "updateKyc")
            addProperty("rowIndex", kycData.rowIndex)
            addProperty("candidateName", kycData.candidateName)
            addProperty("aadhaarNumber", kycData.aadhaarNumber)
            addProperty("dateOfBirth", kycData.dateOfBirth)
            addProperty("rationCardNumber", kycData.rationCardNumber)
            addProperty("villageLocality", kycData.villageLocality)
            addProperty("mobileNumber", kycData.mobileNumber)
            addProperty("nomineeName", kycData.nomineeName)
            addProperty("nomineeDateOfBirth", kycData.nomineeDateOfBirth)
            addProperty("nomineeAadhaarNumber", kycData.nomineeAadhaarNumber)
            addProperty("relationWithCandidate", kycData.relationWithCandidate)
            addProperty("submittedBy", submittedBy)
            addProperty("aadhaarType", kycData.aadhaarType)
        }

        val requestBody = gson.toJson(jsonObject).toRequestBody(JSON)
        
        val request = Request.Builder()
            .url(scriptUrl)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    onError("Network error: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val responseBody = it.body?.string() ?: ""
                    
                    when {
                        it.isSuccessful -> {
                            try {
                                val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
                                val status = jsonResponse.get("status")?.asString
                                val message = jsonResponse.get("message")?.asString
                                
                                if (status != null && status.equals("success", ignoreCase = true)) {
                                    Handler(Looper.getMainLooper()).post {
                                        onSuccess()
                                    }
                                } else {
                                    Handler(Looper.getMainLooper()).post {
                                        onError(message ?: "Error updating data")
                                    }
                                }
                            } catch (e: Exception) {
                                Handler(Looper.getMainLooper()).post {
                                    onError("Unable to parse server response")
                                }
                            }
                        }
                        else -> {
                            val errorMsg = if (responseBody.isNotEmpty()) {
                                "Error ${it.code}: $responseBody"
                            } else {
                                "Error ${it.code}: ${it.message}"
                            }
                            Handler(Looper.getMainLooper()).post {
                                onError(errorMsg)
                            }
                        }
                    }
                }
            }
        })
    }

    fun deleteKycData(
        rowIndex: Int,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (scriptUrl.isEmpty()) {
            onError("Google Sheets script URL not configured")
            return
        }

        if (rowIndex < 2) {
            onError("Invalid row index for deletion")
            return
        }

        val jsonObject = JsonObject().apply {
            addProperty("action", "deleteKyc")
            addProperty("rowIndex", rowIndex)
        }

        val requestBody = gson.toJson(jsonObject).toRequestBody(JSON)
        
        val request = Request.Builder()
            .url(scriptUrl)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    onError("Network error: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val responseBody = it.body?.string() ?: ""
                    
                    when {
                        it.isSuccessful -> {
                            try {
                                val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
                                val status = jsonResponse.get("status")?.asString
                                val message = jsonResponse.get("message")?.asString
                                
                                if (status != null && status.equals("success", ignoreCase = true)) {
                                    Handler(Looper.getMainLooper()).post {
                                        onSuccess()
                                    }
                                } else {
                                    Handler(Looper.getMainLooper()).post {
                                        onError(message ?: "Error deleting data")
                                    }
                                }
                            } catch (e: Exception) {
                                Handler(Looper.getMainLooper()).post {
                                    onError("Unable to parse server response")
                                }
                            }
                        }
                        else -> {
                            val errorMsg = if (responseBody.isNotEmpty()) {
                                "Error ${it.code}: $responseBody"
                            } else {
                                "Error ${it.code}: ${it.message}"
                            }
                            Handler(Looper.getMainLooper()).post {
                                onError(errorMsg)
                            }
                        }
                    }
                }
            }
        })
    }

    fun getAadhaarData(
        aadhaarNumber: String,
        onResult: (KycData?, String?) -> Unit // KycData = fetched data, String = error message
    ) {
        if (scriptUrl.isEmpty()) {
            onResult(null, "Script URL not configured")
            return
        }

        if (aadhaarNumber.length != 12 || !aadhaarNumber.all { it.isDigit() }) {
            onResult(null, "Invalid Aadhaar number format")
            return
        }

        val jsonObject = JsonObject().apply {
            addProperty("action", "getAadhaarData")
            addProperty("aadhaarNumber", aadhaarNumber)
        }

        val requestBody = gson.toJson(jsonObject).toRequestBody(JSON)
        
        val request = Request.Builder()
            .url(scriptUrl)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    onResult(null, "Network error: ${e.message}")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val responseBody = it.body?.string() ?: ""
                    
                    if (it.isSuccessful) {
                        try {
                            val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
                            val status = jsonResponse.get("status")?.asString
                            
                            if (status == "success") {
                                val dataObject = jsonResponse.getAsJsonObject("data")
                                val fetchedData = gson.fromJson(dataObject, KycData::class.java)
                                // Normalize date formats from Google Sheets
                                val normalizedData = normalizeKycDataDates(fetchedData)
                                
                                Handler(Looper.getMainLooper()).post {
                                    onResult(normalizedData, null)
                                }
                            } else {
                                val message = jsonResponse.get("message")?.asString ?: "Failed to fetch data"
                                Handler(Looper.getMainLooper()).post {
                                    onResult(null, message)
                                }
                            }
                        } catch (e: Exception) {
                            Handler(Looper.getMainLooper()).post {
                                onResult(null, "Error parsing response: ${e.message}")
                            }
                        }
                    } else {
                        Handler(Looper.getMainLooper()).post {
                            onResult(null, "Error ${it.code}: ${it.message}")
                        }
                    }
                }
            }
        })
    }
}

