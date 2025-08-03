package com.kcpd.vedabase.ui.components

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.ui.viewmodel.BooksViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BooksScreen(
    onImportDatabase: () -> Unit,
    onBookClick: (Int) -> Unit,
    databaseUri: Uri? = null,
    onDatabaseUriHandled: () -> Unit = {},
    viewModel: BooksViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val books by viewModel.allBooks.collectAsState(initial = emptyList())
    
    var showFilterMenu by remember { mutableStateOf(false) }
    
    // Handle database import URI
    LaunchedEffect(databaseUri) {
        databaseUri?.let { uri ->
            viewModel.importDatabase(uri)
            onDatabaseUriHandled()
        }
    }
    
    // Show import success message
    uiState.importMessage?.let { message ->
        LaunchedEffect(message) {
            // Auto-clear after showing
            kotlinx.coroutines.delay(3000)
            viewModel.clearImportMessage()
        }
    }
    
    // Show import error
    uiState.importError?.let { error ->
        LaunchedEffect(error) {
            // Auto-clear after showing
            kotlinx.coroutines.delay(5000)
            viewModel.clearImportError()
        }
    }
    
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Top App Bar
        TopAppBar(
            title = { Text("Vedabase Books") },
            actions = {
                if (uiState.hasBooks) {
                    IconButton(onClick = { showFilterMenu = true }) {
                        Icon(Icons.Filled.Menu, contentDescription = "Filter")
                    }
                    DropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Books") },
                            onClick = {
                                viewModel.filterBooksByType(null)
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Simple Books") },
                            onClick = {
                                viewModel.filterBooksByType(true)
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Complex Books") },
                            onClick = {
                                viewModel.filterBooksByType(false)
                                showFilterMenu = false
                            }
                        )
                    }
                }
                IconButton(onClick = onImportDatabase) {
                    Icon(Icons.Filled.Add, contentDescription = "Import Database")
                }
            }
        )
        
        // Content
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isImporting -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                !uiState.hasBooks -> {
                    EmptyBooksState(
                        onImportClick = onImportDatabase,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    BooksList(
                        books = books.filter { book ->
                            when (uiState.filterSimple) {
                                true -> book.isSimple == 1
                                false -> book.isSimple == 0 || book.isSimple == null
                                null -> true
                            }
                        },
                        onBookClick = onBookClick
                    )
                }
            }
            
            // Show messages
            uiState.importMessage?.let { message ->
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            
            uiState.importError?.let { error ->
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = "Error: $error",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyBooksState(
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.Add,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No books available",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Import a Vedabase database to get started",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onImportClick) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Import Database")
        }
    }
}

@Composable
private fun BooksList(
    books: List<Book>,
    onBookClick: (Int) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(books) { book ->
            BookItem(
                book = book,
                onClick = { onBookClick(book.id) }
            )
        }
    }
}

@Composable
private fun BookItem(
    book: Book,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title ?: "Untitled",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    book.author?.let { author ->
                        Text(
                            text = "by $author",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    if (book.isSimple == 1) {
                        AssistChip(
                            onClick = { },
                            label = { Text("Simple") }
                        )
                    }
                }
            }
            
            book.desc?.let { desc ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
