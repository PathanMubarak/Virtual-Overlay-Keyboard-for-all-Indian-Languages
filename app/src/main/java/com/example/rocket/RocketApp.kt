package com.example.rocket.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun RocketApp() {
    val navController = rememberNavController()

    Surface(color = MaterialTheme.colorScheme.background) {
        NavHost(navController = navController, startDestination = "language") {

            composable("language") {
                LanguageSelectionScreen { lang ->
                    navController.navigate("keyboard/$lang")
                }
            }

            composable("keyboard/{lang}") { backStack ->
                val lang = backStack.arguments?.getString("lang") ?: "English"
                KeyboardScreen(language = lang) {
                    navController.popBackStack()
                }
            }
        }
    }
}
