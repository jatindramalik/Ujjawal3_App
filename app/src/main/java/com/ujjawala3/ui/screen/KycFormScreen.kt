package com.ujjawala3.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    onNavigateToRecords: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val kycData by viewModel.kycData.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val submitMessage by viewModel.submitMessage.collectAsStateWithLifecycle()
    val aadhaarCheckStatus by viewModel.aadhaarCheckStatus.collectAsStateWithLifecycle()
    val isCheckingAadhaar by viewModel.isCheckingAadhaar.collectAsStateWithLifecycle()
    val userEmail by loginViewModel?.email?.collectAsStateWithLifecycle() ?: remember { mutableStateOf("") }

    var showCandidateDatePicker by remember { mutableStateOf(false) }
    var showNomineeDatePicker by remember { mutableStateOf(false) }
    var showRelationDropdown by remember { mutableStateOf(false) }
    
    val candidateDatePickerState = rememberDatePickerState()
    val nomineeDatePickerState = rememberDatePickerState()

    val dateFormatter = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ujjwala 3.0", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onNavigateToRecords) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Submission History"
                        )
                    }
                    loginViewModel?.let { loginVM ->
                        IconButton(onClick = { loginVM.logout(context) }) {
                            Icon(
                                imageVector = Icons.Filled.Logout,
                                contentDescription = "Logout"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Banner with Gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Field KYC Collection",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Swachh Indhan, Behtar Jeevan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            // Description Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFE8F5E9) // Light green background
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = Color(0xFF2E7D32), // Green color
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Collect Know Your Customer (KYC) details for Ujjwala 3.0 candidates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Candidate Information Section
            SectionCard(
                title = "Candidate Information",
                icon = Icons.Filled.Person
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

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
                        shape = RoundedCornerShape(12.dp)
                    )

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

            // Submit Message
            submitMessage?.let { message ->
                val isSuccess = message.contains("successfully", ignoreCase = true)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSuccess) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Error,
                            contentDescription = null,
                            tint = if (isSuccess) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = message,
                            color = if (isSuccess) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.clearForm() },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.submitForm(userEmail) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    enabled = !isSubmitting && !isCheckingAadhaar,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Submit", fontWeight = FontWeight.Bold)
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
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

