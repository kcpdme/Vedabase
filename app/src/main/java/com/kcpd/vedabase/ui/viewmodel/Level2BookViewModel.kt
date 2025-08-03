package com.kcpd.vedabase.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.navigation.UnifiedNavigationViewModel
import com.kcpd.vedabase.navigation.NavigationContext
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted

/**
 * Level 2 Book Screen ViewModel
 * 
 * Delegates navigation logic to UnifiedNavigationViewModel
 * Focuses only on UI-specific concerns for Level 2 books
 */
class Level2BookViewModel(
    private val navigationViewModel: UnifiedNavigationViewModel
) : ViewModel() {
    
    // Expose relevant navigation state for Level 2 books
    val verses: StateFlow<List<TextIndex>> = navigationViewModel.navigationItems
    val isLoading: StateFlow<Boolean> = navigationViewModel.isLoading
    val error: StateFlow<String?> = navigationViewModel.error
    val breadcrumb: StateFlow<String> = navigationViewModel.currentBreadcrumb
    val canNavigateBack: StateFlow<Boolean> = navigationViewModel.canNavigateBack
    
    // Level 2 specific UI state
    val isLevel2Context: StateFlow<Boolean> = navigationViewModel.currentNavigationState
        .map { state -> 
            navigationViewModel.getCurrentNavigationContext() == NavigationContext.VerseSelection 
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )
    
    /**
     * Navigate to Level 2 book (shows verses directly)
     */
    fun navigateToBook(book: Book) {
        navigationViewModel.navigateToBook(book)
    }
    
    /**
     * Navigate to specific verse/text
     */
    fun navigateToVerse(textIndexId: String) {
        navigationViewModel.navigateToText(textIndexId)
    }
    
    /**
     * Search for texts
     */
    fun search(query: String, bookId: Int? = null) {
        navigationViewModel.search(query, bookId)
    }
    
    /**
     * Load Level 2 book directly (bypassing complex navigation)
     */
    fun loadLevel2Book(bookId: Int) {
        navigationViewModel.loadLevel2BookDirect(bookId)
    }
    
    /**
     * Navigate back
     */
    fun navigateBack() {
        navigationViewModel.navigateBack()
    }
    
    /**
     * Refresh current data
     */
    fun refresh() {
        navigationViewModel.refresh()
    }
    
    /**
     * Clear error message
     */
    fun clearError() {
        navigationViewModel.clearError()
    }
    
    /**
     * Reset to book list
     */
    fun resetNavigation() {
        navigationViewModel.resetNavigation()
    }
}
