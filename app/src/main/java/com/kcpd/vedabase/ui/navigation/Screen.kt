package com.kcpd.vedabase.ui.navigation

sealed class Screen(val route: String) {
    object Books : Screen("books")
    object Search : Screen("search")
    object Settings : Screen("settings")
    object BookDetail : Screen("book_detail/{bookId}") {
        fun createRoute(bookId: Int) = "book_detail/$bookId"
    }
    object Chapters : Screen("chapters/{bookId}") {
        fun createRoute(bookId: Int) = "chapters/$bookId"
    }
    object Text : Screen("text/{bookId}/{chapterNo}") {
        fun createRoute(bookId: Int, chapterNo: Int) = "text/$bookId/$chapterNo"
    }
    object Verses : Screen("verses/{bookId}") {
        fun createRoute(bookId: Int) = "verses/$bookId"
    }
    object VerseText : Screen("verse_text/{bookId}/{verseNo}") {
        fun createRoute(bookId: Int, verseNo: String) = "verse_text/$bookId/$verseNo"
    }
}
