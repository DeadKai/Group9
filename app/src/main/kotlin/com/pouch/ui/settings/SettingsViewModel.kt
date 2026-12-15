package com.pouch.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pouch.data.AuthRepository
import com.pouch.data.CacheManager
import com.pouch.data.formatBytes
import com.pouch.ui.common.SuccessController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val name: String? = null,
    val email: String? = null,
)

class SettingsViewModel(
    authRepository: AuthRepository,
    private val cache: CacheManager,
    private val success: SuccessController,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = authRepository.currentUser
        .map { user -> SettingsUiState(name = user?.displayName, email = user?.email) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            authRepository.user().let { SettingsUiState(it?.displayName, it?.email) },
        )

    /** Cache size in bytes; null while it is being measured. */
    private val _cacheBytes = MutableStateFlow<Long?>(null)
    val cacheBytes: StateFlow<Long?> = _cacheBytes.asStateFlow()

    private val _clearingCache = MutableStateFlow(false)
    val clearingCache: StateFlow<Boolean> = _clearingCache.asStateFlow()

    init { refreshCacheSize() }

    fun refreshCacheSize() {
        viewModelScope.launch { _cacheBytes.value = cache.sizeBytes() }
    }

    /** Deletes receipt photos and other temporary files. Groups and receipts are not touched. */
    fun clearCache() {
        if (_clearingCache.value) return
        _clearingCache.value = true
        viewModelScope.launch {
            try {
                val freed = cache.clear()
                success.show("Cache deleted", "${freed.formatBytes()} freed")
            } finally {
                _cacheBytes.value = cache.sizeBytes()
                _clearingCache.value = false
            }
        }
    }
}
