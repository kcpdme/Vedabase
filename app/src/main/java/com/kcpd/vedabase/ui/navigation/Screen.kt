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
    object Text : Screen("text/{bookId}/{chapterNo}?textId={textId}") {
        fun createRoute(bookId: Int, chapterNo: Int, textId: String? = null) = 
            if (textId != null) "text/$bookId/$chapterNo?textId=$textId" 
            else "text/$bookId/$chapterNo"
    }
    object Verses : Screen("verses/{bookId}") {
        fun createRoute(bookId: Int) = "verses/$bookId"
    }
}
