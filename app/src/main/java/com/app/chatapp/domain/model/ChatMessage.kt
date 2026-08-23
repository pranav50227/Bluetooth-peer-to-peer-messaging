package com.app.chatapp.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class MessageType {
    TEXT, IMAGE, VIDEO, PDF, OTHER
}

@Serializable
data class ChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val receiverId: String,
    val receiverName: String,
    val content: String?,
    val fileUri: String?,
    val fileName: String?,
    val timestamp: Long,
    val type: MessageType,
    val fileData: ByteArray? = null,
    val isLastChunk: Boolean = true
)
