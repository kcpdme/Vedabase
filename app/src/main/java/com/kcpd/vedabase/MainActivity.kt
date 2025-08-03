package com.kcpd.vedabase

import android.app.Application
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kcpd.vedabase.ui.screen.BooksListScreen
import com.kcpd.vedabase.ui.screen.Level2BookScreen
import com.kcpd.vedabase.ui.screen.Level2TextScreen
import com.kcpd.vedabase.ui.screen.Level3BookScreen
import com.kcpd.vedabase.ui.screen.Level3ChapterScreen
import com.kcpd.vedabase.ui.theme.VedabaseTheme
import com.kcpd.vedabase.navigation.UnifiedNavigationViewModel
import com.kcpd.vedabase.navigation.VedabaseNavigationManager
import com.kcpd.vedabase.ui.viewmodel.Level2BookViewModel
import com.kcpd.vedabase.ui.viewmodel.Level2TextViewModel
import com.kcpd.vedabase.ui.viewmodel.Level3BookViewModel
import com.kcpd.vedabase.ui.viewmodel.Level3ChapterViewModel
import com.kcpd.vedabase.ui.viewmodel.BooksListViewModel
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.repository.VedabaseRepository

// Navigation destinations
sealed class NavDestination(val route: String) {
    object Books : NavDestination("books")
    object Search : NavDestination("search")
    object Settings : NavDestination("settings")
    object BookDetail : NavDestination("book_detail/{bookId}") {
        fun createRoute(bookId: Int) = "book_detail/$bookId"
    }
    object Level3BookChapters : NavDestination("level3_book/{bookId}") {
        fun createRoute(bookId: Int) = "level3_book/$bookId"
    }
    object Level3ChapterTexts : NavDestination("level3_chapter/{bookId}/{chapterNo}") {
        fun createRoute(bookId: Int, chapterNo: String) = "level3_chapter/$bookId/$chapterNo"
    }
    object TextDetail : NavDestination("text_detail/{textId}") {
        fun createRoute(textId: String) = "text_detail/$textId"
    }
}

// Bottom navigation item
data class BottomNavItem(
    val destination: NavDestination,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VedabaseTheme {
                VedabaseApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VedabaseApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val application = context.applicationContext as Application
    
    val bottomNavItems = listOf(
        BottomNavItem(
            destination = NavDestination.Books,
            title = "Books",
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home
        ),
        BottomNavItem(
            destination = NavDestination.Search,
            title = "Search",
            selectedIcon = Icons.Filled.Search,
            unselectedIcon = Icons.Outlined.Search
        ),
        BottomNavItem(
            destination = NavDestination.Settings,
            title = "Settings",
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings
        )
    )

    // Create ViewModelFactory for enterprise navigation
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return when (modelClass) {
                UnifiedNavigationViewModel::class.java -> {
                    val repository = VedabaseRepository(application)
                    val navigationManager = VedabaseNavigationManager(repository)
                    UnifiedNavigationViewModel(navigationManager) as T
                }
                BooksListViewModel::class.java -> {
                    BooksListViewModel(application) as T
                }
                Level2BookViewModel::class.java -> {
                    val repository = VedabaseRepository(application)
                    val navigationManager = VedabaseNavigationManager(repository)
                    val unifiedViewModel = UnifiedNavigationViewModel(navigationManager)
                    Level2BookViewModel(unifiedViewModel) as T
                }
                Level2TextViewModel::class.java -> {
                    Level2TextViewModel(application) as T
                }
                Level3BookViewModel::class.java -> {
                    Level3BookViewModel(application) as T
                }
                Level3ChapterViewModel::class.java -> {
                    Level3ChapterViewModel(application) as T
                }
                else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
    
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                if (currentDestination?.hierarchy?.any { it.route == item.destination.route } == true) {
                                    item.selectedIcon
                                } else {
                                    item.unselectedIcon
                                },
                                contentDescription = item.title
                            )
                        },
                        label = { Text(item.title) },
                        selected = currentDestination?.hierarchy?.any { it.route == item.destination.route } == true,
                        onClick = {
                            navController.navigate(item.destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavDestination.Books.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavDestination.Books.route) {
                val booksViewModel: BooksListViewModel = viewModel(factory = factory)
                BooksListScreen(
                    onBookClick = { book ->
                        // Navigate based on book level
                        when (book.levels) {
                            2 -> navController.navigate(NavDestination.BookDetail.createRoute(book.id))
                            3 -> navController.navigate(NavDestination.Level3BookChapters.createRoute(book.id))
                            else -> navController.navigate(NavDestination.BookDetail.createRoute(book.id)) // Default to Level 2 for other levels
                        }
                    },
                    viewModel = booksViewModel
                )
            }
            
            composable(NavDestination.BookDetail.route) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull() ?: 1
                val unifiedNavigationViewModel: UnifiedNavigationViewModel = viewModel(factory = factory)
                val level2BookViewModel: Level2BookViewModel = viewModel(factory = factory)
                
                // Get book title from repository
                var bookTitle by remember { mutableStateOf("Book $bookId") }
                val repository = remember { VedabaseRepository(application) }
                
                LaunchedEffect(bookId) {
                    try {
                        val book = repository.getBookById(bookId)
                        bookTitle = book?.title ?: "Book $bookId"
                    } catch (e: Exception) {
                        bookTitle = "Book $bookId"
                    }
                }
                
                Level2BookScreen(
                    bookId = bookId,
                    bookTitle = bookTitle,
                    onTextClick = { textIndex: TextIndex ->
                        navController.navigate(NavDestination.TextDetail.createRoute(textIndex.id))
                    },
                    onBackClick = {
                        navController.popBackStack()
                    },
                    viewModel = level2BookViewModel
                )
            }
            
            composable(NavDestination.Level3BookChapters.route) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull() ?: 1
                val level3BookViewModel: Level3BookViewModel = viewModel(factory = factory)
                
                // Get book title from repository
                var bookTitle by remember { mutableStateOf("Book $bookId") }
                val repository = remember { VedabaseRepository(application) }
                
                LaunchedEffect(bookId) {
                    try {
                        val book = repository.getBookById(bookId)
                        bookTitle = book?.title ?: "Book $bookId"
                    } catch (e: Exception) {
                        bookTitle = "Book $bookId"
                    }
                }
                
                Level3BookScreen(
                    bookId = bookId,
                    bookTitle = bookTitle,
                    onChapterClick = { chapterNo: String ->
                        navController.navigate(NavDestination.Level3ChapterTexts.createRoute(bookId, chapterNo))
                    },
                    onBackClick = {
                        navController.popBackStack()
                    },
                    viewModel = level3BookViewModel
                )
            }
            
            composable(NavDestination.Level3ChapterTexts.route) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull() ?: 1
                val chapterNo = backStackEntry.arguments?.getString("chapterNo") ?: "1"
                val level3ChapterViewModel: Level3ChapterViewModel = viewModel(factory = factory)
                
                // Get book title from repository
                var bookTitle by remember { mutableStateOf("Book $bookId") }
                val repository = remember { VedabaseRepository(application) }
                
                LaunchedEffect(bookId) {
                    try {
                        val book = repository.getBookById(bookId)
                        bookTitle = book?.title ?: "Book $bookId"
                    } catch (e: Exception) {
                        bookTitle = "Book $bookId"
                    }
                }
                
                Level3ChapterScreen(
                    bookId = bookId,
                    chapterNo = chapterNo,
                    bookTitle = bookTitle,
                    onTextClick = { textIndex: TextIndex ->
                        navController.navigate(NavDestination.TextDetail.createRoute(textIndex.id))
                    },
                    onBackClick = {
                        navController.popBackStack()
                    },
                    viewModel = level3ChapterViewModel
                )
            }
            
            composable(NavDestination.TextDetail.route) { backStackEntry ->
                val textId = backStackEntry.arguments?.getString("textId") ?: ""
                val level2TextViewModel: Level2TextViewModel = viewModel(factory = factory)
                
                Level2TextScreen(
                    textId = textId,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    viewModel = level2TextViewModel
                )
            }
            
            composable(NavDestination.Search.route) {
                // TODO: Implement search screen
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text("Search Screen - Coming Soon")
                }
            }
            
            composable(NavDestination.Settings.route) {
                // TODO: Implement settings screen
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text("Settings Screen - Coming Soon")
                }
            }
        }
    }
}
