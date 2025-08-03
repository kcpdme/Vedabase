package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Level 2 Text Screen ViewModel
 * 
 * Handles loading and displaying full text details from the texts table
 */
class Level2TextViewModel(
    application: Application
) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    
    private val _textData = MutableStateFlow<Text?>(null)
    val textData: StateFlow<Text?> = _textData.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    /**
     * Load full text details by text ID
     */
    fun loadText(textId: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                
                Log.d("Level2TextViewModel", "Loading text with ID: $textId")
                
                val text = repository.getFullTextContent(textId)
                
                if (text != null) {
                    _textData.value = text
                    Log.d("Level2TextViewModel", "Text loaded successfully: ${text.id}")
                } else {
                    _error.value = "Text not found"
                    Log.w("Level2TextViewModel", "Text not found for ID: $textId")
                }
                
            } catch (e: Exception) {
                _error.value = "Failed to load text: ${e.message}"
                Log.e("Level2TextViewModel", "Error loading text", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Clear error message
     */
    fun clearError() {
        _error.value = null
    }
    
    /**
     * Refresh current text
     */
    fun refresh() {
        _textData.value?.let { currentText ->
            loadText(currentText.id.toString())
        }
    }
}
