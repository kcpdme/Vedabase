package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.CantoInfo
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class Level4BookViewModel(
    application: Application
) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    
    private val _cantos = MutableStateFlow<List<CantoInfo>>(emptyList())
    val cantos: StateFlow<List<CantoInfo>> = _cantos.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    /**
     * Load Level 4 book cantos with proper names from song table
     */
    fun loadLevel4Book(bookId: Int) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                
                Log.d("Level4BookViewModel", "Loading cantos with names for book ID: $bookId")
                
                // Get cantos with proper names from song table
                val cantosResult = repository.getLevel4CantosWithNames(bookId)
                
                Log.d("Level4BookViewModel", "Loaded ${cantosResult.size} cantos with names")
                cantosResult.forEach { canto ->
                    Log.d("Level4BookViewModel", "Canto: number=${canto.cantoNumber}, name=${canto.cantoName}")
                }
                
                _cantos.value = cantosResult
                
            } catch (e: Exception) {
                Log.e("Level4BookViewModel", "Error loading cantos", e)
                _error.value = "Failed to load cantos: ${e.message}"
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
     * Refresh cantos
     */
    fun refresh(bookId: Int) {
        loadLevel4Book(bookId)
    }
}
