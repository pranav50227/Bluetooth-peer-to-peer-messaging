package com.app.chatapp.features.chatroom.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.chatapp.domain.model.ChatMessage
import com.app.chatapp.domain.model.MessageType
import com.app.chatapp.domain.repository.ChatRepository
import com.app.chatapp.domain.repository.BluetoothController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class ChatRoomViewModel(
    private val repository: ChatRepository,
    private val bluetoothController: BluetoothController,
    val userId: String,
    val username: String,
    private val otherUserId: String
) : ViewModel() {

    val messages: StateFlow<List<ChatMessage>> = repository.getMessages(otherUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectedDevice = bluetoothController.connectedDevice

    fun sendMessage(content: String?, fileUri: String? = null, fileName: String? = null, type: MessageType = MessageType.TEXT) {
        viewModelScope.launch {
            try {
                val receiverName = connectedDevice.value?.name ?: "Unknown"
                val message = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    senderId = userId,
                    senderName = username,
                    receiverId = otherUserId,
                    receiverName = receiverName,
                    content = content,
                    fileUri = fileUri,
                    fileName = fileName,
                    timestamp = System.currentTimeMillis(),
                    type = type
                )
                repository.sendMessage(message)
            } catch (e: Exception) {
                // Handle or log error
            }
        }
    }
}
