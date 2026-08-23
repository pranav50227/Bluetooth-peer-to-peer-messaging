package com.app.chatapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.app.chatapp.core.database.ChatDatabase
import com.app.chatapp.core.database.DataStoreManager
import com.app.chatapp.data.repository.AndroidBluetoothController
import com.app.chatapp.data.repository.ChatRepositoryImpl
import com.app.chatapp.features.auth.ui.AuthScreen
import com.app.chatapp.features.auth.ui.AuthViewModel
import com.app.chatapp.features.chatlist.ui.ChatListScreen
import com.app.chatapp.features.chatlist.ui.ChatListViewModel
import com.app.chatapp.features.chatroom.ui.ChatRoomScreen
import com.app.chatapp.features.chatroom.ui.ChatRoomViewModel
import com.app.chatapp.features.profile.ui.ProfileScreen
import com.app.chatapp.features.profile.ui.ProfileViewModel

@Composable
fun NavGraph(
    navController: NavHostController,
    dataStoreManager: DataStoreManager
) {
    val context = LocalContext.current
    val database = ChatDatabase.getDatabase(context)
    val userId by dataStoreManager.userId.collectAsState(initial = null)
    val username by dataStoreManager.username.collectAsState(initial = null)

    val bluetoothController = remember(userId, username) {
        if (userId != null && username != null) {
            AndroidBluetoothController(context, userId!!, username!!)
        } else {
            null
        }
    }

    val repository = remember(bluetoothController) {
        if (bluetoothController != null) {
            ChatRepositoryImpl(context, database.messageDao, dataStoreManager, bluetoothController)
        } else {
            null
        }
    }

    // Start server to listen for incoming connections
    LaunchedEffect(bluetoothController) {
        bluetoothController?.startBluetoothServer()
    }

    NavHost(
        navController = navController,
        startDestination = if (username == null) Screen.Auth.route else Screen.ChatList.route
    ) {
        composable(Screen.Auth.route) {
            val authViewModel: AuthViewModel = viewModel(
                factory = GenericViewModelFactory {
                    AuthViewModel(dataStoreManager)
                }
            )
            AuthScreen(
                viewModel = authViewModel,
                onNavigateToChatList = {
                    navController.navigate(Screen.ChatList.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.ChatList.route) {
            if (repository != null && bluetoothController != null) {
                val chatListViewModel: ChatListViewModel = viewModel(
                    factory = GenericViewModelFactory {
                        ChatListViewModel(userId!!, repository, bluetoothController)
                    }
                )
                ChatListScreen(
                    viewModel = chatListViewModel,
                    onChatClick = { deviceId ->
                        navController.navigate(Screen.ChatRoom.createRoute(deviceId))
                    },
                    onProfileClick = {
                        navController.navigate(Screen.Profile.route)
                    }
                )
            }
        }
        composable(Screen.ChatRoom.route) { backStackEntry ->
            val deviceId = backStackEntry.arguments?.getString("deviceId") ?: ""
            if (repository != null && bluetoothController != null) {
                val chatRoomViewModel: ChatRoomViewModel = viewModel(
                    factory = GenericViewModelFactory {
                        ChatRoomViewModel(repository, bluetoothController, userId ?: "", username ?: "Me", deviceId)
                    }
                )
                ChatRoomScreen(
                    deviceId = deviceId,
                    viewModel = chatRoomViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable(Screen.Profile.route) {
            val profileViewModel: ProfileViewModel = viewModel(
                factory = GenericViewModelFactory {
                    ProfileViewModel(dataStoreManager)
                }
            )
            ProfileScreen(
                viewModel = profileViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

class GenericViewModelFactory<T : androidx.lifecycle.ViewModel>(
    private val creator: () -> T
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return creator() as T
    }
}
