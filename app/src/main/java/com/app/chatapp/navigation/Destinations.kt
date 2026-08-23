package com.app.chatapp.navigation

sealed class Screen(val route: String) {
    object Auth : Screen("auth")
    object ChatList : Screen("chat_list")
    object ChatRoom : Screen("chat_room/{deviceId}") {
        fun createRoute(deviceId: String) = "chat_room/$deviceId"
    }
    object Profile : Screen("profile")
}
