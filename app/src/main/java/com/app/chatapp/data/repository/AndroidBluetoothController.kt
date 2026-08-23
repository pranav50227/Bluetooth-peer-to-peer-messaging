package com.app.chatapp.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import com.app.chatapp.domain.model.BluetoothDeviceDomain
import com.app.chatapp.domain.model.ChatMessage
import com.app.chatapp.domain.model.ConnectionState
import com.app.chatapp.domain.repository.BluetoothController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.*

@SuppressLint("MissingPermission")
class AndroidBluetoothController(
    private val context: Context,
    private val myUserId: String,
    private val myUsername: String
) : BluetoothController {

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private val bluetoothManager by lazy {
        context.getSystemService(BluetoothManager::class.java)
    }

    private val bluetoothAdapter by lazy {
        bluetoothManager?.adapter
    }

    private val _scannedDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(emptyList())
    override val scannedDevices: StateFlow<List<BluetoothDeviceDomain>> = _scannedDevices.asStateFlow()

    private val _connectedDevice = MutableStateFlow<BluetoothDeviceDomain?>(null)
    override val connectedDevice: StateFlow<BluetoothDeviceDomain?> = _connectedDevice.asStateFlow()

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    @Deprecated("Use connectionState instead", ReplaceWith("connectionState.value == ConnectionState.CONNECTED"))
    val isConnected: StateFlow<Boolean> = _connectionState
        .map { it == ConnectionState.CONNECTED }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), false)

    private val _errors = MutableSharedFlow<String>()
    override val errors: Flow<String> = _errors.asSharedFlow()

    private val _pairingRequest = MutableStateFlow<BluetoothDeviceDomain?>(null)
    override val pairingRequest: StateFlow<BluetoothDeviceDomain?> = _pairingRequest.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<ChatMessage>()
    override val incomingMessages: SharedFlow<ChatMessage> = _incomingMessages.asSharedFlow()

    private var currentServerSocket: BluetoothServerSocket? = null
    private var currentClientSocket: BluetoothSocket? = null
    private var dataTransferJob: Job? = null
    
    private val deviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val device = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                intent?.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent?.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
            
            when(intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    device?.let { bluetoothDevice ->
                        _scannedDevices.update { devices ->
                            val newDevice = BluetoothDeviceDomain(
                                name = bluetoothDevice.name,
                                address = bluetoothDevice.address
                            )
                            if (devices.any { it.address == newDevice.address }) devices else devices + newDevice
                        }
                    }
                }
            }
        }
    }

    init {
        updateScannedDevices()
    }

    override fun startDiscovery() {
        try {
            if (!hasPermission(Manifest.permission.BLUETOOTH_SCAN)) return
            
            // Unregister first if already registered to avoid leaks
            try {
                context.unregisterReceiver(deviceReceiver)
            } catch (e: Exception) {
                // Ignore if not registered
            }
            
            context.registerReceiver(deviceReceiver, IntentFilter(BluetoothDevice.ACTION_FOUND))
            updateScannedDevices()
            bluetoothAdapter?.startDiscovery()
        } catch (e: Exception) {
            scope.launch { _errors.emit("Failed to start discovery: ${e.message}") }
        }
    }

    override fun stopDiscovery() {
        if (!hasPermission(Manifest.permission.BLUETOOTH_SCAN)) return
        bluetoothAdapter?.cancelDiscovery()
        try {
            context.unregisterReceiver(deviceReceiver)
        } catch (e: Exception) {
            // Ignore if not registered
        }
    }

    private fun updateScannedDevices() {
        if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) return
        bluetoothAdapter?.bondedDevices?.map {
            BluetoothDeviceDomain(name = it.name, address = it.address)
        }?.let { bonded ->
            _scannedDevices.update { (it + bonded).distinctBy { d -> d.address } }
        }
    }

    override fun startBluetoothServer() {
        scope.launch {
            if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) return@launch
            
            try {
                currentServerSocket = bluetoothAdapter?.listenUsingRfcommWithServiceRecord(
                    "BluetoothChat",
                    UUID.fromString(SERVICE_UUID)
                )

                var shouldLoop = true
                while (shouldLoop) {
                    val socket = try {
                        currentServerSocket?.accept()
                    } catch (e: IOException) {
                        shouldLoop = false
                        null
                    }
                    
                    socket?.let { clientSocket ->
                        currentClientSocket = clientSocket
                        
                        try {
                            val reader = clientSocket.inputStream.bufferedReader()
                            
                            // Handshake: Receive their Identity JSON
                            val identityJson = reader.readLine()

                            if (identityJson != null) {
                                val remoteIdentity = Json.decodeFromString<Map<String, String>>(identityJson)
                                val remoteId = remoteIdentity["id"] ?: ""
                                val remoteName = remoteIdentity["name"] ?: "Unknown"
                                
                                val device = BluetoothDeviceDomain(
                                    name = remoteName,
                                    address = clientSocket.remoteDevice.address,
                                    userId = remoteId
                                )
                                // We store the remote ID in the userId field of BluetoothDeviceDomain
                                _pairingRequest.value = device
                            }
                        } catch (e: IOException) {
                            _errors.emit("Handshake failed")
                            clientSocket.close()
                        }
                        shouldLoop = false
                    }
                }
            } catch (e: IOException) {
                _errors.emit("Server failed to start")
            }
        }
    }

    override fun connectToDevice(device: BluetoothDeviceDomain) {
        scope.launch {
            if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) return@launch
            
            _connectionState.value = ConnectionState.CONNECTING
            
            var attempt = 0
            val maxAttempts = 3
            var success = false

            while (attempt < maxAttempts && !success) {
                try {
                    val bluetoothDevice = bluetoothAdapter?.getRemoteDevice(device.address)
                    currentClientSocket = bluetoothDevice?.createRfcommSocketToServiceRecord(
                        UUID.fromString(SERVICE_UUID)
                    )
                    
                    stopDiscovery()

                    currentClientSocket?.connect()
                    
                    // Handshake: Send my Identity as JSON
                    val identityMap = mapOf("id" to myUserId, "name" to myUsername)
                    val writer = currentClientSocket?.outputStream?.bufferedWriter()
                    writer?.write(Json.encodeToString(identityMap) + "\n")
                    writer?.flush()

                    // Wait for their Identity confirmation
                    val reader = currentClientSocket?.inputStream?.bufferedReader()
                    val remoteConfirmJson = reader?.readLine()

                    if (remoteConfirmJson != null) {
                        val remoteIdentity = Json.decodeFromString<Map<String, String>>(remoteConfirmJson)
                        val remoteId = remoteIdentity["id"] ?: ""
                        val remoteName = remoteIdentity["name"] ?: device.name ?: "Unknown"
                        
                        _connectionState.value = ConnectionState.CONNECTED
                        // Keep MAC address in 'address' for reconnection, but we know the remoteId now
                        _connectedDevice.value = device.copy(name = remoteName, userId = remoteId)
                        startDataTransfer(currentClientSocket!!)
                        success = true
                    } else {
                        throw IOException("Handshake failed: No confirmation")
                    }
                } catch (e: IOException) {
                    attempt++
                    currentClientSocket?.close()
                    currentClientSocket = null
                    
                    if (attempt < maxAttempts) {
                        val delayTime = (2000L * attempt)
                        delay(delayTime)
                    } else {
                        _connectionState.value = ConnectionState.DISCONNECTED
                        _errors.emit("Connection failed after $maxAttempts attempts: ${e.message}")
                    }
                }
            }
        }
    }

    override fun acceptPairing() {
        val device = _pairingRequest.value ?: return
        scope.launch {
            try {
                // Send my Identity back as confirmation (JSON)
                val identityMap = mapOf("id" to myUserId, "name" to myUsername)
                val writer = currentClientSocket?.outputStream?.bufferedWriter()
                writer?.write(Json.encodeToString(identityMap) + "\n")
                writer?.flush()

                _connectionState.value = ConnectionState.CONNECTED
                _connectedDevice.value = device
                _pairingRequest.value = null
                
                startDataTransfer(currentClientSocket!!)
            } catch (e: IOException) {
                _errors.emit("Failed to accept pairing: ${e.message}")
                closeConnection()
            }
        }
    }

    override fun rejectPairing() {
        _pairingRequest.value = null
        closeConnection()
    }

    private fun startDataTransfer(socket: BluetoothSocket) {
        dataTransferJob?.cancel()
        dataTransferJob = scope.launch {
            val reader = socket.inputStream.bufferedReader()
            while (true) {
                try {
                    val line = reader.readLine() ?: break
                    val message = Json.decodeFromString<ChatMessage>(line)
                    _incomingMessages.emit(message)
                } catch (e: IOException) {
                    break
                } catch (e: Exception) {
                    // Skip malformed data
                }
            }
            closeConnection()
        }
    }

    override suspend fun trySendMessage(message: ChatMessage): ChatMessage? {
        if (_connectionState.value != ConnectionState.CONNECTED || currentClientSocket == null) return null
        
        return try {
            if (message.fileUri != null && message.fileData == null) {
                sendFileInChunks(message)
            } else {
                sendJsonMessage(message)
            }
            message
        } catch (e: IOException) {
            _errors.emit("Failed to send message: ${e.message}")
            null
        } catch (e: Exception) {
            _errors.emit("Unexpected error while sending: ${e.message}")
            null
        }
    }

    private fun sendJsonMessage(message: ChatMessage) {
        try {
            val json = Json.encodeToString(message)
            val writer = currentClientSocket?.outputStream?.bufferedWriter()
            writer?.write(json + "\n")
            writer?.flush()
        } catch (e: IOException) {
            throw e
        }
    }

    private fun sendFileInChunks(message: ChatMessage) {
        val file = File(message.fileUri!!)
        if (!file.exists()) {
            scope.launch { _errors.emit("File does not exist: ${message.fileUri}") }
            return
        }

        val fileLength = file.length()
        var totalBytesSent = 0L

        try {
            val buffer = ByteArray(1024 * 8) // 8KB chunks
            file.inputStream().use { inputStream ->
                var bytesRead: Int
                var readAny = false
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    readAny = true
                    totalBytesSent += bytesRead
                    val isLastChunk = totalBytesSent >= fileLength
                    
                    val chunkData = if (bytesRead == buffer.size) buffer else buffer.copyOf(bytesRead)
                    
                    val chunkMessage = message.copy(
                        fileData = chunkData,
                        isLastChunk = isLastChunk,
                        content = null
                    )
                    sendJsonMessage(chunkMessage)
                }
                
                // If file was empty, send one message to indicate end of transfer
                if (!readAny) {
                    val emptyChunkMessage = message.copy(
                        fileData = byteArrayOf(),
                        isLastChunk = true,
                        content = null
                    )
                    sendJsonMessage(emptyChunkMessage)
                }
            }
        } catch (e: IOException) {
            throw e
        }
    }

    override fun closeConnection() {
        try {
            dataTransferJob?.cancel()
            currentClientSocket?.close()
        } catch (e: IOException) {
            // Log or handle closing error
        } finally {
            currentClientSocket = null
            _connectionState.value = ConnectionState.DISCONNECTED
            _connectedDevice.value = null
        }
    }

    override fun release() {
        try {
            stopDiscovery()
            currentServerSocket?.close()
        } catch (e: Exception) {}
        closeConnection()
    }

    private fun hasPermission(permission: String): Boolean {
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        const val SERVICE_UUID = "fa87c0d0-afac-11de-8a39-0800200c9a66"
    }
}
