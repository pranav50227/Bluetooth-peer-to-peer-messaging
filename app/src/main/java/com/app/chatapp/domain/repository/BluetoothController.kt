package com.app.chatapp.domain.repository

import com.app.chatapp.domain.model.BluetoothDeviceDomain
import com.app.chatapp.domain.model.ChatMessage
import com.app.chatapp.domain.model.ConnectionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface BluetoothController {
    val scannedDevices: StateFlow<List<BluetoothDeviceDomain>>
    val connectedDevice: StateFlow<BluetoothDeviceDomain?>
    val connectionState: StateFlow<ConnectionState>
    val errors: Flow<String>

    val pairingRequest: StateFlow<BluetoothDeviceDomain?>
    val incomingMessages: SharedFlow<ChatMessage>

    fun startDiscovery()
    fun stopDiscovery()
    
    fun startBluetoothServer()
    fun connectToDevice(device: BluetoothDeviceDomain)
    
    fun acceptPairing()
    fun rejectPairing()

    suspend fun trySendMessage(message: ChatMessage): ChatMessage?
    fun closeConnection()
    fun release()
}
