package com.app.chatapp.features.auth.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.app.chatapp.core.designsystem.ChatAppTheme

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onNavigateToChatList: () -> Unit
) {
    val username by viewModel.username.collectAsState()
    val isSaved by viewModel.isSaved.collectAsState()

    LaunchedEffect(isSaved) {
        if (isSaved) {
            onNavigateToChatList()
        }
    }

    AuthContent(
        username = username,
        onUsernameChange = viewModel::onUsernameChange,
        onSaveClick = viewModel::saveUsername
    )
}

@Composable
fun AuthContent(
    username: String,
    onUsernameChange: (String) -> Unit,
    onSaveClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Welcome to Bluetooth Messenger",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(32.dp))
            OutlinedTextField(
                value = username,
                onValueChange = onUsernameChange,
                label = { Text("Enter your username") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onSaveClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = username.isNotBlank()
            ) {
                Text("Start Chatting")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AuthContentPreview() {
    ChatAppTheme {
        AuthContent(
            username = "John Doe",
            onUsernameChange = {},
            onSaveClick = {}
        )
    }
}
