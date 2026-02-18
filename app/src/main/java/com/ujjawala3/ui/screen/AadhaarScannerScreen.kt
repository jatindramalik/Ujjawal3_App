package com.ujjawala3.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.ujjawala3.data.AadhaarQrData
import com.ujjawala3.data.AadhaarScanResult
import com.ujjawala3.data.AadhaarScanTarget
import com.ujjawala3.data.AadhaarVerhoeff
import java.util.concurrent.Executors

private const val TAG = "AadhaarScanner"

/**
 * OCR-based Aadhaar data extractor
 */
object AadhaarOcrExtractor {
    
    /**
     * Extract all Aadhaar card data from OCR text
     */
    fun extractData(ocrText: String): AadhaarOcrResult {
        Log.d(TAG, "Extracting data from OCR text: ${ocrText.take(500)}")
        
        val lines = ocrText.split("\n").map { it.trim() }.filter { it.isNotBlank() }
        
        return AadhaarOcrResult(
            aadhaarNumber = extractAadhaarNumber(ocrText),
            name = extractName(lines, ocrText),
            dateOfBirth = extractDob(ocrText),
            yearOfBirth = extractYob(ocrText),
            gender = extractGender(ocrText),
            fatherOrHusbandName = extractFatherOrHusbandName(lines, ocrText),
            address = extractAddress(lines, ocrText)
        )
    }
    
    private fun extractAadhaarNumber(text: String): String? {
        return AadhaarVerhoeff.extractAadhaarNumber(text)
    }
    
    private fun extractName(lines: List<String>, fullText: String): String? {
        // Look for name patterns
        // Usually appears after "Name:" or before DOB/Gender line
        
        // Pattern 1: Look for "Name:", "नाम:", or "ନାମ:" (Odia) label
        for (line in lines) {
            val upperLine = line.uppercase()
            if (upperLine.contains("NAME") || line.contains("नाम") || line.contains("ନାମ")) {
                val namePart = line
                    .replace(Regex("(?i)name\\s*:?\\s*"), "")
                    .replace(Regex("नाम\\s*:?\\s*"), "")
                    .replace(Regex("ନାମ\\s*:?\\s*"), "")  // Odia "naam"
                    .trim()
                if (namePart.isNotBlank() && namePart.length > 2) {
                    return cleanName(namePart)
                }
            }
        }
        
        // Pattern 2: Find name by looking for line with only alphabets and spaces
        // Usually the name appears in a prominent position
        for (line in lines) {
            val cleaned = line.trim()
            // Name is typically all caps, alphabets only, 3+ words
            if (cleaned.matches(Regex("^[A-Z][A-Z\\s]{5,}$")) && 
                !cleaned.contains("GOVERNMENT") &&
                !cleaned.contains("INDIA") &&
                !cleaned.contains("AADHAAR") &&
                !cleaned.contains("UNIQUE") &&
                !cleaned.contains("AUTHORITY")) {
                return cleanName(cleaned)
            }
        }
        
        return null
    }
    
    private fun cleanName(name: String): String {
        return name
            .replace(Regex("[^A-Za-z\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .split(" ")
            .filter { it.length > 1 }
            .joinToString(" ") { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
    }
    
    private fun extractDob(text: String): String? {
        // Multiple DOB patterns - includes Hindi (जन्म तिथि) and Odia (ଜନ୍ମ ତାରିଖ)
        val patterns = listOf(
            // DD/MM/YYYY or DD-MM-YYYY with labels
            Regex("(?:DOB|D\\.O\\.B|Date of Birth|जन्म तिथि|ଜନ୍ମ ତାରିଖ)[:\\s]*([0-3]?\\d[/\\-][0-1]?\\d[/\\-]\\d{4})", RegexOption.IGNORE_CASE),
            // Direct date pattern
            Regex("([0-3]\\d[/\\-][0-1]\\d[/\\-](?:19|20)\\d{2})"),
            // Year pattern with DOB label
            Regex("(?:DOB|Year of Birth|YOB|ଜନ୍ମ ବର୍ଷ)[:\\s]*(\\d{4})", RegexOption.IGNORE_CASE)
        )
        
        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                val dateStr = match.groupValues.getOrNull(1) ?: match.value
                return formatDate(dateStr)
            }
        }
        
        return null
    }
    
    private fun extractYob(text: String): String? {
        // Includes Odia (ଜନ୍ମ ବର୍ଷ) for Year of Birth
        val pattern = Regex("(?:Year of Birth|YOB|जन्म वर्ष|ଜନ୍ମ ବର୍ଷ)[:\\s]*(\\d{4})", RegexOption.IGNORE_CASE)
        val match = pattern.find(text)
        return match?.groupValues?.getOrNull(1)
    }
    
    private fun formatDate(dateStr: String): String {
        // Convert various formats to DD-MM-YYYY
        val cleaned = dateStr.replace("/", "-")
        val parts = cleaned.split("-")
        
        return when {
            parts.size == 3 -> {
                val day = parts[0].padStart(2, '0')
                val month = parts[1].padStart(2, '0')
                val year = parts[2]
                "$day-$month-$year"
            }
            parts.size == 1 && dateStr.length == 4 -> {
                // Just year, default to 01-01
                "01-01-$dateStr"
            }
            else -> dateStr
        }
    }
    
    private fun extractGender(text: String): String? {
        val upperText = text.uppercase()
        
        // Look for explicit gender markers
        // Includes Hindi (महिला/पुरुष) and Odia (ମହିଳା/ପୁରୁଷ)
        return when {
            upperText.contains("FEMALE") || text.contains("महिला") || text.contains("ମହିଳା") ||
            Regex("(?:GENDER|SEX|ଲିଙ୍ଗ)[:\\s]*F", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "F"
            
            upperText.contains("MALE") || text.contains("पुरुष") || text.contains("ପୁରୁଷ") ||
            Regex("(?:GENDER|SEX|ଲିଙ୍ଗ)[:\\s]*M", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "M"
            
            else -> {
                // Single letter patterns as fallback
                Regex("\\b[MF]\\b").find(upperText)?.value
            }
        }
    }
    
    private fun extractFatherOrHusbandName(lines: List<String>, fullText: String): Pair<String?, String?>? {
        // Look for S/O, D/O, W/O, C/O patterns
        // Includes Hindi (पुत्र/पुत्री/पत्नी) and Odia (ପୁତ୍ର/ଝିଅ/ସ୍ତ୍ରୀ)
        val relationPatterns = listOf(
            Regex("(?:S/O|Son of|पुत्र|ପୁତ୍ର)[:\\s]*([A-Za-z\\s]+)", RegexOption.IGNORE_CASE),
            Regex("(?:D/O|Daughter of|पुत्री|ଝିଅ)[:\\s]*([A-Za-z\\s]+)", RegexOption.IGNORE_CASE),
            Regex("(?:W/O|Wife of|पत्नी|ସ୍ତ୍ରୀ)[:\\s]*([A-Za-z\\s]+)", RegexOption.IGNORE_CASE),
            Regex("(?:C/O|Care of)[:\\s]*([A-Za-z\\s]+)", RegexOption.IGNORE_CASE)
        )
        
        for ((index, pattern) in relationPatterns.withIndex()) {
            val match = pattern.find(fullText)
            if (match != null) {
                val name = cleanName(match.groupValues.getOrNull(1) ?: "")
                val relationType = when (index) {
                    0 -> "CO"  // S/O
                    1 -> "DO"  // D/O  
                    2 -> "WO"  // W/O
                    3 -> "CO"  // C/O
                    else -> "CO"
                }
                return Pair(name.takeIf { it.isNotBlank() }, relationType)
            }
        }
        
        return null
    }
    
    private fun extractAddress(lines: List<String>, fullText: String): AddressData? {
        // Look for address patterns
        // Includes Hindi (पता) and Odia (ଠିକଣା)
        val addressStart = lines.indexOfFirst { 
            it.uppercase().contains("ADDRESS") || 
            it.contains("पता") ||
            it.contains("ଠିକଣା") ||  // Odia for address
            it.uppercase().contains("HOUSE") ||
            it.uppercase().contains("VILLAGE") ||
            it.uppercase().contains("GRAM") ||
            it.contains("ଗ୍ରାମ")  // Odia for village
        }
        
        // Extract pincode
        val pincodePattern = Regex("\\b[1-9]\\d{5}\\b")
        val pincode = pincodePattern.find(fullText)?.value
        
        // Extract state - includes Odia name for Odisha (ଓଡ଼ିଶା)
        val states = listOf(
            "ANDHRA PRADESH", "ARUNACHAL PRADESH", "ASSAM", "BIHAR", "CHHATTISGARH",
            "GOA", "GUJARAT", "HARYANA", "HIMACHAL PRADESH", "JHARKHAND", "KARNATAKA",
            "KERALA", "MADHYA PRADESH", "MAHARASHTRA", "MANIPUR", "MEGHALAYA", "MIZORAM",
            "NAGALAND", "ODISHA", "PUNJAB", "RAJASTHAN", "SIKKIM", "TAMIL NADU",
            "TELANGANA", "TRIPURA", "UTTAR PRADESH", "UTTARAKHAND", "WEST BENGAL",
            "DELHI", "JAMMU AND KASHMIR", "LADAKH"
        )
        var state = states.find { fullText.uppercase().contains(it) }
        
        // Also check for Odia script state name
        if (state == null && fullText.contains("ଓଡ଼ିଶା")) {
            state = "ODISHA"
        }
        
        // Extract district - look for common district patterns
        // Includes Hindi (जिला) and Odia (ଜିଲ୍ଲା)
        val districtPattern = Regex("(?:DIST(?:RICT)?|जिला|ଜିଲ୍ଲା)[:\\s]*([A-Za-z\\s]+)", RegexOption.IGNORE_CASE)
        val district = districtPattern.find(fullText)?.groupValues?.getOrNull(1)?.trim()
        
        if (pincode != null || state != null || district != null) {
            return AddressData(
                district = district,
                state = state,
                pincode = pincode
            )
        }
        
        return null
    }
}

data class AadhaarOcrResult(
    val aadhaarNumber: String?,
    val name: String?,
    val dateOfBirth: String?,
    val yearOfBirth: String?,
    val gender: String?,
    val fatherOrHusbandName: Pair<String?, String?>?, // (name, relationType)
    val address: AddressData?
) {
    fun toAadhaarQrData(): AadhaarQrData {
        return AadhaarQrData(
            uid = aadhaarNumber ?: "",
            name = name ?: "",
            gender = gender ?: "",
            dateOfBirth = dateOfBirth ?: "",
            yearOfBirth = yearOfBirth ?: "",
            careOf = fatherOrHusbandName?.first ?: "",
            district = address?.district ?: "",
            state = address?.state ?: "",
            pincode = address?.pincode ?: ""
        )
    }
    
    fun hasMinimumData(): Boolean {
        return aadhaarNumber != null || name != null
    }
}

data class AddressData(
    val district: String?,
    val state: String?,
    val pincode: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AadhaarScannerScreen(
    scanTarget: AadhaarScanTarget,
    onScanComplete: (AadhaarScanResult) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }
    
    // Request permission on first launch
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    
    // Scan state
    var scannedData by remember { mutableStateOf<AadhaarOcrResult?>(null) }
    var isAadhaarValid by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Point camera at Aadhaar card") }
    var isProcessing by remember { mutableStateOf(false) }
    var scanCount by remember { mutableStateOf(0) }
    var lastOcrText by remember { mutableStateOf("") }
    
    // Camera provider
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (scanTarget == AadhaarScanTarget.CANDIDATE) 
                                "Scan Candidate Aadhaar" 
                            else 
                                "Scan Nominee Aadhaar",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "OCR Scanner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!hasCameraPermission) {
                // Permission denied UI
                PermissionDeniedContent(
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onCancel = onCancel
                )
            } else {
                // Camera preview with scanner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    CameraPreviewWithOcr(
                        onTextDetected = { ocrText ->
                            if (!isProcessing && ocrText.length > 20) {
                                // Only process if text is substantially different
                                if (ocrText != lastOcrText) {
                                    lastOcrText = ocrText
                                    scanCount++
                                    
                                    val extracted = AadhaarOcrExtractor.extractData(ocrText)
                                    Log.d(TAG, "OCR result: aadhaar=${extracted.aadhaarNumber}, name=${extracted.name}")
                                    
                                    // Update if we found better data
                                    if (extracted.hasMinimumData()) {
                                        val currentAadhaar = scannedData?.aadhaarNumber
                                        val newAadhaar = extracted.aadhaarNumber
                                        
                                        // Prefer valid Aadhaar over invalid
                                        val shouldUpdate = when {
                                            scannedData == null -> true
                                            newAadhaar != null && currentAadhaar == null -> true
                                            newAadhaar != null && AadhaarVerhoeff.validate(newAadhaar) && 
                                                (currentAadhaar == null || !AadhaarVerhoeff.validate(currentAadhaar)) -> true
                                            extracted.name != null && scannedData?.name == null -> true
                                            else -> false
                                        }
                                        
                                        if (shouldUpdate) {
                                            scannedData = extracted
                                            if (newAadhaar != null) {
                                                isAadhaarValid = AadhaarVerhoeff.validate(newAadhaar)
                                            }
                                            statusMessage = when {
                                                newAadhaar != null && isAadhaarValid -> "✓ Valid Aadhaar detected!"
                                                newAadhaar != null -> "Aadhaar number detected"
                                                extracted.name != null -> "Name detected: ${extracted.name}"
                                                else -> "Scanning..."
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onCameraReady = { provider ->
                            cameraProvider = provider
                        }
                    )
                    
                    // Scanning overlay
                    ScannerOverlay()
                    
                    // Scan indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .background(
                                Color.Black.copy(alpha = 0.6f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Scans: $scanCount",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                
                // Bottom controls
                ScannerBottomControls(
                    scanTarget = scanTarget,
                    scannedData = scannedData,
                    isAadhaarValid = isAadhaarValid,
                    statusMessage = statusMessage,
                    onRetry = {
                        scannedData = null
                        isAadhaarValid = false
                        lastOcrText = ""
                        statusMessage = "Point camera at Aadhaar card"
                    },
                    onConfirm = {
                        val result = AadhaarScanResult(
                            aadhaarNumber = scannedData?.aadhaarNumber ?: "",
                            qrData = scannedData?.toAadhaarQrData(),
                            isAadhaarValid = isAadhaarValid
                        )
                        onScanComplete(result)
                    },
                    onCancel = onCancel
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewWithOcr(
    onTextDetected: (String) -> Unit,
    onCameraReady: (ProcessCameraProvider) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    
    val previewView = remember { PreviewView(context) }
    
    // Text recognizer - using Devanagari which supports both English (Latin) and Odia scripts
    // Devanagari recognizer handles: Hindi, Marathi, Sanskrit, and Odia (Oriya) along with Latin script
    val textRecognizer = remember { 
        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build()) 
    }
    
    DisposableEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        
        cameraProviderFuture.addListener({
            val provider = cameraProviderFuture.get()
            onCameraReady(provider)
            
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            
            val imageAnalysis = ImageAnalysis.Builder()
                .setTargetResolution(Size(1280, 720))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            
            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                @androidx.camera.core.ExperimentalGetImage
                val mediaImage = imageProxy.image
                if (mediaImage != null) {
                    val inputImage = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees
                    )
                    
                    textRecognizer.process(inputImage)
                        .addOnSuccessListener { text ->
                            if (text.text.isNotBlank()) {
                                onTextDetected(text.text)
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.e(TAG, "OCR failed: ${e.message}")
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                } else {
                    imageProxy.close()
                }
            }
            
            try {
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                Log.e(TAG, "Camera binding failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
        
        onDispose {
            cameraExecutor.shutdown()
        }
    }
    
    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun ScannerOverlay() {
    val frameWidth = 320.dp
    val frameHeight = 200.dp
    
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Use Canvas to create actual transparent cutout
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(alpha = 0.99f)
        ) {
            val frameWidthPx = frameWidth.toPx()
            val frameHeightPx = frameHeight.toPx()
            val left = (size.width - frameWidthPx) / 2
            val top = (size.height - frameHeightPx) / 2
            
            // Draw semi-transparent overlay
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                size = size
            )
            
            // Clear the scanner area
            drawRoundRect(
                color = Color.Transparent,
                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                size = androidx.compose.ui.geometry.Size(frameWidthPx, frameHeightPx),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f),
                blendMode = androidx.compose.ui.graphics.BlendMode.Clear
            )
        }
        
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Instruction text
            Text(
                text = "Position Aadhaar card here",
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            
            // Scanner frame border
            Box(
                modifier = Modifier
                    .size(frameWidth, frameHeight)
                    .border(
                        width = 3.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp)
                    )
            ) {
                // Corner indicators - White for better visibility
                // Top-left
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(40.dp, 4.dp)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(4.dp, 40.dp)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
                
                // Top-right
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(40.dp, 4.dp)
                        .offset(x = 2.dp, y = (-2).dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(4.dp, 40.dp)
                        .offset(x = 2.dp, y = (-2).dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
                
                // Bottom-left
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(40.dp, 4.dp)
                        .offset(x = (-2).dp, y = 2.dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(4.dp, 40.dp)
                        .offset(x = (-2).dp, y = 2.dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
                
                // Bottom-right
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(40.dp, 4.dp)
                        .offset(x = 2.dp, y = 2.dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(4.dp, 40.dp)
                        .offset(x = 2.dp, y = 2.dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
            }
            
            // Mode indicator icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DocumentScanner,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            
            // Tip text
            Text(
                text = "Keep the card flat and well-lit",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ScannerBottomControls(
    scanTarget: AadhaarScanTarget,
    scannedData: AadhaarOcrResult?,
    isAadhaarValid: Boolean,
    statusMessage: String,
    onRetry: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status message
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when {
                        scannedData?.aadhaarNumber != null && isAadhaarValid -> Icons.Default.CheckCircle
                        scannedData?.aadhaarNumber != null -> Icons.Default.Info
                        scannedData?.name != null -> Icons.Default.Person
                        else -> Icons.Default.CameraAlt
                    },
                    contentDescription = null,
                    tint = when {
                        scannedData?.aadhaarNumber != null && isAadhaarValid -> Color(0xFF4CAF50)
                        scannedData != null -> Color(0xFF2196F3)
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            
            // Scanned data preview
            if (scannedData != null && scannedData.hasMinimumData()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isAadhaarValid) Color(0xFFE8F5E9) else Color(0xFFE3F2FD)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Extracted Data",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isAadhaarValid) Color(0xFF2E7D32) else Color(0xFF1565C0)
                        )
                        
                        scannedData.aadhaarNumber?.let { number ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Aadhaar: ", fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${number.take(4)} ${number.drop(4).take(4)} ${number.takeLast(4)}",
                                    fontWeight = FontWeight.Bold
                                )
                                if (isAadhaarValid) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = "Verified",
                                        tint = Color(0xFF4CAF50),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        
                        scannedData.name?.let { name ->
                            Row {
                                Text("Name: ", fontWeight = FontWeight.Medium)
                                Text(name)
                            }
                        }
                        
                        scannedData.dateOfBirth?.let { dob ->
                            Row {
                                Text("DOB: ", fontWeight = FontWeight.Medium)
                                Text(dob)
                            }
                        }
                        
                        scannedData.gender?.let { gender ->
                            Row {
                                Text("Gender: ", fontWeight = FontWeight.Medium)
                                Text(if (gender == "M") "Male" else "Female")
                            }
                        }
                        
                        scannedData.fatherOrHusbandName?.first?.let { fatherName ->
                            Row {
                                Text("Father/Guardian: ", fontWeight = FontWeight.Medium)
                                Text(fatherName)
                            }
                        }
                        
                        scannedData.address?.let { addr ->
                            if (addr.district != null || addr.state != null || addr.pincode != null) {
                                Row {
                                    Text("Location: ", fontWeight = FontWeight.Medium)
                                    Text(
                                        listOfNotNull(addr.district, addr.state, addr.pincode)
                                            .joinToString(", ")
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Retry/Cancel button
                OutlinedButton(
                    onClick = if (scannedData != null) onRetry else onCancel,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        if (scannedData != null) Icons.Default.Refresh else Icons.Default.Close,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (scannedData != null) "Retry" else "Cancel")
                }
                
                // Confirm button (only show when we have data)
                if (scannedData != null && scannedData.hasMinimumData()) {
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAadhaarValid) Color(0xFF4CAF50) else Color(0xFF2196F3)
                        )
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use This Data", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionDeniedContent(
    onRequestPermission: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Camera Permission Required",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = "To scan Aadhaar cards, we need access to your camera. Please grant camera permission to continue.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Grant Permission")
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        TextButton(onClick = onCancel) {
            Text("Cancel")
        }
    }
}
