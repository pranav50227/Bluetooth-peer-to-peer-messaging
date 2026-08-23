package com.app.chatapp.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.app.chatapp.domain.model.MessageType

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val senderId: String,
    val senderName: String,
    val receiverId: String,
    val receiverName: String,
    val content: String?,
    val fileUri: String?,
    val fileName: String?,
    val timestamp: Long,
    val type: MessageType,
    val filePath: String? = null
)
