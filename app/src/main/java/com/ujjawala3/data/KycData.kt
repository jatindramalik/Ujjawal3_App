package com.ujjawala3.data

data class KycData(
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
    val aadhaarType: String = "" // "New" or "Existing"
)

enum class RelationType(val displayName: String) {
    SPOUSE("Spouse"),
    SON("Son"),
    DAUGHTER("Daughter"),
    FATHER("Father"),
    MOTHER("Mother"),
    BROTHER("Brother"),
    SISTER("Sister"),
    OTHER("Other")
}

