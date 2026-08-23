package com.app.chatapp.data.repository

import com.app.chatapp.core.database.DataStoreManager
import com.app.chatapp.data.model.MessageDao
import com.app.chatapp.data.model.MessageEntity
import com.app.chatapp.domain.model.ChatMessage
import com.app.chatapp.domain.repository.BluetoothController
import com.app.chatapp.domain.repository.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ChatRepositoryImpl(
    private val context: android.content.Context,
    private val messageDao: MessageDao,
    private val dataStoreManager: DataStoreManager,
    private val bluetoothController: BluetoothController
) : ChatRepository {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val fileTransferSessions = mutableMapOf<String, FileTransferSession>()

    private data class FileTransferSession(
        val outputStream: FileOutputStream,
        val file: File
    )

    init {
        // Automatically save incoming messages to the database
        bluetoothController.incomingMessages
            .onEach { message ->
                if (message.fileData != null) {
                    handleIncomingFileChunk(message)
                } else {
                    messageDao.insertMessage(message.toEntity())
                }
            }
            .launchIn(scope)
    }

    private suspend fun handleIncomingFileChunk(message: ChatMessage) {
        try {
            val session = fileTransferSessions.getOrPut(message.id) {
                val file = File(context.filesDir, message.fileName ?: "temp_${UUID.randomUUID()}")
                FileTransferSession(FileOutputStream(file), file)
            }

            message.fileData?.let { session.outputStream.write(it) }

            if (message.isLastChunk) {
                session.outputStream.close()
                fileTransferSessions.remove(message.id)
                
                val finalMessage = message.copy(fileUri = session.file.absolutePath, fileData = null)
                messageDao.insertMessage(finalMessage.toEntity())
            }
        } catch (e: Exception) {
            fileTransferSessions[message.id]?.outputStream?.close()
            fileTransferSessions.remove(message.id)
        }
    }

    override fun getMessages(otherUserId: String): Flow<List<ChatMessage>> {
        return dataStoreManager.userId.flatMapLatest { userId ->
            val currentUserId = userId ?: ""
            messageDao.getMessages(currentUserId, otherUserId).map { entities ->
                entities.map { it.toDomain() }
            }
        }
    }

    override suspend fun sendMessage(message: ChatMessage) {
        // If it's a file, we don't save the chunked versions to DB
        // The original message with fileUri will be saved
        if (message.fileData == null) {
            messageDao.insertMessage(message.toEntity())
        }
        
        // Then attempt to send over Bluetooth
        bluetoothController.trySendMessage(message)
    }

    override fun getLastMessages(): Flow<List<ChatMessage>> {
        return messageDao.getLastMessages().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    private fun MessageEntity.toDomain(): ChatMessage {
        return ChatMessage(
            id = id,
            senderId = senderId,
            senderName = senderName,
            receiverId = receiverId,
            receiverName = receiverName,
            content = content,
            fileUri = filePath ?: fileUri,
            fileName = fileName,
            timestamp = timestamp,
            type = type,
            fileData = null,
            isLastChunk = true
        )
    }

    private fun ChatMessage.toEntity(): MessageEntity {
        return MessageEntity(
            id = id,
            senderId = senderId,
            senderName = senderName,
            receiverId = receiverId,
            receiverName = receiverName,
            content = content,
            fileUri = fileUri,
            fileName = fileName,
            timestamp = timestamp,
            type = type,
            filePath = fileUri
        )
    }
}
