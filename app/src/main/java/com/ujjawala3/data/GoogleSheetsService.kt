package com.ujjawala3.data

import android.os.Handler
import android.os.Looper
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class GoogleSheetsService(
    private val scriptUrl: String = "" // Will be set by user
) {
    // Configure OkHttpClient to follow redirects and handle Google Apps Script properly
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
    
    private val gson = Gson()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    fun submitKycData(
        kycData: KycData,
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
}

