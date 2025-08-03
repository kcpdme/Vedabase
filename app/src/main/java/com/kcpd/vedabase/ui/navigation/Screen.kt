package com.kcpd.vedabase.ui.navigation

sealed class Screen(val route: String) {
    object Books : Screen("books")
    object Search : Screen("search")
    object Settings : Screen("settings")
    object BookDetail : Screen("book_detail/{bookId}") {
        fun createRoute(bookId: Int) = "book_detail/$bookId"
    }
}
