package com.kcpd.vedabase.navigation

/**
 * Book Level Enum - Defines the navigation hierarchy for different book types
 */
enum class BookLevel(val value: Int, val description: String) {
    LEVEL_2(2, "Books → Verses → Text Detail"),
    LEVEL_3(3, "Books → Chapters → Verses → Text Detail"), 
    LEVEL_4(4, "Books → Volumes → Chapters → Verses → Text Detail");
    
    companion object {
        fun fromInt(value: Int): BookLevel = when(value) {
            2 -> LEVEL_2
            3 -> LEVEL_3
            4 -> LEVEL_4
            else -> LEVEL_3 // Default to level 3
        }
    }
}

/**
 * Navigation State - Represents current navigation position
 */
sealed class NavigationState {
    object BookList : NavigationState()
    
    data class VolumeList(
        val bookId: Int,
        val bookLevel: BookLevel
    ) : NavigationState()
    
    data class ChapterList(
        val bookId: Int,
        val bookLevel: BookLevel,
        val volumeId: Int? = null
    ) : NavigationState()
    
    data class VerseList(
        val bookId: Int,
        val bookLevel: BookLevel,
        val volumeId: Int? = null,
        val chapterNo: String? = null
    ) : NavigationState()
    
    data class TextDetail(
        val bookId: Int,
        val bookLevel: BookLevel,
        val textIndexId: String,
        val navigationPath: String
    ) : NavigationState()
    
    data class SearchResults(
        val query: String,
        val bookId: Int? = null // Optional book filter
    ) : NavigationState()
}

/**
 * Navigation Step - Individual navigation action
 */
sealed class NavigationStep {
    data class NavigateToVolumes(val bookId: Int) : NavigationStep()
    data class NavigateToChapters(val bookId: Int, val volumeId: Int? = null) : NavigationStep()
    data class NavigateToVerses(val bookId: Int, val volumeId: Int? = null, val chapterNo: String? = null) : NavigationStep()
    data class NavigateToText(val textIndexId: String) : NavigationStep()
    data class NavigateBack(val steps: Int = 1) : NavigationStep()
    data class Search(val query: String, val bookId: Int? = null) : NavigationStep()
}
