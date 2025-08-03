package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.TextNums
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.util.Log
import kotlinx.coroutines.launch

class VersesViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    
    private val _uiState = MutableStateFlow(VersesUiState())
    val uiState: StateFlow<VersesUiState> = _uiState.asStateFlow()
    
    private val _selectedBook = MutableStateFlow<Book?>(null)
    val selectedBook: StateFlow<Book?> = _selectedBook.asStateFlow()
    
    private val _verses = MutableStateFlow<List<TextNums>>(emptyList())
    val verses: StateFlow<List<TextNums>> = _verses.asStateFlow()
    
    fun loadBookAndVerses(bookId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            try {
                Log.d("VersesViewModel", "Loading verses for level 2 book $bookId")
                // Get the book details
                val book = repository.getBookById(bookId)
                _selectedBook.value = book
                Log.d("VersesViewModel", "Found book: ${book?.title}")
                
                // Load verses for this level 2 book
                repository.getVersesForLevel2Book(bookId).collect { versesList ->
                    Log.d("VersesViewModel", "Found ${versesList.size} verses for book $bookId")
                    
                    versesList.forEach { verse ->
                        Log.d("VersesViewModel", "Verse ${verse.textNo}: ${verse.preview}")
                    }
                    
                    _verses.value = versesList
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        hasVerses = versesList.isNotEmpty()
                    )
                }
            } catch (e: Exception) {
                Log.e("VersesViewModel", "Error loading verses for book $bookId", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error loading verses: ${e.message}"
                )
            }
        }
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

data class VersesUiState(
    val isLoading: Boolean = false,
    val hasVerses: Boolean = false,
    val error: String? = null
)
