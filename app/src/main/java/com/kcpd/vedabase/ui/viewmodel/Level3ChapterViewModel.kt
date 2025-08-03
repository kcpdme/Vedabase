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

class Level3ChapterViewModel(
    application: Application
) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    
    private val _texts = MutableStateFlow<List<TextIndex>>(emptyList())
    val texts: StateFlow<List<TextIndex>> = _texts.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    /**
     * Load texts for a specific chapter (using textindex table filtered by ch_no)
     */
    fun loadChapterTexts(bookId: Int, chapterNo: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                
                Log.d("Level3ChapterViewModel", "Loading texts for book ID: $bookId, chapter: $chapterNo")
                
                // Get texts for this specific chapter
                val textsResult = repository.getLevel3ChapterTexts(bookId, chapterNo)
                
                Log.d("Level3ChapterViewModel", "Loaded ${textsResult.size} texts")
                textsResult.forEach { text ->
                    Log.d("Level3ChapterViewModel", "Text: txt_no=${text.txtNo}, transl2=${text.transl2?.take(50)}")
                }
                
                _texts.value = textsResult
                
            } catch (e: Exception) {
                Log.e("Level3ChapterViewModel", "Error loading chapter texts", e)
                _error.value = "Failed to load texts: ${e.message}"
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
     * Refresh texts
     */
    fun refresh(bookId: Int, chapterNo: String) {
        loadChapterTexts(bookId, chapterNo)
    }
}
