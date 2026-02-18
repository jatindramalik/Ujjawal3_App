package com.ujjawala3.data

import android.util.Log
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

/**
 * Parser for Aadhaar QR code data.
 * Aadhaar QR codes contain XML data with demographic information.
 */
object AadhaarQrParser {
    
    private const val TAG = "AadhaarQrParser"
    
    /**
     * Parse Aadhaar QR code data from XML string.
     * 
     * Sample QR XML format:
     * <PrintLetterBarcodeData uid="XXXXXXXXXXXX" name="JOHN DOE" 
     *   gender="M" yob="1990" dob="01/01/1990" co="S/O FATHER NAME" 
     *   house="123" street="MAIN ROAD" lm="NEAR TEMPLE" loc="LOCALITY" 
     *   vtc="VILLAGE" dist="DISTRICT" state="STATE" pc="123456"/>
     *
     * @param qrData The raw QR code string
     * @return AadhaarQrData if parsing successful, null otherwise
     */
    fun parse(qrData: String): AadhaarQrData? {
        Log.d(TAG, "Attempting to parse QR data (${qrData.length} chars)")
        Log.d(TAG, "QR data preview: ${qrData.take(100)}")
        
        return try {
            // Check if it looks like XML
            if (!qrData.trim().startsWith("<")) {
                Log.d(TAG, "QR data is not XML format, might be encrypted or different format")
                Log.d(TAG, "First 50 chars: ${qrData.take(50)}")
                return null
            }
            
            val result = parseXmlQrData(qrData)
            Log.d(TAG, "Parse result: name=${result?.name}, dob=${result?.dateOfBirth}, uid=${result?.uid}")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing QR data: ${e.message}", e)
            null
        }
    }
    
    private fun parseXmlQrData(xmlData: String): AadhaarQrData? {
        return try {
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xmlData))
            
            var uid = ""
            var name = ""
            var gender = ""
            var dob = ""
            var yob = ""
            var careOf = ""
            var house = ""
            var street = ""
            var locality = ""
            var landmark = ""
            var vtc = ""
            var district = ""
            var state = ""
            var pincode = ""
            
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    // Get all attributes
                    for (i in 0 until parser.attributeCount) {
                        val attrName = parser.getAttributeName(i).lowercase()
                        val attrValue = parser.getAttributeValue(i)
                        
                        when (attrName) {
                            "uid" -> uid = attrValue
                            "name" -> name = attrValue
                            "gender" -> gender = attrValue
                            "dob" -> dob = formatDate(attrValue)
                            "yob" -> yob = attrValue
                            "co" -> careOf = attrValue
                            "house" -> house = attrValue
                            "street" -> street = attrValue
                            "loc" -> locality = attrValue
                            "lm" -> landmark = attrValue
                            "vtc" -> vtc = attrValue
                            "dist" -> district = attrValue
                            "state" -> state = attrValue
                            "pc" -> pincode = attrValue
                        }
                    }
                }
                eventType = parser.next()
            }
            
            AadhaarQrData(
                uid = uid,
                name = name,
                gender = gender,
                dateOfBirth = dob,
                yearOfBirth = yob,
                careOf = careOf,
                house = house,
                street = street,
                locality = locality,
                landmark = landmark,
                vtc = vtc,
                district = district,
                state = state,
                pincode = pincode
            )
        } catch (e: Exception) {
            Log.e(TAG, "XML parsing error: ${e.message}")
            null
        }
    }
    
    /**
     * Format date from various formats to dd-mm-yyyy
     */
    private fun formatDate(dateStr: String): String {
        if (dateStr.isBlank()) return ""
        
        return try {
            // Handle different date formats
            when {
                // dd/mm/yyyy
                dateStr.contains("/") -> {
                    val parts = dateStr.split("/")
                    if (parts.size == 3) {
                        "${parts[0].padStart(2, '0')}-${parts[1].padStart(2, '0')}-${parts[2]}"
                    } else dateStr
                }
                // dd-mm-yyyy (already in correct format)
                dateStr.contains("-") && dateStr.length == 10 -> dateStr
                // yyyy-mm-dd (ISO format)
                dateStr.contains("-") && dateStr.split("-")[0].length == 4 -> {
                    val parts = dateStr.split("-")
                    if (parts.size == 3) {
                        "${parts[2]}-${parts[1]}-${parts[0]}"
                    } else dateStr
                }
                else -> dateStr
            }
        } catch (e: Exception) {
            dateStr
        }
    }
    
    /**
     * Check if QR data appears to be encrypted (newer Aadhaar cards)
     */
    fun isEncrypted(qrData: String): Boolean {
        val trimmed = qrData.trim()
        // Encrypted QR codes don't start with XML tag
        return !trimmed.startsWith("<") && !trimmed.startsWith("<?xml")
    }
}
