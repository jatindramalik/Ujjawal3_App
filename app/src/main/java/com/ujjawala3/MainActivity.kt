package com.ujjawala3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ujjawala3.ui.screen.KycFormScreen
import com.ujjawala3.ui.screen.LoginScreen
import com.ujjawala3.ui.screen.RecordsScreen
import com.ujjawala3.ui.theme.Ujjawala30Theme
import com.ujjawala3.ui.viewmodel.KycViewModel
import com.ujjawala3.ui.viewmodel.LoginViewModel
import com.ujjawala3.ui.viewmodel.RecordsViewModel

enum class Screen {
    Form, Records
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
                    
                    var currentScreen by remember { mutableStateOf(Screen.Form) }
                    
                    // Check if user is already logged in
                    LaunchedEffect(Unit) {
                        loginViewModel.checkLoginState(this@MainActivity)
                    }
                    
                    val isLoggedIn by loginViewModel.isLoggedIn.collectAsStateWithLifecycle()
                    
                    if (isLoggedIn) {
                        when (currentScreen) {
                            Screen.Form -> {
                                KycFormScreen(
                                    viewModel = kycViewModel,
                                    loginViewModel = loginViewModel,
                                    onNavigateToRecords = { currentScreen = Screen.Records }
                                )
                            }
                            Screen.Records -> {
                                RecordsScreen(
                                    viewModel = recordsViewModel,
                                    onNavigateBack = { currentScreen = Screen.Form }
                                )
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