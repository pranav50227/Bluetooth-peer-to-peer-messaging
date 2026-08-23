package com.app.chatapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.app.chatapp.core.database.DataStoreManager
import com.app.chatapp.core.designsystem.ChatAppTheme
import com.app.chatapp.navigation.NavGraph
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val dataStoreManager = DataStoreManager(this)
        lifecycleScope.launch {
            dataStoreManager.getOrCreateUserId()
        }

        enableEdgeToEdge()
        setContent {
            val navController = rememberNavController()
            ChatAppTheme {
                NavGraph(
                    navController = navController,
                    dataStoreManager = dataStoreManager
                )
            }
        }
    }
}
