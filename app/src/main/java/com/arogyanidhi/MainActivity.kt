package com.arogyanidhi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.arogyanidhi.auth.AuthViewModel
import com.arogyanidhi.ui.screens.DocumentGuideScreen
import com.arogyanidhi.ui.screens.HospitalListScreen
import com.arogyanidhi.ui.screens.LoginScreen
import com.arogyanidhi.ui.screens.QuizScreen
import com.arogyanidhi.ui.screens.ResultScreen
import com.arogyanidhi.ui.theme.ArogyaNidhiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ArogyaNidhiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val mainViewModel: MainViewModel = viewModel()
                    val authViewModel: AuthViewModel = viewModel()
                    val authState by authViewModel.uiState.collectAsState()
                    val hasSavedResults by mainViewModel.hasSavedResults.collectAsState()
                    val isInitialLoading by mainViewModel.isInitialLoading.collectAsState()

                    // Determine start destination only once to avoid NavHost recreation
                    val startDestination = remember {
                        if (authViewModel.uiState.value.isLoggedIn) "quiz" else "login"
                    }

                    val userEmail = authViewModel.uiState.value.let {
                        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email ?: ""
                    }

                    val onLogout: () -> Unit = {
                        authViewModel.signOut()
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }

                    // Show a brief loading spinner while checking for saved results
                    if (isInitialLoading && authState.isLoggedIn) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    NavHost(navController = navController, startDestination = startDestination) {
                        composable("login") {
                            LoginScreen(authViewModel = authViewModel)
                        }
                        composable("quiz") {
                            QuizScreen(
                                onNavigateToResult = {
                                    navController.navigate("result")
                                },
                                viewModel = mainViewModel,
                                onLogout = onLogout
                            )
                        }
                        composable("result") {
                            ResultScreen(
                                viewModel = mainViewModel,
                                onNavigateToDocs = { navController.navigate("docs") },
                                onNavigateToHospitals = { navController.navigate("hospitals") },
                                onBack = {
                                    // Go back to quiz
                                    mainViewModel.clearSavedResults()
                                    navController.navigate("quiz") {
                                        popUpTo("quiz") { inclusive = true }
                                    }
                                },
                                userEmail = userEmail,
                                onLogout = onLogout
                            )
                        }
                        composable("docs") {
                            DocumentGuideScreen(
                                viewModel = mainViewModel,
                                onBack = { navController.popBackStack() },
                                userEmail = userEmail,
                                onLogout = onLogout
                            )
                        }
                        composable("hospitals") {
                            HospitalListScreen(
                                viewModel = mainViewModel,
                                onBack = { navController.popBackStack() },
                                userEmail = userEmail,
                                onLogout = onLogout
                            )
                        }
                    }

                    // Navigate reactively when auth state changes
                    LaunchedEffect(authState.isLoggedIn) {
                        if (authState.isLoggedIn && navController.currentDestination?.route == "login") {
                            navController.navigate("quiz") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                        if (!authState.isLoggedIn && navController.currentDestination?.route != "login") {
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }

                    // Auto-navigate to results if saved schemes exist (after initial load completes)
                    LaunchedEffect(hasSavedResults, isInitialLoading) {
                        if (!isInitialLoading && hasSavedResults && navController.currentDestination?.route == "quiz") {
                            navController.navigate("result") {
                                popUpTo("quiz") { inclusive = true }
                            }
                        }
                    }
                }
            }
        }
    }
}
