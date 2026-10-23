package com.example.kmpdev.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.kmpdev.app.ui.screen.MainScreen
import com.example.kmpdev.app.ui.screen.Router


@Composable
fun App() {
    val navController: NavHostController = rememberNavController()
    Scaffold(
        //topBar = { Text("top bar next") },
        //bottomBar = { Text("bottom bar next") }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = Router.Home.name,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(route = Router.Home.name) {
                MainScreen()
            }
        }

    }
}