package com.mytv.app.ui.navigation

sealed class Screen(val route: String) {
    object Channels : Screen("channels")
    object Player : Screen("player")
    object Settings : Screen("settings")
}
