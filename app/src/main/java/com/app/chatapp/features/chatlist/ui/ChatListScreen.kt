package com.app.chatapp.features.chatlist.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.unit.dp

import androidx.compose.ui.tooling.preview.Preview
import com.app.chatapp.core.designsystem.ChatAppTheme
import com.app.chatapp.domain.model.BluetoothDeviceDomain
import com.app.chatapp.domain.model.ChatMessage
import com.app.chatapp.domain.model.ConnectionState

@Composable
fun ChatListScreen(
    viewModel: ChatListViewModel,
    onChatClick: (String) -> Unit,
    onProfileClick: () -> Unit
) {
    val scannedDevices by viewModel.scannedDevices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val lastMessages by viewModel.lastMessages.collectAsState()
    val pairingRequest by viewModel.pairingRequest.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()

    ChatListContent(
        userId = viewModel.userId,
        scannedDevices = scannedDevices,
        isScanning = isScanning,
        lastMessages = lastMessages,
        pairingRequest = pairingRequest,
        isConnected = isConnected,
        connectionState = connectionState,
        onStartDiscovery = { viewModel.startScanning() },
        onConnectToDevice = { viewModel.connectToDevice(it) },
        onAcceptPairing = { viewModel.acceptPairing() },
        onRejectPairing = { viewModel.rejectPairing() },
        onChatClick = onChatClick,
        onProfileClick = onProfileClick
    )
}

@Composable
fun ChatListContent(
    userId: String,
    scannedDevices: List<BluetoothDeviceDomain>,
    isScanning: Boolean,
    lastMessages: List<ChatMessage>,
    pairingRequest: BluetoothDeviceDomain?,
    isConnected: Boolean,
    connectionState: ConnectionState,
    onStartDiscovery: () -> Unit,
    onConnectToDevice: (BluetoothDeviceDomain) -> Unit,
    onAcceptPairing: () -> Unit,
    onRejectPairing: () -> Unit,
    onChatClick: (String) -> Unit,
    onProfileClick: () -> Unit
) {
    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_ADVERTISE
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            val allGranted = permissions.values.all { it }
            if (allGranted) {
                onStartDiscovery()
            }
        }
    )

    // Pairing Request Dialog
    pairingRequest?.let { device ->
        AlertDialog(
            onDismissRequest = onRejectPairing,
            title = { Text("Pairing Request") },
            text = { Text("Device ${device.name} wants to pair with you. Do you want to accept?") },
            confirmButton = {
                Button(onClick = onAcceptPairing) {
                    Text("Pair")
                }
            },
            dismissButton = {
                TextButton(onClick = onRejectPairing) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Chats", style = MaterialTheme.typography.headlineMedium)
            Row {
                IconButton(onClick = onProfileClick) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Profile"
                    )
                }
                Button(
                    onClick = {
                        permissionLauncher.launch(permissionsToRequest)
                    },
                    enabled = !isScanning
                ) {
                    Text(if (isScanning) "Scanning..." else "Find Devices")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (lastMessages.isNotEmpty()) {
            Text(text = "Recent Chats", style = MaterialTheme.typography.titleMedium)
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(lastMessages) { message ->
                    val isMe = message.senderId == userId
                    val otherId = if (isMe) message.receiverId else message.senderId
                    val displayName = if (isMe) message.receiverName else message.senderName
                    
                    DeviceItem(
                        device = BluetoothDeviceDomain(name = displayName, address = otherId),
                        onClick = { onChatClick(otherId) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(text = "Available Devices", style = MaterialTheme.typography.titleMedium)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(scannedDevices) { device ->
                DeviceItem(
                    device = device,
                    onClick = { onConnectToDevice(device) }
                )
            }
        }

        if (isConnected) {
            Text(
                text = "Connected!",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        } else if (connectionState == ConnectionState.CONNECTING) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp).padding(top = 8.dp)
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ChatListScreenPreview() {
    ChatAppTheme {
        ChatListContent(
            userId = "me",
            scannedDevices = listOf(
                BluetoothDeviceDomain("Google Pixel 7", "AA:BB:CC:DD:EE:FF"),
                BluetoothDeviceDomain("Samsung Galaxy S23", "11:22:33:44:55:66")
            ),
            isScanning = false,
            lastMessages = listOf(
                ChatMessage(
                    id = "1",
                    senderId = "other_id",
                    senderName = "Other User",
                    receiverId = "me",
                    receiverName = "Me",
                    content = "Hey, are you free?",
                    timestamp = System.currentTimeMillis(),
                    fileUri = null,
                    fileName = null,
                    type = com.app.chatapp.domain.model.MessageType.TEXT
                )
            ),
            pairingRequest = null,
            isConnected = false,
            connectionState = ConnectionState.DISCONNECTED,
            onStartDiscovery = {},
            onConnectToDevice = {},
            onAcceptPairing = {},
            onRejectPairing = {},
            onChatClick = {},
            onProfileClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PairingRequestPreview() {
    ChatAppTheme {
        ChatListContent(
            userId = "me",
            scannedDevices = emptyList(),
            isScanning = false,
            lastMessages = emptyList(),
            pairingRequest = BluetoothDeviceDomain("MacBook Pro", "77:88:99:00:11:22"),
            isConnected = false,
            connectionState = ConnectionState.DISCONNECTED,
            onStartDiscovery = {},
            onConnectToDevice = {},
            onAcceptPairing = {},
            onRejectPairing = {},
            onChatClick = {},
            onProfileClick = {}
        )
    }
}
