package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.database.VedabaseDatabase
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.Chapter
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TextViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    
    private val _uiState = MutableStateFlow(TextUiState())
    val uiState: StateFlow<TextUiState> = _uiState.asStateFlow()
    
    private val _selectedBook = MutableStateFlow<Book?>(null)
    val selectedBook: StateFlow<Book?> = _selectedBook.asStateFlow()
    
    private val _selectedChapter = MutableStateFlow<Chapter?>(null)
    val selectedChapter: StateFlow<Chapter?> = _selectedChapter.asStateFlow()
    
    private val _texts = MutableStateFlow<List<Text>>(emptyList())
    val texts: StateFlow<List<Text>> = _texts.asStateFlow()
    
    fun loadBookChapterAndTexts(bookId: Int, chapterNo: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            try {
                // Get the book details
                val book = repository.getBookById(bookId)
                _selectedBook.value = book
                
                if (chapterNo == -1) {
                    // Level 2 book - load all verses as texts
                    _selectedChapter.value = null
                    
                    // For level 2 books, get all texts directly
                    repository.getTextsForLevel2Book(bookId).collect { textList ->
                        _texts.value = textList
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            hasTexts = textList.isNotEmpty()
                        )
                    }
                } else {
                    // Regular book with chapters
                    // Get the chapter details
                    val chapter = repository.getChapterByBookAndNumber(bookId, chapterNo)
                    _selectedChapter.value = chapter
                    
                    // Load texts for this book and chapter
                    repository.getTextsByBookAndChapter(bookId, chapterNo).collect { textList ->
                        _texts.value = textList
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            hasTexts = textList.isNotEmpty()
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error loading texts: ${e.message}"
                )
            }
        }
    }
    
    fun loadTextByTextId(bookId: Int, textId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            try {
                // Get the book details
                val book = repository.getBookById(bookId)
                _selectedBook.value = book
                _selectedChapter.value = null // No chapter for direct text access
                
                // Get the specific text by text_id
                val text = repository.getTextByTextId(textId)
                if (text != null) {
                    _texts.value = listOf(text)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        hasTexts = true
                    )
                } else {
                    _texts.value = emptyList()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        hasTexts = false,
                        error = "Text not found for ID: $textId"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error loading text: ${e.message}"
                )
            }
        }
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

data class TextUiState(
    val isLoading: Boolean = false,
    val hasTexts: Boolean = false,
    val error: String? = null
)
