package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class Level4CantoViewModel(
    application: Application
) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    
    private val _chapters = MutableStateFlow<List<TextIndex>>(emptyList())
    val chapters: StateFlow<List<TextIndex>> = _chapters.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    /**
     * Load chapters for a specific canto (using textindex table filtered by book_id and song)
     */
    fun loadCantoChapters(bookId: Int, cantoNo: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                
                Log.d("Level4CantoViewModel", "Loading chapters for book ID: $bookId, canto: $cantoNo")
                
                // Get chapters for this specific canto
                val chaptersResult = repository.getLevel4CantoChapters(bookId, cantoNo)
                
                Log.d("Level4CantoViewModel", "Loaded ${chaptersResult.size} chapters")
                chaptersResult.forEach { chapter ->
                    Log.d("Level4CantoViewModel", "Chapter: ch_no=${chapter.chNo}, transl2=${chapter.transl2?.take(50)}")
                }
                
                _chapters.value = chaptersResult
                
            } catch (e: Exception) {
                Log.e("Level4CantoViewModel", "Error loading canto chapters", e)
                _error.value = "Failed to load chapters: ${e.message}"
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
     * Refresh chapters
     */
    fun refresh(bookId: Int, cantoNo: String) {
        loadCantoChapters(bookId, cantoNo)
    }
}
