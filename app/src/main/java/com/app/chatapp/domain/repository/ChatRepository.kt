package com.app.chatapp.domain.repository

import com.app.chatapp.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun getMessages(otherUserId: String): Flow<List<ChatMessage>>
    suspend fun sendMessage(message: ChatMessage)
    fun getLastMessages(): Flow<List<ChatMessage>>
}
