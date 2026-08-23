package com.app.chatapp.domain.model

data class BluetoothDeviceDomain(
    val name: String?,
    val address: String,
    val userId: String? = null
)
