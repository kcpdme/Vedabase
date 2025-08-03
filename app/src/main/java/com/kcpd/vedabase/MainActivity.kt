package com.kcpd.vedabase

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kcpd.vedabase.ui.components.BooksScreen
import com.kcpd.vedabase.ui.components.ChaptersScreen
import com.kcpd.vedabase.ui.components.SearchScreen
import com.kcpd.vedabase.ui.components.SettingsScreen
import com.kcpd.vedabase.ui.components.TextScreen
import com.kcpd.vedabase.ui.components.VersesScreen
import com.kcpd.vedabase.ui.navigation.Screen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kcpd.vedabase.ui.viewmodel.BookCheckViewModel
import kotlinx.coroutines.launch
import com.kcpd.vedabase.ui.theme.VedabaseTheme

data class BottomNavItem(
    val screen: Screen,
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
    
    val bottomNavItems = listOf(
        BottomNavItem(
            screen = Screen.Books,
            title = "Books",
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home
        ),
        BottomNavItem(
            screen = Screen.Search,
            title = "Search",
            selectedIcon = Icons.Filled.Search,
            unselectedIcon = Icons.Outlined.Search
        ),
        BottomNavItem(
            screen = Screen.Settings,
            title = "Settings",
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings
        )
    )
    
    var selectedDatabaseUri by remember { mutableStateOf<Uri?>(null) }
    
    val databasePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedDatabaseUri = uri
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
                                if (currentDestination?.hierarchy?.any { it.route == item.screen.route } == true) {
                                    item.selectedIcon
                                } else {
                                    item.unselectedIcon
                                },
                                contentDescription = item.title
                            )
                        },
                        label = { Text(item.title) },
                        selected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true,
                        onClick = {
                            navController.navigate(item.screen.route) {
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
        val bookCheckViewModel: BookCheckViewModel = viewModel()
        val scope = rememberCoroutineScope()
        
        NavHost(
            navController = navController,
            startDestination = Screen.Books.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Books.route) {
                BooksScreen(
                    onImportDatabase = {
                        databasePickerLauncher.launch("*/*")
                    },
                    onBookClick = { bookId ->
                        scope.launch {
                            val isSimple = bookCheckViewModel.isBookSimple(bookId)
                            if (isSimple) {
                                // For level 2 books (simple), go directly to verses screen
                                navController.navigate(Screen.Verses.createRoute(bookId))
                            } else {
                                // For complex books, go to chapters first
                                navController.navigate(Screen.Chapters.createRoute(bookId))
                            }
                        }
                    },
                    databaseUri = selectedDatabaseUri,
                    onDatabaseUriHandled = { selectedDatabaseUri = null }
                )
            }
            
            composable(Screen.Search.route) {
                SearchScreen()
            }
            
            composable(Screen.Settings.route) {
                SettingsScreen()
            }
            
            composable(Screen.BookDetail.route) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull() ?: 0
                // TODO: Implement BookDetailScreen
                Text(
                    text = "Book Detail Screen for Book ID: $bookId",
                    modifier = Modifier.fillMaxSize()
                )
            }
            
            composable(Screen.Chapters.route) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull() ?: 0
                ChaptersScreen(
                    bookId = bookId,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onChapterClick = { bookIdParam, chapterNo ->
                        navController.navigate(Screen.Text.createRoute(bookIdParam, chapterNo))
                    }
                )
            }
            
            composable(Screen.Verses.route) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull() ?: 0
                VersesScreen(
                    bookId = bookId,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onVerseClick = { verseNo ->
                        // For level 2 books, go to verse-specific text screen
                        navController.navigate(Screen.VerseText.createRoute(bookId, verseNo))
                    }
                )
            }
            
            composable(Screen.VerseText.route) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull() ?: 0
                val verseNo = backStackEntry.arguments?.getString("verseNo") ?: "1"
                VerseTextScreen(
                    bookId = bookId,
                    verseNo = verseNo,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
            
            composable(Screen.Text.route) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull() ?: 0
                val chapterNo = backStackEntry.arguments?.getString("chapterNo")?.toIntOrNull() ?: 0
                TextScreen(
                    bookId = bookId,
                    chapterNo = chapterNo,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}