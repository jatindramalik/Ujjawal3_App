package com.ujjawala3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ujjawala3.data.AadhaarScanResult
import com.ujjawala3.data.AadhaarScanTarget
import com.ujjawala3.ui.screen.AadhaarScannerScreen
import com.ujjawala3.ui.screen.DedupCheckScreen
import com.ujjawala3.ui.screen.DedupWebViewState
import com.ujjawala3.ui.screen.KycFormScreen
import com.ujjawala3.ui.screen.LoginScreen
import com.ujjawala3.ui.screen.RecordsScreen
import com.ujjawala3.ui.theme.Ujjawala30Theme
import com.ujjawala3.ui.viewmodel.KycViewModel
import com.ujjawala3.ui.viewmodel.LoginViewModel
import com.ujjawala3.ui.viewmodel.RecordsViewModel

enum class Screen {
    Form, Records, DedupCheck, AadhaarScanner
}

enum class MainTab(
    val title: String, 
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    KYC("KYC Form", Icons.Filled.Assignment, Icons.Outlined.Assignment),
    DedupCheck("Dedup Check", Icons.Filled.Search, Icons.Outlined.Search)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Ujjawala30Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val loginViewModel: LoginViewModel = viewModel()
                    val kycViewModel: KycViewModel = viewModel()
                    val recordsViewModel: RecordsViewModel = viewModel()
                    
                    // Keep WebView state alive across tab switches
                    val dedupWebViewState = remember { DedupWebViewState() }
                    
                    var currentScreen by remember { mutableStateOf(Screen.Form) }
                                    var selectedTab by remember { mutableIntStateOf(0) }
                                    var currentScanTarget by remember { mutableStateOf<AadhaarScanTarget?>(null) }
                    
                    // Check if user is already logged in
                    LaunchedEffect(Unit) {
                        loginViewModel.checkLoginState(this@MainActivity)
                    }
                    
                    val isLoggedIn by loginViewModel.isLoggedIn.collectAsStateWithLifecycle()
                    val userEmail by loginViewModel.email.collectAsStateWithLifecycle()
                    
                    // Set user email on RecordsViewModel when logged in
                    LaunchedEffect(isLoggedIn, userEmail) {
                        if (isLoggedIn && userEmail.isNotEmpty()) {
                            recordsViewModel.setUserEmail(userEmail)
                        }
                    }
                    
                    if (isLoggedIn) {
                        // Show Records screen separately (full screen without tabs)
                        if (currentScreen == Screen.Records) {
                            RecordsScreen(
                                viewModel = recordsViewModel,
                                onNavigateBack = { currentScreen = Screen.Form },
                                onEditRecord = { record ->
                                    // Load record into KYC form for editing
                                    kycViewModel.loadRecordForEdit(record)
                                    // Navigate back to form
                                    currentScreen = Screen.Form
                                    selectedTab = 0
                                }
                            )
                        } else if (currentScreen == Screen.AadhaarScanner && currentScanTarget != null) {
                            // Aadhaar Scanner Screen
                            AadhaarScannerScreen(
                                scanTarget = currentScanTarget!!,
                                onScanComplete = { scanResult ->
                                    // Process the scan result
                                    kycViewModel.processScanResult(currentScanTarget!!, scanResult)
                                    // Navigate back to form
                                    currentScreen = Screen.Form
                                    currentScanTarget = null
                                },
                                onCancel = {
                                    currentScreen = Screen.Form
                                    currentScanTarget = null
                                }
                            )
                        } else {
                            // Main screen with tabs
                            Scaffold(
                                bottomBar = {
                                    BeautifulBottomBar(
                                        selectedTab = selectedTab,
                                        onTabSelected = { selectedTab = it }
                                    )
                                }
                            ) { innerPadding ->
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(300)) togetherWith
                                                fadeOut(animationSpec = tween(300))
                                    },
                                    label = "tab_transition"
                                ) { tab ->
                                    when (tab) {
                                        0 -> {
                                            KycFormScreen(
                                                viewModel = kycViewModel,
                                                loginViewModel = loginViewModel,
                                                onNavigateToRecords = { currentScreen = Screen.Records },
                                                onNavigateToAadhaarScanner = { target ->
                                                    currentScanTarget = target
                                                    currentScreen = Screen.AadhaarScanner
                                                },
                                                modifier = Modifier.padding(innerPadding)
                                            )
                                        }
                                        1 -> {
                                            DedupCheckScreen(
                                                webViewState = dedupWebViewState,
                                                modifier = Modifier.padding(innerPadding)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LoginScreen(
                            viewModel = loginViewModel,
                            onLoginSuccess = { /* Handled by LaunchedEffect in LoginScreen */ }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BeautifulBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            ),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEachIndexed { index, tab ->
                val isSelected = selectedTab == index
                val animatedWeight by animateFloatAsState(
                    targetValue = if (isSelected) 1.5f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "weight"
                )
                
                Box(
                    modifier = Modifier
                        .weight(animatedWeight)
                        .height(56.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .then(
                            if (isSelected) {
                                Modifier.background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onTabSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.title,
                            modifier = Modifier.size(if (isSelected) 26.dp else 24.dp),
                            tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally()
                        ) {
                            Row {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tab.title,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}