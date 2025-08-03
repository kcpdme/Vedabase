package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.database.VedabaseDatabase
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.Chapter
import com.kcpd.vedabase.data.model.TextNums
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.util.Log
import kotlinx.coroutines.launch

class ChapterViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    
    private val _uiState = MutableStateFlow(ChapterUiState())
    val uiState: StateFlow<ChapterUiState> = _uiState.asStateFlow()
    
    private val _selectedBook = MutableStateFlow<Book?>(null)
    val selectedBook: StateFlow<Book?> = _selectedBook.asStateFlow()
    
    private val _chapters = MutableStateFlow<List<Chapter>>(emptyList())
    val chapters: StateFlow<List<Chapter>> = _chapters.asStateFlow()
    
    fun loadBookAndChapters(bookId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            try {
                Log.d("ChapterViewModel", "Loading book and chapters for bookId: $bookId")
                // Get the book details
                val book = repository.getBookById(bookId)
                _selectedBook.value = book
                Log.d("ChapterViewModel", "Found book: ${book?.title}")
                
                // Load chapters for this book - first try regular chapters table
                repository.getChaptersByBookId(bookId).collect { chapterList ->
                    Log.d("ChapterViewModel", "Found ${chapterList.size} chapters from chapters table for book $bookId")
                    
                    if (chapterList.isNotEmpty()) {
                        Log.d("ChapterViewModel", "Using chapters from chapters table")
                        chapterList.forEach { chapter ->
                            Log.d("ChapterViewModel", "Chapter: ${chapter.number} - ${chapter.title} - ${chapter.desc}")
                        }
                        _chapters.value = chapterList
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            hasChapters = true
                        )
                    } else {
                        // Fallback to TextNums table if chapters table is empty
                        Log.d("ChapterViewModel", "No chapters in chapters table, trying TextNums table...")
                        repository.getChapterInfoFromTextNums(bookId).collect { textNumsList ->
                            Log.d("ChapterViewModel", "Found ${textNumsList.size} chapter entries in TextNums for book $bookId")
                            
                            // Convert TextNums to Chapters
                            val chaptersFromTextNums = textNumsList.mapNotNull { textNum ->
                                textNum.chapterNo?.let { chNo ->
                                    Log.d("ChapterViewModel", "Converting TextNums chapter $chNo with preview: ${textNum.preview}")
                                    Chapter(
                                        id = textNum.id,
                                        bookId = textNum.bookId ?: bookId,
                                        book = book?.title,
                                        song = textNum.song?.toString(),
                                        number = chNo,
                                        title = "Chapter $chNo",
                                        desc = textNum.preview,
                                        colorBackground = null,
                                        colorForeground = null,
                                        textSize = 14,
                                        purportSize = 12,
                                        prevSizeT = null,
                                        prevSizeP = null
                                    )
                                }
                            }.distinctBy { it.number } // Remove duplicates by chapter number
                            
                            Log.d("ChapterViewModel", "Created ${chaptersFromTextNums.size} chapters from TextNums")
                            chaptersFromTextNums.forEach { chapter ->
                                Log.d("ChapterViewModel", "TextNums Chapter: ${chapter.number} - ${chapter.title} - ${chapter.desc}")
                            }
                            _chapters.value = chaptersFromTextNums
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                hasChapters = chaptersFromTextNums.isNotEmpty()
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("ChapterViewModel", "Error loading chapters for book $bookId", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error loading chapters: ${e.message}"
                )
            }
        }
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

data class ChapterUiState(
    val isLoading: Boolean = false,
    val hasChapters: Boolean = false,
    val error: String? = null
)
