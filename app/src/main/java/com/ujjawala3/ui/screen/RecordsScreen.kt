package com.ujjawala3.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ujjawala3.data.KycData
import com.ujjawala3.ui.viewmodel.RecordsState
import com.ujjawala3.ui.viewmodel.RecordsViewModel
import com.ujjawala3.ui.viewmodel.SearchType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    viewModel: RecordsViewModel,
    onNavigateBack: () -> Unit,
    onEditRecord: (KycData) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchType by viewModel.searchType.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var recordToDelete by remember { mutableStateOf<KycData?>(null) }

    LaunchedEffect(Unit) {
        viewModel.fetchRecords()
    }

    // Delete confirmation dialog
    if (showDeleteDialog && recordToDelete != null) {
        AlertDialog(
            onDismissRequest = { 
                showDeleteDialog = false
                recordToDelete = null
            },
            title = { Text("Delete Record") },
            text = { 
                Text("Are you sure you want to delete the record for ${recordToDelete?.candidateName}?") 
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        recordToDelete?.rowIndex?.let { viewModel.deleteRecord(it) }
                        showDeleteDialog = false
                        recordToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showDeleteDialog = false
                    recordToDelete = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Submission History", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.fetchRecords() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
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
        ) {
            // Search Section
            SearchSection(
                searchQuery = searchQuery,
                searchType = searchType,
                onQueryChange = { viewModel.updateSearchQuery(it) },
                onSearchTypeChange = { viewModel.updateSearchType(it) }
            )

            // Content
            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is RecordsState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    is RecordsState.Success -> {
                        if (state.records.isEmpty()) {
                            if (searchQuery.isNotEmpty()) {
                                NoSearchResultsView(searchQuery, searchType)
                            } else {
                                EmptyRecordsView()
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(state.records.reversed()) { record ->
                                    RecordItem(
                                        record = record,
                                        onEditClick = { onEditRecord(record) },
                                        onDeleteClick = {
                                            recordToDelete = record
                                            showDeleteDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                    is RecordsState.Error -> {
                        ErrorView(state.message) { viewModel.fetchRecords() }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchSection(
    searchQuery: String,
    searchType: SearchType,
    onQueryChange: (String) -> Unit,
    onSearchTypeChange: (SearchType) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Search Type Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = searchType == SearchType.NAME,
                onClick = { onSearchTypeChange(SearchType.NAME) },
                label = { Text("By Name") },
                leadingIcon = {
                    if (searchType == SearchType.NAME) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
            FilterChip(
                selected = searchType == SearchType.AADHAAR,
                onClick = { onSearchTypeChange(SearchType.AADHAAR) },
                label = { Text("By Aadhaar") },
                leadingIcon = {
                    if (searchType == SearchType.AADHAAR) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            Icons.Default.Badge,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Search TextField
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    if (searchType == SearchType.NAME) "Search by name..."
                    else "Search by Aadhaar number..."
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search")
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (searchType == SearchType.AADHAAR)
                    KeyboardType.Number else KeyboardType.Text,
                imeAction = ImeAction.Search
            ),
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
private fun NoSearchResultsView(searchQuery: String, searchType: SearchType) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No results found",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "No records match \"$searchQuery\" in ${if (searchType == SearchType.NAME) "name" else "Aadhaar"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Helper function to format date from various formats to dd-MM-yyyy
private fun formatDate(dateString: String): String {
    if (dateString.isBlank()) return ""
    
    // If already in dd-MM-yyyy or dd-mm-yyyy format, return as-is
    if (dateString.matches(Regex("\\d{2}-\\d{2}-\\d{4}"))) {
        return dateString
    }
    
    // Handle JavaScript Date format like "Thu Apr 01 1999 00:00:00 GMT+0530 (India Standard Time)"
    // or "Tue Jan 06 2004 00:00:00 GMT+0530 (India Standard Time)"
    try {
        val months = mapOf(
            "Jan" to "01", "Feb" to "02", "Mar" to "03", "Apr" to "04",
            "May" to "05", "Jun" to "06", "Jul" to "07", "Aug" to "08",
            "Sep" to "09", "Oct" to "10", "Nov" to "11", "Dec" to "12"
        )
        
        // Pattern: "Day Mon DD YYYY ..."
        val parts = dateString.split(" ")
        if (parts.size >= 4) {
            val month = months[parts[1]] ?: return dateString
            val day = parts[2].padStart(2, '0')
            val year = parts[3]
            return "$day-$month-$year"
        }
    } catch (e: Exception) {
        // If parsing fails, return original
    }
    
    return dateString
}

// Helper function to check if a status value is positive (green) or pending (orange)
private fun isPositiveStatus(value: String): Boolean {
    val positiveValues = listOf("y", "yes", "done", "verified", "complete", "completed", "true", "1")
    return positiveValues.contains(value.lowercase().trim())
}

@Composable
fun RecordItem(
    record: KycData,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    val formattedDob = formatDate(record.dateOfBirth)
    val formattedNomineeDob = formatDate(record.nomineeDateOfBirth)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // ===== CANDIDATE SECTION =====
            // Header with Name and Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = record.candidateName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit Record",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Aadhaar Number
            InfoRow(
                icon = Icons.Default.Badge,
                label = "Aadhaar",
                value = record.aadhaarNumber,
                iconTint = MaterialTheme.colorScheme.secondary
            )
            
            // Date of Birth
            InfoRow(
                icon = Icons.Default.CalendarMonth,
                label = "DOB",
                value = formattedDob
            )
            
            // Ration Card Number
            if (record.rationCardNumber.isNotEmpty()) {
                InfoRow(
                    icon = Icons.Default.CreditCard,
                    label = "Ration Card",
                    value = record.rationCardNumber
                )
            }
            
            // Village/Locality
            if (record.villageLocality.isNotEmpty()) {
                InfoRow(
                    icon = Icons.Default.LocationOn,
                    label = "Village",
                    value = record.villageLocality,
                    iconTint = MaterialTheme.colorScheme.primary
                )
            }
            
            // Mobile Number
            if (record.mobileNumber.isNotEmpty()) {
                InfoRow(
                    icon = Icons.Default.Phone,
                    label = "Mobile",
                    value = record.mobileNumber,
                    iconTint = MaterialTheme.colorScheme.tertiary
                )
            }
            
            // Aadhaar Type chip
            if (record.aadhaarType.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    StatusChip(
                        label = record.aadhaarType,
                        isPositive = record.aadhaarType == "New"
                    )
                }
            }
            
            // ===== NOMINEE SECTION =====
            if (record.nomineeName.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                
                // Nominee Header
                Text(
                    text = "Nominee Details",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                
                // Nominee Name
                InfoRow(
                    icon = Icons.Default.PersonOutline,
                    label = "Name",
                    value = record.nomineeName,
                    iconTint = MaterialTheme.colorScheme.secondary
                )
                
                // Nominee Aadhaar
                if (record.nomineeAadhaarNumber.isNotEmpty()) {
                    InfoRow(
                        icon = Icons.Default.Badge,
                        label = "Aadhaar",
                        value = record.nomineeAadhaarNumber
                    )
                }
                
                // Nominee DOB
                if (formattedNomineeDob.isNotEmpty()) {
                    InfoRow(
                        icon = Icons.Default.CalendarMonth,
                        label = "DOB",
                        value = formattedNomineeDob
                    )
                }
                
                // Relation with Candidate
                if (record.relationWithCandidate.isNotEmpty()) {
                    InfoRow(
                        icon = Icons.Default.FamilyRestroom,
                        label = "Relation",
                        value = record.relationWithCandidate,
                        iconTint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            
            // ===== SUBMISSION INFO =====
            if (record.submittedBy.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                
                InfoRow(
                    icon = Icons.Default.Email,
                    label = "Submitted By",
                    value = record.submittedBy,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // ===== BACKEND STATUS SECTION =====
            // Always show this section to display status info
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            
            // Status Header
            Text(
                text = "Status",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            
            // Status chips row - always show with default "Pending" if empty
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // eKYC Flag
                StatusChip(
                    label = "eKYC: ${record.ekycFlag.ifEmpty { "Pending" }}",
                    isPositive = isPositiveStatus(record.ekycFlag)
                )
                
                // SV Flag
                StatusChip(
                    label = "SV: ${record.svFlag.ifEmpty { "Pending" }}",
                    isPositive = isPositiveStatus(record.svFlag)
                )
                
                // Mobile No (number field)
                StatusChip(
                    label = "Mobile: ${record.number.ifEmpty { "Pending" }}",
                    isPositive = isPositiveStatus(record.number)
                )
            }
            
            // Relationship ID
            InfoRow(
                icon = Icons.Default.Numbers,
                label = "Relationship ID",
                value = record.relationshipId.ifEmpty { "-" }
            )
            
            // Installation
            InfoRow(
                icon = Icons.Default.Engineering,
                label = "Installation",
                value = record.installation.ifEmpty { "-" },
                iconTint = MaterialTheme.colorScheme.secondary
            )
            
            // Remarks
            InfoRow(
                icon = Icons.Default.Comment,
                label = "Remarks",
                value = record.remarks.ifEmpty { "-" },
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun StatusChip(
    label: String,
    isPositive: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isPositive) {
            Color(0xFF4CAF50).copy(alpha = 0.15f)
        } else {
            Color(0xFFFF9800).copy(alpha = 0.15f)
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isPositive) Icons.Default.CheckCircle else Icons.Default.Verified,
                contentDescription = null,
                tint = if (isPositive) Color(0xFF4CAF50) else Color(0xFFFF9800),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPositive) Color(0xFF2E7D32) else Color(0xFFF57C00),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun EmptyRecordsView() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("No records found", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}

