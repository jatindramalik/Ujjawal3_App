package com.ujjawala3.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.filled.OpenInNew
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ujjawala3.R
import com.ujjawala3.data.AadhaarScanTarget
import com.ujjawala3.data.RelationType
import com.ujjawala3.ui.viewmodel.KycViewModel
import com.ujjawala3.ui.viewmodel.LoginViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycFormScreen(
    viewModel: KycViewModel,
    loginViewModel: LoginViewModel? = null,
    onNavigateToRecords: () -> Unit,
    onNavigateToAadhaarScanner: (AadhaarScanTarget) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val kycData by viewModel.kycData.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val submitMessage by viewModel.submitMessage.collectAsStateWithLifecycle()
    val aadhaarCheckStatus by viewModel.aadhaarCheckStatus.collectAsStateWithLifecycle()
    val isCheckingAadhaar by viewModel.isCheckingAadhaar.collectAsStateWithLifecycle()
    val dobValidationError by viewModel.dobValidationError.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val userEmail by loginViewModel?.email?.collectAsStateWithLifecycle() ?: remember { mutableStateOf("") }

    var showCandidateDatePicker by remember { mutableStateOf(false) }
    var showNomineeDatePicker by remember { mutableStateOf(false) }
    var showRelationDropdown by remember { mutableStateOf(false) }
    
    val candidateDatePickerState = rememberDatePickerState()
    val nomineeDatePickerState = rememberDatePickerState()

    val dateFormatter = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())

    Scaffold(
        modifier = modifier,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        )
                ) {
                    TopAppBar(
                        title = { 
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        if (isEditMode) "Edit Record" else "Ujjwala 3.0", 
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        if (isEditMode) "Update KYC Details" else "KYC Collection",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        },
                        actions = {
                            FilledIconButton(
                                onClick = onNavigateToRecords,
                                modifier = Modifier.size(44.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.2f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = "Submission History",
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            loginViewModel?.let { loginVM ->
                                FilledIconButton(
                                    onClick = { loginVM.logout(context) },
                                    modifier = Modifier.size(44.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.2f),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Logout,
                                        contentDescription = "Logout",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
        ) {
            // Ujjwala Yojana Banner Image
            Image(
                painter = painterResource(id = R.drawable.ujjwala_banner),
                contentDescription = "Pradhan Mantri Ujjwala Yojana Banner",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp), // Adjust height as needed
                contentScale = ContentScale.FillWidth
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            // Edit Mode Banner
            if (isEditMode) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0xFF1565C0).copy(alpha = 0.2f)
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFE3F2FD)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1565C0).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = Color(0xFF1565C0),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Editing Record",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0D47A1)
                            )
                            Text(
                                text = "Make changes and tap Update KYC to save",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF1565C0)
                            )
                        }
                    }
                }
            }
            
            // Description Card with beautiful styling
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = Color(0xFF2E7D32).copy(alpha = 0.2f)
                    ),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFE8F5E9)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2E7D32).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Collect Know Your Customer (KYC) details for Ujjwala 3.0 candidates.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1B5E20)
                    )
                }
            }

            // Candidate Information Section
            SectionCard(
                title = "Candidate Information",
                icon = Icons.Filled.Person
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    
                    // Scan Candidate Aadhaar Button
                    AadhaarScanButton(
                        text = "Scan Candidate Aadhaar",
                        onClick = { onNavigateToAadhaarScanner(AadhaarScanTarget.CANDIDATE) }
                    )

                    // Candidate Name
                    OutlinedTextField(
                        value = kycData.candidateName,
                        onValueChange = viewModel::updateCandidateName,
                        label = { Text("Candidate Name *") },
                        leadingIcon = {
                            Icon(Icons.Filled.Person, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Aadhaar Number
                    Column {
                        OutlinedTextField(
                            value = kycData.aadhaarNumber,
                            onValueChange = { 
                                if (it.length <= 12 && it.all { char -> char.isDigit() }) {
                                    viewModel.updateAadhaarNumber(it)
                                }
                            },
                            label = { Text("Aadhaar Number (12 digits) *") },
                            leadingIcon = {
                                Icon(Icons.Filled.Badge, contentDescription = null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = {
                                when {
                                    isCheckingAadhaar -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    aadhaarCheckStatus != null -> {
                                        Icon(
                                            imageVector = if (aadhaarCheckStatus!!.exists) {
                                                Icons.Filled.Warning
                                            } else {
                                                Icons.Filled.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = if (aadhaarCheckStatus!!.exists) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            isError = aadhaarCheckStatus?.exists == true
                        )
                        
                        // Show validation message
                        aadhaarCheckStatus?.let { status ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (status.exists) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (status.exists) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (status.exists) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }
                        
                        // Aadhaar Type Selection (New/Existing)
                        if (kycData.aadhaarNumber.length == 12 && 
                            kycData.aadhaarNumber.all { it.isDigit() } && 
                            aadhaarCheckStatus != null && 
                            !isCheckingAadhaar) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        viewModel.updateAadhaarType("New")
                                    }
                                ) {
                                    Checkbox(
                                        checked = kycData.aadhaarType == "New",
                                        onCheckedChange = { if (it) viewModel.updateAadhaarType("New") }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "New Aadhaar", 
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        viewModel.updateAadhaarType("Existing")
                                    }
                                ) {
                                    Checkbox(
                                        checked = kycData.aadhaarType == "Existing",
                                        onCheckedChange = { if (it) viewModel.updateAadhaarType("Existing") }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "Existing Aadhaar", 
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }

                    // Date of Birth
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = kycData.dateOfBirth,
                            onValueChange = {},
                            label = { Text("Date of Birth (dd-mm-yyyy) *") },
                            leadingIcon = {
                                Icon(Icons.Filled.DateRange, contentDescription = null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            readOnly = true,
                            trailingIcon = {
                                IconButton(onClick = { showCandidateDatePicker = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.DateRange,
                                        contentDescription = "Select Date",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            isError = dobValidationError != null
                        )
                        
                        // Warning message below the field
                        dobValidationError?.let { error ->
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                            )
                        }
                    }

                    // Ration Card Number
                    OutlinedTextField(
                        value = kycData.rationCardNumber,
                        onValueChange = viewModel::updateRationCardNumber,
                        label = { Text("Ration Card Number") },
                        leadingIcon = {
                            Icon(Icons.Filled.CreditCard, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Village/Locality
                    OutlinedTextField(
                        value = kycData.villageLocality,
                        onValueChange = viewModel::updateVillageLocality,
                        label = { Text("Village/Locality *") },
                        leadingIcon = {
                            Icon(Icons.Filled.LocationOn, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Mobile Number
                    OutlinedTextField(
                        value = kycData.mobileNumber,
                        onValueChange = { 
                            if (it.length <= 10 && it.all { char -> char.isDigit() }) {
                                viewModel.updateMobileNumber(it)
                            }
                        },
                        label = { Text("Mobile Number *") },
                        leadingIcon = {
                            Icon(Icons.Filled.Phone, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Nominee Information Section
            SectionCard(
                title = "Nominee Information",
                icon = Icons.Filled.People
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    
                    // Scan Nominee Aadhaar Button
                    AadhaarScanButton(
                        text = "Scan Nominee Aadhaar",
                        onClick = { onNavigateToAadhaarScanner(AadhaarScanTarget.NOMINEE) }
                    )
                    
                    // Nominee Name
                    OutlinedTextField(
                        value = kycData.nomineeName,
                        onValueChange = viewModel::updateNomineeName,
                        label = { Text("Nominee Name *") },
                        leadingIcon = {
                            Icon(Icons.Filled.Person, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Nominee Date of Birth
                    OutlinedTextField(
                        value = kycData.nomineeDateOfBirth,
                        onValueChange = {},
                        label = { Text("Nominee Date of Birth (dd-mm-yyyy) *") },
                        leadingIcon = {
                            Icon(Icons.Filled.DateRange, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { showNomineeDatePicker = true }) {
                                Icon(
                                    imageVector = Icons.Filled.DateRange,
                                    contentDescription = "Select Date",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Nominee Aadhaar Number
                    OutlinedTextField(
                        value = kycData.nomineeAadhaarNumber,
                        onValueChange = { 
                            if (it.length <= 12 && it.all { char -> char.isDigit() }) {
                                viewModel.updateNomineeAadhaarNumber(it)
                            }
                        },
                        label = { Text("Nominee Aadhaar Number (12 digits) *") },
                        leadingIcon = {
                            Icon(Icons.Filled.Badge, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Relation with Candidate
                    ExposedDropdownMenuBox(
                        expanded = showRelationDropdown,
                        onExpandedChange = { showRelationDropdown = !showRelationDropdown },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = kycData.relationWithCandidate.ifEmpty { "Choose" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Relation with Candidate *") },
                            leadingIcon = {
                                Icon(Icons.Filled.Group, contentDescription = null)
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showRelationDropdown) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, true),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = showRelationDropdown,
                            onDismissRequest = { showRelationDropdown = false }
                        ) {
                            RelationType.entries.forEach { relation ->
                                DropdownMenuItem(
                                    text = { Text(relation.displayName) },
                                    onClick = {
                                        viewModel.updateRelationWithCandidate(relation.displayName)
                                        showRelationDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Submit Message with animation
            AnimatedVisibility(
                visible = submitMessage != null,
                enter = fadeIn() + slideInVertically() + expandVertically(),
                exit = fadeOut() + slideOutVertically() + shrinkVertically()
            ) {
                submitMessage?.let { message ->
                    val isSuccess = message.contains("successfully", ignoreCase = true)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(16.dp),
                                ambientColor = if (isSuccess) Color(0xFF4CAF50).copy(alpha = 0.3f) 
                                              else Color(0xFFD32F2F).copy(alpha = 0.3f)
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSuccess) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSuccess) Color(0xFF4CAF50).copy(alpha = 0.2f)
                                        else Color(0xFFD32F2F).copy(alpha = 0.2f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                    contentDescription = null,
                                    tint = if (isSuccess) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = if (isSuccess) "Success!" else "Error",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSuccess) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = message,
                                    color = if (isSuccess) Color(0xFF1B5E20) else Color(0xFFB71C1C),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons with beautiful styling
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Clear/Cancel Button
                OutlinedButton(
                    onClick = { 
                        if (isEditMode) {
                            viewModel.cancelEdit()
                        } else {
                            viewModel.clearForm()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(16.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 2.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEditMode) "Cancel" else "Clear", fontWeight = FontWeight.Bold)
                }

                // Submit Button with gradient
                Button(
                    onClick = { viewModel.submitForm(userEmail) },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(56.dp)
                        .shadow(
                            elevation = if (!isSubmitting && !isCheckingAadhaar) 8.dp else 0.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        ),
                    enabled = !isSubmitting && !isCheckingAadhaar,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEditMode) "Updating..." else "Submitting...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEditMode) "Update KYC" else "Submit KYC", fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Date Pickers
    if (showCandidateDatePicker) {
        DatePickerDialog(
            datePickerState = candidateDatePickerState,
            onDateSelected = { date ->
                viewModel.updateDateOfBirth(dateFormatter.format(date))
                showCandidateDatePicker = false
            },
            onDismiss = { showCandidateDatePicker = false }
        )
    }

    if (showNomineeDatePicker) {
        DatePickerDialog(
            datePickerState = nomineeDatePickerState,
            onDateSelected = { date ->
                viewModel.updateNomineeDateOfBirth(dateFormatter.format(date))
                showNomineeDatePicker = false
            },
            onDismiss = { showNomineeDatePicker = false }
        )
    }
}
}

@Composable
fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            // Header with gradient background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            
            // Content area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    datePickerState: DatePickerState,
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedDate = datePickerState.selectedDateMillis?.let { Date(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "Select Date",
                fontWeight = FontWeight.Bold
            ) 
        },
        text = {
            DatePicker(state = datePickerState)
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedDate?.let { onDateSelected(it) }
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun AadhaarScanButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        ),
        border = ButtonDefaults.outlinedButtonBorder.copy(
            width = 1.5.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.primaryContainer
                )
            )
        )
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

