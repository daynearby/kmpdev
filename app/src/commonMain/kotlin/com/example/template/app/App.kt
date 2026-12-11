package com.example.template.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.template.app.ui.screen.Router
import com.example.template.home.ui.HomeScreen
import com.example.template.player.ui.PlayerScreen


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
        ) {
            composable(route = Router.Home.name) {
                // 首页沿用 Scaffold 的安全区 padding；
                // 播放器页需要铺满全屏（自绘沉浸式控制层），因此padding下沉到页面内部
                Box(modifier = Modifier.padding(innerPadding)) {
                    HomeScreen(onOpenPlayer = { navController.navigate(Router.Player.name) })
                }
            }
            composable(route = Router.Player.name) {
                PlayerScreen(onBack = { navController.popBackStack() })
            }
        }

    }
}