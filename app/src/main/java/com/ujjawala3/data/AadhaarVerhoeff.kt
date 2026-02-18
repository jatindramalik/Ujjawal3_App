package com.ujjawala3.data

/**
 * Verhoeff algorithm implementation for Aadhaar number validation.
 * Aadhaar numbers use Verhoeff checksum for error detection.
 */
object AadhaarVerhoeff {
    
    // Multiplication table
    private val d = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9),
        intArrayOf(1, 2, 3, 4, 0, 6, 7, 8, 9, 5),
        intArrayOf(2, 3, 4, 0, 1, 7, 8, 9, 5, 6),
        intArrayOf(3, 4, 0, 1, 2, 8, 9, 5, 6, 7),
        intArrayOf(4, 0, 1, 2, 3, 9, 5, 6, 7, 8),
        intArrayOf(5, 9, 8, 7, 6, 0, 4, 3, 2, 1),
        intArrayOf(6, 5, 9, 8, 7, 1, 0, 4, 3, 2),
        intArrayOf(7, 6, 5, 9, 8, 2, 1, 0, 4, 3),
        intArrayOf(8, 7, 6, 5, 9, 3, 2, 1, 0, 4),
        intArrayOf(9, 8, 7, 6, 5, 4, 3, 2, 1, 0)
    )
    
    // Permutation table
    private val p = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9),
        intArrayOf(1, 5, 7, 6, 2, 8, 3, 0, 9, 4),
        intArrayOf(5, 8, 0, 3, 7, 9, 6, 1, 4, 2),
        intArrayOf(8, 9, 1, 6, 0, 4, 3, 5, 2, 7),
        intArrayOf(9, 4, 5, 3, 1, 2, 6, 8, 7, 0),
        intArrayOf(4, 2, 8, 6, 5, 7, 3, 9, 0, 1),
        intArrayOf(2, 7, 9, 3, 8, 0, 6, 4, 1, 5),
        intArrayOf(7, 0, 4, 6, 9, 1, 3, 2, 5, 8)
    )
    
    /**
     * Validates an Aadhaar number using Verhoeff algorithm.
     * 
     * @param aadhaarNumber The 12-digit Aadhaar number to validate
     * @return true if the Aadhaar number is valid, false otherwise
     */
    fun validate(aadhaarNumber: String): Boolean {
        // Remove any spaces or hyphens
        val cleanNumber = aadhaarNumber.replace(Regex("[\\s-]"), "")
        
        // Must be exactly 12 digits
        if (cleanNumber.length != 12 || !cleanNumber.all { it.isDigit() }) {
            return false
        }
        
        // First digit cannot be 0 or 1
        if (cleanNumber[0] == '0' || cleanNumber[0] == '1') {
            return false
        }
        
        var c = 0
        val reversedNumber = cleanNumber.reversed()
        
        for (i in reversedNumber.indices) {
            val digit = reversedNumber[i].digitToInt()
            c = d[c][p[i % 8][digit]]
        }
        
        return c == 0
    }
    
    /**
     * Extracts 12-digit Aadhaar number from text using regex.
     * Handles formats like "1234 5678 9012" or "123456789012"
     * 
     * @param text The text to search for Aadhaar number
     * @return The extracted 12-digit number or null if not found
     */
    fun extractAadhaarNumber(text: String): String? {
        // Clean up OCR text - remove common OCR artifacts and normalize
        val cleanedText = text
            .replace(Regex("[oOlI](?=\\d)"), "0")  // Common OCR mistakes
            .replace(Regex("(?<=\\d)[oOlI]"), "0")
            .replace(Regex("[Ss](?=\\d{3})"), "5")
            .replace(Regex("[Bb](?=\\d{3})"), "8")
        
        // Multiple patterns to catch different Aadhaar number formats
        val patterns = listOf(
            // Standard format with spaces: XXXX XXXX XXXX
            Regex("[2-9]\\d{3}[\\s\\-]?\\d{4}[\\s\\-]?\\d{4}"),
            // Continuous 12 digits starting with 2-9
            Regex("[2-9]\\d{11}"),
            // Any 12 digit sequence with optional spaces/hyphens
            Regex("\\d{4}[\\s\\-]?\\d{4}[\\s\\-]?\\d{4}"),
            // Relaxed pattern - find any sequence of 12 digits
            Regex("\\d{12}")
        )
        
        // First try to find a valid Aadhaar (passes Verhoeff)
        for (pattern in patterns) {
            val matches = pattern.findAll(cleanedText)
            for (match in matches) {
                val number = match.value.replace(Regex("[\\s\\-]"), "")
                if (number.length == 12 && validate(number)) {
                    return number
                }
            }
        }
        
        // If no valid Aadhaar found, return the first 12-digit sequence
        // (user can verify manually)
        for (pattern in patterns) {
            val match = pattern.find(cleanedText)
            if (match != null) {
                val number = match.value.replace(Regex("[\\s\\-]"), "")
                if (number.length == 12) {
                    return number
                }
            }
        }
        
        // Last resort: extract all digits and check if we have at least 12
        val allDigits = cleanedText.filter { it.isDigit() }
        if (allDigits.length >= 12) {
            // Try to find a valid 12-digit sequence
            for (i in 0..allDigits.length - 12) {
                val candidate = allDigits.substring(i, i + 12)
                if (validate(candidate)) {
                    return candidate
                }
            }
            // Return first 12 digits if no valid sequence found
            return allDigits.take(12)
        }
        
        return null
    }
}
