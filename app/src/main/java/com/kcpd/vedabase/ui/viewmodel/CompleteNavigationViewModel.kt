package com.kcpd.vedabase.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Complete Navigation ViewModel using TextIndex for all navigation
 * Books → Chapters/Verses → Text Details (all from textindex + texts)
 */
class CompleteNavigationViewModel(
    private val repository: VedabaseRepository
) : ViewModel() {
    
    // Navigation state
    private val _navigationItems = MutableStateFlow<List<TextIndex>>(emptyList())
    val navigationItems: StateFlow<List<TextIndex>> = _navigationItems.asStateFlow()
    
    // Selected item for navigation
    private val _selectedItem = MutableStateFlow<TextIndex?>(null)
    val selectedItem: StateFlow<TextIndex?> = _selectedItem.asStateFlow()
    
    // Full text content (from texts table)
    private val _fullTextContent = MutableStateFlow<Text?>(null)
    val fullTextContent: StateFlow<Text?> = _fullTextContent.asStateFlow()
    
    // Current navigation level
    private val _navigationLevel = MutableStateFlow(NavigationLevel.BOOKS)
    val navigationLevel: StateFlow<NavigationLevel> = _navigationLevel.asStateFlow()
    
    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    // Search functionality
    private val _searchResults = MutableStateFlow<List<TextIndex>>(emptyList())
    val searchResults: StateFlow<List<TextIndex>> = _searchResults.asStateFlow()
    
    // ===== MAIN NAVIGATION FLOW =====
    
    /**
     * STEP 1: Load Books from textindex
     * Shows all available books using distinct book_id from textindex
     */
    fun loadBooks() {
        viewModelScope.launch {
            _isLoading.value = true
            _navigationLevel.value = NavigationLevel.BOOKS
            
            // Get all books from repository (this should query textindex for distinct book_ids)
            repository.getAllBooks().collect { books ->
                // Convert books to TextIndex format for unified navigation
                val bookItems = books.map { book ->
                    TextIndex(
                        id = book.id.toString(),
                        bookId = book.id.toString(),
                        song = null,
                        chNo = null,
                        txtNo = null,
                        translit = null,
                        transl2 = book.title ?: "Book ${book.id}", // Book title as preview
                        comment = book.desc // Book description
                    )
                }
                _navigationItems.value = bookItems
                _isLoading.value = false
            }
        }
    }
    
    /**
     * STEP 2: Click on Book → Load Chapters or Verses
     * Checks if book has chapters (ch_no != 0) or goes directly to verses (ch_no = 0)
     */
    fun onBookClick(bookItem: TextIndex) {
        val bookId = bookItem.bookId.toIntOrNull() ?: return
        
        viewModelScope.launch {
            _isLoading.value = true
            _selectedItem.value = bookItem
            
            // Check if this is a Level 2 book by looking at ch_no values
            val isLevel2Book = checkIfLevel2Book(bookId)
            
            if (isLevel2Book) {
                // Level 2 book: Load verses directly (ch_no = 0)
                _navigationLevel.value = NavigationLevel.VERSES
                loadVersesForBook(bookId)
            } else {
                // Regular book: Load chapters first
                _navigationLevel.value = NavigationLevel.CHAPTERS
                loadChaptersForBook(bookId)
            }
        }
    }
    
    /**
     * STEP 3a: Load Chapters for Regular Books
     */
    private fun loadChaptersForBook(bookId: Int) {
        viewModelScope.launch {
            repository.getBookNavigation(bookId, isLevel2Book = false).collect { chapters ->
                _navigationItems.value = chapters
                _isLoading.value = false
            }
        }
    }
    
    /**
     * STEP 3b: Load Verses for Level 2 Books or Chapter Verses
     */
    private fun loadVersesForBook(bookId: Int, chapterNo: String? = null) {
        viewModelScope.launch {
            if (chapterNo != null) {
                // Load verses for specific chapter
                repository.getChapterTexts(bookId, chapterNo).collect { verses ->
                    _navigationItems.value = verses
                    _isLoading.value = false
                }
            } else {
                // Load verses for Level 2 book (ch_no = 0)
                repository.getBookNavigation(bookId, isLevel2Book = true).collect { verses ->
                    _navigationItems.value = verses
                    _isLoading.value = false
                }
            }
        }
    }
    
    /**
     * STEP 4: Click on Chapter → Load Verses in that Chapter
     */
    fun onChapterClick(chapterItem: TextIndex) {
        val bookId = chapterItem.bookId.toIntOrNull() ?: return
        val chapterNo = chapterItem.chNo ?: return
        
        viewModelScope.launch {
            _isLoading.value = true
            _selectedItem.value = chapterItem
            _navigationLevel.value = NavigationLevel.VERSES
            
            loadVersesForBook(bookId, chapterNo)
        }
    }
    
    /**
     * STEP 5: Click on Verse/Text → Load Full Content from texts table
     */
    fun onVerseClick(verseItem: TextIndex) {
        viewModelScope.launch {
            _isLoading.value = true
            _selectedItem.value = verseItem
            _navigationLevel.value = NavigationLevel.TEXT_DETAIL
            
            // Use textindex._id to get full content from texts table
            val fullText = repository.getFullTextContent(verseItem.id)
            _fullTextContent.value = fullText
            _isLoading.value = false
        }
    }
    
    // ===== UTILITY METHODS =====
    
    /**
     * Check if book is Level 2 by examining ch_no values
     */
    private suspend fun checkIfLevel2Book(bookId: Int): Boolean {
        // Check if all entries for this book have ch_no = 0
        return try {
            val navigation = repository.getBookNavigation(bookId, isLevel2Book = false)
            var isLevel2 = false
            // If no chapters found, it's likely a Level 2 book
            navigation.collect { items ->
                isLevel2 = items.isEmpty() || items.all { it.chNo == "0" }
            }
            isLevel2
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Search across all texts
     */
    fun searchTexts(query: String) {
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        
        viewModelScope.launch {
            repository.searchTexts(query).collect { results ->
                _searchResults.value = results
            }
        }
    }
    
    /**
     * Navigate back in the navigation hierarchy
     */
    fun navigateBack() {
        when (_navigationLevel.value) {
            NavigationLevel.TEXT_DETAIL -> {
                // Go back to verses
                _navigationLevel.value = NavigationLevel.VERSES
                _fullTextContent.value = null
            }
            NavigationLevel.VERSES -> {
                // Go back to chapters or books
                val selectedItem = _selectedItem.value
                if (selectedItem?.chNo != null && selectedItem.chNo != "0") {
                    // Was in chapter verses, go back to chapters
                    _navigationLevel.value = NavigationLevel.CHAPTERS
                    selectedItem.bookId.toIntOrNull()?.let { bookId ->
                        loadChaptersForBook(bookId)
                    }
                } else {
                    // Was in Level 2 book verses, go back to books
                    _navigationLevel.value = NavigationLevel.BOOKS
                    loadBooks()
                }
            }
            NavigationLevel.CHAPTERS -> {
                // Go back to books
                _navigationLevel.value = NavigationLevel.BOOKS
                loadBooks()
            }
            NavigationLevel.BOOKS -> {
                // Already at top level
            }
        }
    }
    
    /**
     * Clear all states
     */
    fun clearAll() {
        _navigationItems.value = emptyList()
        _selectedItem.value = null
        _fullTextContent.value = null
        _searchResults.value = emptyList()
        _navigationLevel.value = NavigationLevel.BOOKS
    }
}

/**
 * Navigation levels for UI state management
 */
enum class NavigationLevel {
    BOOKS,           // Showing all books
    CHAPTERS,        // Showing chapters of a book
    VERSES,          // Showing verses (either Level 2 book or chapter verses)
    TEXT_DETAIL      // Showing full text content
}
