package com.example.musicland.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.musicland.data.PreferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(private val preferencesDataStore: PreferencesDataStore) : ViewModel() {

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesDataStore.isDarkMode.collect { isDark -> _isDarkMode.value = isDark }
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch { preferencesDataStore.setDarkMode(!_isDarkMode.value) }
    }

    fun setDarkMode(isDarkMode: Boolean) {
        viewModelScope.launch { preferencesDataStore.setDarkMode(isDarkMode) }
    }
}

class SettingsViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(PreferencesDataStore(context)) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
