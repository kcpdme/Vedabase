package com.kcpd.vedabase.navigation

import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

/**
 * Enterprise-grade Navigation Manager
 * 
 * Responsibilities:
 * - Determine navigation flow based on book level
 * - Manage navigation state and history
 * - Coordinate with repository for data
 * - Provide consistent navigation API for UI
 */
class VedabaseNavigationManager(
    val repository: VedabaseRepository
) {
    
    // Navigation state management
    private val _currentState = MutableStateFlow<NavigationState>(NavigationState.BookList)
    val currentState: StateFlow<NavigationState> = _currentState.asStateFlow()
    
    private val _navigationHistory = MutableStateFlow<List<NavigationState>>(emptyList())
    val navigationHistory: StateFlow<List<NavigationState>> = _navigationHistory.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    /**
     * Determine navigation flow based on book level
     */
    fun determineNavigationFlow(book: Book): NavigationState {
        val bookLevel = BookLevel.fromInt(book.levels ?: 3)
        
        return when (bookLevel) {
            BookLevel.LEVEL_2 -> {
                // Direct to verses (no chapters/volumes)
                NavigationState.VerseList(book.id, bookLevel)
            }
            BookLevel.LEVEL_3 -> {
                // Go to chapters first
                NavigationState.ChapterList(book.id, bookLevel)
            }
            BookLevel.LEVEL_4 -> {
                // Go to volumes first
                NavigationState.VolumeList(book.id, bookLevel)
            }
        }
    }
    
    /**
     * Execute navigation step
     */
    suspend fun navigate(step: NavigationStep) {
        _isLoading.value = true
        
        try {
            when (step) {
                is NavigationStep.NavigateToVolumes -> {
                    val newState = NavigationState.VolumeList(step.bookId, BookLevel.LEVEL_4)
                    updateNavigationState(newState)
                }
                
                is NavigationStep.NavigateToChapters -> {
                    val bookLevel = getCurrentBookLevel()
                    val newState = NavigationState.ChapterList(
                        step.bookId, 
                        bookLevel, 
                        step.volumeId
                    )
                    updateNavigationState(newState)
                }
                
                is NavigationStep.NavigateToVerses -> {
                    val bookLevel = getCurrentBookLevel()
                    val newState = NavigationState.VerseList(
                        step.bookId,
                        bookLevel,
                        step.volumeId,
                        step.chapterNo
                    )
                    updateNavigationState(newState)
                }
                
                is NavigationStep.NavigateToText -> {
                    val currentState = _currentState.value
                    val bookId = getCurrentBookId()
                    val bookLevel = getCurrentBookLevel()
                    val navigationPath = buildNavigationPath()
                    
                    val newState = NavigationState.TextDetail(
                        bookId,
                        bookLevel,
                        step.textIndexId,
                        navigationPath
                    )
                    updateNavigationState(newState)
                }
                
                is NavigationStep.NavigateBack -> {
                    navigateBack(step.steps)
                }
                
                is NavigationStep.Search -> {
                    val newState = NavigationState.SearchResults(step.query, step.bookId)
                    updateNavigationState(newState)
                }
            }
        } finally {
            _isLoading.value = false
        }
    }
    
    /**
     * Get navigation data based on current state
     */
    fun getNavigationData(): Flow<List<TextIndex>> {
        return when (val state = _currentState.value) {
            is NavigationState.VolumeList -> {
                repository.getBookNavigation(state.bookId, BookLevel.LEVEL_4)
            }
            is NavigationState.ChapterList -> {
                if (state.volumeId != null) {
                    repository.getVolumeChapters(state.bookId, state.volumeId)
                } else {
                    repository.getBookNavigation(state.bookId, state.bookLevel)
                }
            }
            is NavigationState.VerseList -> {
                when {
                    state.chapterNo != null -> {
                        flow { emit(repository.getLevel3ChapterTexts(state.bookId, state.chapterNo)) }
                    }
                    state.volumeId != null -> {
                        repository.getVolumeTexts(state.bookId, state.volumeId)
                    }
                    else -> {
                        repository.getBookNavigation(state.bookId, state.bookLevel)
                    }
                }
            }
            is NavigationState.SearchResults -> {
                repository.searchTexts(state.query, state.bookId)
            }
            else -> {
                repository.getAllBooksAsTextIndex()
            }
        }
    }
    
    /**
     * Navigate back in history
     */
    private fun navigateBack(steps: Int = 1) {
        val history = _navigationHistory.value
        if (history.size >= steps) {
            val targetIndex = history.size - steps
            val targetState = history[targetIndex]
            
            _currentState.value = targetState
            _navigationHistory.value = history.take(targetIndex)
        } else {
            // Go to book list if no history
            _currentState.value = NavigationState.BookList
            _navigationHistory.value = emptyList()
        }
    }
    
    /**
     * Update navigation state and history
     */
    private fun updateNavigationState(newState: NavigationState) {
        val currentHistory = _navigationHistory.value
        _navigationHistory.value = currentHistory + _currentState.value
        _currentState.value = newState
    }
    
    /**
     * Public method to update navigation state (for direct access)
     */
    fun updateNavigationStatePublic(newState: NavigationState) {
        updateNavigationState(newState)
    }
    
    /**
     * Helper methods to extract information from current state
     */
    private fun getCurrentBookId(): Int {
        return when (val state = _currentState.value) {
            is NavigationState.VolumeList -> state.bookId
            is NavigationState.ChapterList -> state.bookId
            is NavigationState.VerseList -> state.bookId
            is NavigationState.TextDetail -> state.bookId
            else -> 0
        }
    }
    
    private fun getCurrentBookLevel(): BookLevel {
        return when (val state = _currentState.value) {
            is NavigationState.VolumeList -> state.bookLevel
            is NavigationState.ChapterList -> state.bookLevel
            is NavigationState.VerseList -> state.bookLevel
            is NavigationState.TextDetail -> state.bookLevel
            else -> BookLevel.LEVEL_3
        }
    }
    
    private fun buildNavigationPath(): String {
        val history = _navigationHistory.value + _currentState.value
        return history.joinToString(" → ") { state ->
            when (state) {
                is NavigationState.BookList -> "Books"
                is NavigationState.VolumeList -> "Volumes"
                is NavigationState.ChapterList -> "Chapters"
                is NavigationState.VerseList -> "Verses"
                is NavigationState.TextDetail -> "Text"
                is NavigationState.SearchResults -> "Search"
            }
        }
    }
    
    /**
     * Reset navigation to book list
     */
    fun resetNavigation() {
        _currentState.value = NavigationState.BookList
        _navigationHistory.value = emptyList()
    }
    
    /**
     * Check if can navigate back
     */
    fun canNavigateBack(): Boolean {
        return _navigationHistory.value.isNotEmpty()
    }
    
    /**
     * Get current navigation breadcrumb
     */
    fun getCurrentBreadcrumb(): String {
        return buildNavigationPath()
    }
}
