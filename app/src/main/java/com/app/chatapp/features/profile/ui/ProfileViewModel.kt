package com.app.chatapp.features.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.chatapp.core.database.DataStoreManager
import kotlinx.coroutines.flow.*

class ProfileViewModel(
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    val username: StateFlow<String> = dataStoreManager.username
        .map { it ?: "Unknown" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Loading...")

    val userId: StateFlow<String> = dataStoreManager.userId
        .map { it ?: "Not Assigned" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Loading...")
}
