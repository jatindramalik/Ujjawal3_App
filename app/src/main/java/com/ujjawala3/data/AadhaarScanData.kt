package com.ujjawala3.data

/**
 * Target for Aadhaar scanning - determines which fields to fill
 */
enum class AadhaarScanTarget {
    CANDIDATE,
    NOMINEE
}

/**
 * Data extracted from Aadhaar QR code
 */
data class AadhaarQrData(
    val uid: String = "",           // Aadhaar number (may be masked)
    val name: String = "",          // Full name
    val gender: String = "",        // M/F
    val dateOfBirth: String = "",   // DOB in dd-mm-yyyy format
    val yearOfBirth: String = "",   // Year of birth (if DOB not available)
    val careOf: String = "",        // Father/Husband name (S/O, W/O, D/O)
    val house: String = "",         // House number
    val street: String = "",        // Street name
    val locality: String = "",      // Locality/Village
    val landmark: String = "",      // Landmark
    val vtc: String = "",           // Village/Town/City
    val district: String = "",      // District
    val state: String = "",         // State
    val pincode: String = ""        // PIN code
) {
    /**
     * Get full address from components
     */
    fun getFullAddress(): String {
        return listOfNotNull(
            house.takeIf { it.isNotBlank() },
            street.takeIf { it.isNotBlank() },
            locality.takeIf { it.isNotBlank() },
            landmark.takeIf { it.isNotBlank() },
            vtc.takeIf { it.isNotBlank() }
        ).joinToString(", ")
    }
    
    /**
     * Extract relation type from careOf field
     * e.g., "S/O RAMESH" -> "CO", "W/O SURESH" -> "WO", "D/O MAHESH" -> "DO"
     */
    fun getRelationType(): String? {
        val upperCareOf = careOf.uppercase()
        return when {
            upperCareOf.startsWith("W/O") || upperCareOf.startsWith("WO ") -> "WO"
            upperCareOf.startsWith("D/O") || upperCareOf.startsWith("DO ") -> "DO"
            upperCareOf.startsWith("S/O") || upperCareOf.startsWith("SO ") || 
            upperCareOf.startsWith("C/O") || upperCareOf.startsWith("CO ") -> "CO"
            else -> null
        }
    }
    
    /**
     * Get the formatted date of birth (prefer DOB over YOB)
     */
    fun getFormattedDob(): String {
        return if (dateOfBirth.isNotBlank()) {
            dateOfBirth
        } else if (yearOfBirth.isNotBlank()) {
            "01-01-$yearOfBirth"  // Default to Jan 1 if only year is available
        } else {
            ""
        }
    }
}

/**
 * Result from Aadhaar scanning
 */
data class AadhaarScanResult(
    val aadhaarNumber: String,      // From OCR (12 digits)
    val qrData: AadhaarQrData?,     // From QR code (may be null if QR not readable)
    val isAadhaarValid: Boolean     // Verhoeff checksum validation result
)
