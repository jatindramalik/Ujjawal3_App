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
import com.ujjawala3.ui.theme.Ujjawala30Theme
import com.ujjawala3.ui.viewmodel.KycViewModel
import com.ujjawala3.ui.viewmodel.LoginViewModel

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
                    
                    // Check if user is already logged in
                    LaunchedEffect(Unit) {
                        loginViewModel.checkLoginState(this@MainActivity)
                    }
                    
                    val isLoggedIn by loginViewModel.isLoggedIn.collectAsStateWithLifecycle()
                    
                    if (isLoggedIn) {
                        KycFormScreen(
                            viewModel = kycViewModel,
                            loginViewModel = loginViewModel
                        )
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