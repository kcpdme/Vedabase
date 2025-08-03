package com.kcpd.vedabase.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.TextIndex
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Unified Navigation ViewModel
 * 
 * Responsibilities:
 * - Interface between UI and Navigation Manager
 * - Handle UI state management
 * - Process user navigation actions
 * - Manage loading and error states
 */
class UnifiedNavigationViewModel(
    private val navigationManager: VedabaseNavigationManager
) : ViewModel() {
    
    // UI State
    private val _navigationItems = MutableStateFlow<List<TextIndex>>(emptyList())
    val navigationItems: StateFlow<List<TextIndex>> = _navigationItems.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _currentBreadcrumb = MutableStateFlow<String>("")
    val currentBreadcrumb: StateFlow<String> = _currentBreadcrumb.asStateFlow()
    
    // Navigation state from manager
    val currentNavigationState = navigationManager.currentState
    val canNavigateBack = MutableStateFlow(false)
    
    init {
        // Observe navigation state changes
        navigationManager.currentState
            .onEach { state ->
                _currentBreadcrumb.value = navigationManager.getCurrentBreadcrumb()
                canNavigateBack.value = navigationManager.canNavigateBack()
                loadNavigationData()
            }
            .launchIn(viewModelScope)
            
        // Observe loading state
        navigationManager.isLoading
            .onEach { _isLoading.value = it }
            .launchIn(viewModelScope)
    }
    
    /**
     * Navigate to a book based on its level
     */
    fun navigateToBook(book: Book) {
        viewModelScope.launch {
            try {
                _error.value = null
                val targetState = navigationManager.determineNavigationFlow(book)
                
                val navigationStep = when (targetState) {
                    is NavigationState.VolumeList -> NavigationStep.NavigateToVolumes(book.id)
                    is NavigationState.ChapterList -> NavigationStep.NavigateToChapters(book.id)
                    is NavigationState.VerseList -> NavigationStep.NavigateToVerses(book.id)
                    else -> return@launch
                }
                
                navigationManager.navigate(navigationStep)
            } catch (e: Exception) {
                _error.value = "Navigation failed: ${e.message}"
            }
        }
    }
    
    /**
     * Load Level 2 book directly (bypassing complex navigation flow)
     */
    fun loadLevel2BookDirect(bookId: Int) {
        viewModelScope.launch {
            try {
                _error.value = null
                _isLoading.value = true
                
                // Directly load Level 2 book data
                val navigationItems = navigationManager.repository.getBookNavigationDirect(bookId, BookLevel.LEVEL_2)
                _navigationItems.value = navigationItems
                
                // Update state to indicate we're viewing verses
                val newState = NavigationState.VerseList(bookId, BookLevel.LEVEL_2)
                navigationManager.updateNavigationStatePublic(newState)
                
            } catch (e: Exception) {
                _error.value = "Failed to load book: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Navigate to volume (Level 4 books only)
     */
    fun navigateToVolume(bookId: Int, volumeId: Int) {
        viewModelScope.launch {
            try {
                _error.value = null
                navigationManager.navigate(
                    NavigationStep.NavigateToChapters(bookId, volumeId)
                )
            } catch (e: Exception) {
                _error.value = "Navigation failed: ${e.message}"
            }
        }
    }
    
    /**
     * Navigate to chapter (Level 3 and 4 books)
     */
    fun navigateToChapter(bookId: Int, chapterNo: String, volumeId: Int? = null) {
        viewModelScope.launch {
            try {
                _error.value = null
                navigationManager.navigate(
                    NavigationStep.NavigateToVerses(bookId, volumeId, chapterNo)
                )
            } catch (e: Exception) {
                _error.value = "Navigation failed: ${e.message}"
            }
        }
    }
    
    /**
     * Navigate to specific text/verse
     */
    fun navigateToText(textIndexId: String) {
        viewModelScope.launch {
            try {
                _error.value = null
                navigationManager.navigate(
                    NavigationStep.NavigateToText(textIndexId)
                )
            } catch (e: Exception) {
                _error.value = "Navigation failed: ${e.message}"
            }
        }
    }
    
    /**
     * Perform search
     */
    fun search(query: String, bookId: Int? = null) {
        viewModelScope.launch {
            try {
                _error.value = null
                navigationManager.navigate(
                    NavigationStep.Search(query, bookId)
                )
            } catch (e: Exception) {
                _error.value = "Search failed: ${e.message}"
            }
        }
    }
    
    /**
     * Navigate back
     */
    fun navigateBack(steps: Int = 1) {
        viewModelScope.launch {
            try {
                _error.value = null
                navigationManager.navigate(NavigationStep.NavigateBack(steps))
            } catch (e: Exception) {
                _error.value = "Navigation failed: ${e.message}"
            }
        }
    }
    
    /**
     * Reset navigation to book list
     */
    fun resetNavigation() {
        viewModelScope.launch {
            try {
                _error.value = null
                navigationManager.resetNavigation()
            } catch (e: Exception) {
                _error.value = "Reset failed: ${e.message}"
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
     * Refresh current navigation data
     */
    fun refresh() {
        loadNavigationData()
    }
    
    /**
     * Load navigation data based on current state
     */
    private fun loadNavigationData() {
        navigationManager.getNavigationData()
            .catch { e ->
                _error.value = "Failed to load data: ${e.message}"
                _navigationItems.value = emptyList()
            }
            .onEach { items ->
                _navigationItems.value = items
            }
            .launchIn(viewModelScope)
    }
    
    /**
     * Get current navigation context for UI
     */
    fun getCurrentNavigationContext(): NavigationContext {
        return when (val state = currentNavigationState.value) {
            is NavigationState.BookList -> NavigationContext.BookSelection
            is NavigationState.VolumeList -> NavigationContext.VolumeSelection
            is NavigationState.ChapterList -> NavigationContext.ChapterSelection
            is NavigationState.VerseList -> NavigationContext.VerseSelection
            is NavigationState.TextDetail -> NavigationContext.TextReading
            is NavigationState.SearchResults -> NavigationContext.SearchResults
        }
    }
}

/**
 * Navigation context for UI components
 */
enum class NavigationContext {
    BookSelection,
    VolumeSelection,
    ChapterSelection,
    VerseSelection,
    TextReading,
    SearchResults
}
