package com.ujjawala3.data

import com.google.gson.annotations.SerializedName

data class KycData(
    val rowIndex: Int = -1, // Row index in Google Sheet for editing (-1 = new record)
    val candidateName: String = "",
    val aadhaarNumber: String = "",
    val dateOfBirth: String = "",
    val rationCardNumber: String = "",
    val villageLocality: String = "",
    val mobileNumber: String = "",
    val nomineeName: String = "",
    val nomineeDateOfBirth: String = "",
    val nomineeAadhaarNumber: String = "",
    val relationWithCandidate: String = "",
    val submittedBy: String = "",
    val aadhaarType: String = "", // "New" or "Existing"
    // Backend-managed fields (read-only, displayed in history only)
    val relationshipId: String = "",
    @SerializedName("skycFlag")
    val ekycFlag: String = "",
    val number: String = "",
    val svFlag: String = "",
    val installation: String = "",
    val remarks: String = ""
)

enum class RelationType(val displayName: String) {
    WO("WO"),
    DO("DO"),
    CO("CO")
}

