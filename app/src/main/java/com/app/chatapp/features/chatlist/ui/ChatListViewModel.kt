package com.app.chatapp.features.chatlist.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.chatapp.domain.model.BluetoothDeviceDomain
import com.app.chatapp.domain.model.ChatMessage
import com.app.chatapp.domain.model.ConnectionState
import com.app.chatapp.domain.repository.BluetoothController
import com.app.chatapp.domain.repository.ChatRepository
import kotlinx.coroutines.flow.*

class ChatListViewModel(
    val userId: String,
    private val repository: ChatRepository,
    private val bluetoothController: BluetoothController
) : ViewModel() {

    val scannedDevices: StateFlow<List<BluetoothDeviceDomain>> = bluetoothController.scannedDevices
    val connectionState: StateFlow<ConnectionState> = bluetoothController.connectionState
    val isConnected: StateFlow<Boolean> = bluetoothController.connectionState
        .map { it == ConnectionState.CONNECTED }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val pairingRequest: StateFlow<BluetoothDeviceDomain?> = bluetoothController.pairingRequest

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val lastMessages: StateFlow<List<ChatMessage>> = repository.getLastMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun startScanning() {
        bluetoothController.startDiscovery()
        _isScanning.value = true
    }

    fun stopScanning() {
        bluetoothController.stopDiscovery()
        _isScanning.value = false
    }

    fun connectToDevice(device: BluetoothDeviceDomain) {
        bluetoothController.connectToDevice(device)
    }

    fun acceptPairing() {
        bluetoothController.acceptPairing()
    }

    fun rejectPairing() {
        bluetoothController.rejectPairing()
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothController.release()
    }
}
