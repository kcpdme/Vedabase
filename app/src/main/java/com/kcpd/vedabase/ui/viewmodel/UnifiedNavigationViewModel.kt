package com.kcpd.vedabase.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Unified Navigation ViewModel using TextIndex table for all navigation
 * and Texts table for detailed content
 */
class UnifiedNavigationViewModel(
    private val repository: VedabaseRepository
) : ViewModel() {
    
    // Navigation items (from textindex table)
    private val _navigationItems = MutableStateFlow<List<TextIndex>>(emptyList())
    val navigationItems: StateFlow<List<TextIndex>> = _navigationItems.asStateFlow()
    
    // Selected navigation item
    private val _selectedNavItem = MutableStateFlow<TextIndex?>(null)
    val selectedNavItem: StateFlow<TextIndex?> = _selectedNavItem.asStateFlow()
    
    // Full text content (from texts table)
    private val _fullTextContent = MutableStateFlow<Text?>(null)
    val fullTextContent: StateFlow<Text?> = _fullTextContent.asStateFlow()
    
    // Search results
    private val _searchResults = MutableStateFlow<List<TextIndex>>(emptyList())
    val searchResults: StateFlow<List<TextIndex>> = _searchResults.asStateFlow()
    
    // Loading states
    private val _isLoadingNavigation = MutableStateFlow(false)
    val isLoadingNavigation: StateFlow<Boolean> = _isLoadingNavigation.asStateFlow()
    
    private val _isLoadingContent = MutableStateFlow(false)
    val isLoadingContent: StateFlow<Boolean> = _isLoadingContent.asStateFlow()
    
    // ===== NAVIGATION METHODS =====
    
    /**
     * Load navigation for a book
     * - For Level 2 books: shows verses directly (ch_no = 0)
     * - For Regular books: shows chapters first
     */
    fun loadBookNavigation(bookId: Int, isLevel2Book: Boolean) {
        viewModelScope.launch {
            _isLoadingNavigation.value = true
            repository.getBookNavigation(bookId, isLevel2Book).collect { items ->
                _navigationItems.value = items
                _isLoadingNavigation.value = false
            }
        }
    }
    
    /**
     * Load texts/verses for a specific chapter
     * Used when user clicks on a chapter in regular books
     */
    fun loadChapterTexts(bookId: Int, chapterNo: String) {
        viewModelScope.launch {
            _isLoadingNavigation.value = true
            repository.getChapterTexts(bookId, chapterNo).collect { items ->
                _navigationItems.value = items
                _isLoadingNavigation.value = false
            }
        }
    }
    
    /**
     * Select a navigation item (chapter or verse)
     * This updates the selected item but doesn't load full content yet
     */
    fun selectNavigationItem(textIndex: TextIndex) {
        _selectedNavItem.value = textIndex
    }
    
    /**
     * Load full text content from texts table
     * Called when user wants to see detailed text content
     */
    fun loadFullTextContent(textIndexId: String) {
        viewModelScope.launch {
            _isLoadingContent.value = true
            val fullText = repository.getFullTextContent(textIndexId)
            _fullTextContent.value = fullText
            _isLoadingContent.value = false
        }
    }
    
    /**
     * Load full content for selected navigation item
     */
    fun loadSelectedItemContent() {
        _selectedNavItem.value?.let { navItem ->
            loadFullTextContent(navItem.id)
        }
    }
    
    // ===== SEARCH METHODS =====
    
    /**
     * Search across all texts using FTS3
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
     * Clear search results
     */
    fun clearSearch() {
        _searchResults.value = emptyList()
    }
    
    // ===== UTILITY METHODS =====
    
    /**
     * Get navigation item by verse number
     */
    fun getTextByVerse(bookId: Int, verseNumber: String) {
        viewModelScope.launch {
            val navItem = repository.getTextNavigation(bookId, verseNumber)
            _selectedNavItem.value = navItem
        }
    }
    
    /**
     * Clear all states
     */
    fun clearAll() {
        _navigationItems.value = emptyList()
        _selectedNavItem.value = null
        _fullTextContent.value = null
        _searchResults.value = emptyList()
    }
    
    /**
     * Check if current navigation shows chapters (for UI logic)
     */
    fun isShowingChapters(): Boolean {
        return _navigationItems.value.any { it.chNo != "0" }
    }
    
    /**
     * Check if current navigation shows verses (for UI logic)
     */
    fun isShowingVerses(): Boolean {
        return _navigationItems.value.any { it.chNo == "0" || it.txtNo != null }
    }
}
