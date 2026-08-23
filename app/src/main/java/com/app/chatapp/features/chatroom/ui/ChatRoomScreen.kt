package com.app.chatapp.features.chatroom.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.app.chatapp.domain.model.ChatMessage
import com.app.chatapp.domain.model.MessageType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.ui.tooling.preview.Preview
import com.app.chatapp.core.designsystem.ChatAppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    deviceId: String,
    viewModel: ChatRoomViewModel,
    onBack: () -> Unit
) {
    val messages by viewModel.messages.collectAsState()
    val connectedDevice by viewModel.connectedDevice.collectAsState()
    val userId = viewModel.userId

    val displayTitle = if (connectedDevice?.address == deviceId) {
        connectedDevice?.name ?: deviceId
    } else {
        deviceId
    }

    ChatRoomContent(
        deviceId = displayTitle,
        messages = messages,
        userId = userId,
        onBack = onBack,
        onSendMessage = { content, fileUri, fileName, type ->
            viewModel.sendMessage(content, fileUri, fileName, type)
        },
        onSendTextMessage = { viewModel.sendMessage(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomContent(
    deviceId: String,
    messages: List<ChatMessage>,
    userId: String,
    onBack: () -> Unit,
    onSendMessage: (String?, String?, String?, MessageType) -> Unit,
    onSendTextMessage: (String) -> Unit
) {
    var textState by remember { mutableStateOf("") }
    val context = LocalContext.current

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val contentResolver = context.contentResolver
            val fileName = it.lastPathSegment ?: "File"
            val tempFile = java.io.File(context.cacheDir, fileName)
            
            try {
                contentResolver.openInputStream(it)?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                
                val mimeType = contentResolver.getType(it)
                val type = when {
                    mimeType?.startsWith("image/") == true -> MessageType.IMAGE
                    mimeType?.startsWith("video/") == true -> MessageType.VIDEO
                    mimeType == "application/pdf" -> MessageType.PDF
                    else -> MessageType.OTHER
                }
                
                onSendMessage(null, tempFile.absolutePath, fileName, type)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chat: $deviceId") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            BottomAppBar {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { filePickerLauncher.launch("*/*") }) {
                        Icon(Icons.Default.Add, contentDescription = "Attach File")
                    }
                    TextField(
                        value = textState,
                        onValueChange = { textState = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Type a message...") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                    IconButton(onClick = {
                        if (textState.isNotBlank()) {
                            onSendTextMessage(textState)
                            textState = ""
                        }
                    }) {
                        Icon(Icons.Default.Send, contentDescription = "Send")
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            reverseLayout = false
        ) {
            items(messages) { message ->
                MessageBubble(message = message, currentUserId = userId)
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    currentUserId: String
) {
    val isMe = message.senderId == currentUserId
    val alignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleColor = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val textColor = if (isMe) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = alignment
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(bubbleColor)
                .padding(8.dp)
                .widthIn(max = 280.dp)
        ) {
            if (message.type == MessageType.TEXT) {
                Text(
                    text = message.content ?: "",
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else if (message.type == MessageType.IMAGE && message.fileUri != null) {
                AsyncImage(
                    model = message.fileUri,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = textColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = message.fileName ?: "File",
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            
            Text(
                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ChatRoomScreenPreview() {
    ChatAppTheme {
        ChatRoomContent(
            deviceId = "Pixel 7",
            messages = listOf(
                ChatMessage(
                    id = "1",
                    senderId = "me",
                    senderName = "Me",
                    receiverId = "Pixel 7",
                    receiverName = "Pixel 7",
                    content = "Hello there!",
                    timestamp = System.currentTimeMillis() - 60000,
                    type = MessageType.TEXT,
                    fileUri = null,
                    fileName = null
                ),
                ChatMessage(
                    id = "2",
                    senderId = "Pixel 7",
                    senderName = "Pixel 7",
                    receiverId = "me",
                    receiverName = "Me",
                    content = "Hi! How are you?",
                    timestamp = System.currentTimeMillis() - 30000,
                    type = MessageType.TEXT,
                    fileUri = null,
                    fileName = null
                ),
                ChatMessage(
                    id = "3",
                    senderId = "me",
                    senderName = "Me",
                    receiverId = "Pixel 7",
                    receiverName = "Pixel 7",
                    content = "Check out this file.",
                    timestamp = System.currentTimeMillis(),
                    type = MessageType.PDF,
                    fileUri = null,
                    fileName = "Project_Report.pdf"
                )
            ),
            userId = "me",
            onBack = {},
            onSendMessage = { _, _, _, _ -> },
            onSendTextMessage = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MessageBubbleMePreview() {
    ChatAppTheme {
        MessageBubble(
            message = ChatMessage(
                id = "1",
                senderId = "me",
                senderName = "Me",
                receiverId = "them",
                receiverName = "Them",
                content = "This is my message",
                timestamp = System.currentTimeMillis(),
                type = MessageType.TEXT,
                fileUri = null,
                fileName = null
            ),
            currentUserId = "me"
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MessageBubbleThemPreview() {
    ChatAppTheme {
        MessageBubble(
            message = ChatMessage(
                id = "1",
                senderId = "them",
                senderName = "Them",
                receiverId = "me",
                receiverName = "Me",
                content = "This is their message",
                timestamp = System.currentTimeMillis(),
                type = MessageType.TEXT,
                fileUri = null,
                fileName = null
            ),
            currentUserId = "me"
        )
    }
}
