package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.repository.VedabaseRepository
import com.kcpd.vedabase.navigation.BookLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class Level3BookViewModel(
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
     * Load Level 3 book chapters (using textindex table, grouped by ch_no)
     */
    fun loadLevel3Book(bookId: Int) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                
                Log.d("Level3BookViewModel", "Loading chapters for book ID: $bookId")
                
                // Get chapters using Level 3 navigation (groups by ch_no)
                val chaptersResult = repository.getLevel3BookChapters(bookId)
                
                Log.d("Level3BookViewModel", "Loaded ${chaptersResult.size} chapters")
                chaptersResult.forEach { chapter ->
                    Log.d("Level3BookViewModel", "Chapter: ch_no=${chapter.chNo}, title=${chapter.transl2}")
                }
                
                _chapters.value = chaptersResult
                
            } catch (e: Exception) {
                Log.e("Level3BookViewModel", "Error loading chapters", e)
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
    fun refresh(bookId: Int) {
        loadLevel3Book(bookId)
    }
}
