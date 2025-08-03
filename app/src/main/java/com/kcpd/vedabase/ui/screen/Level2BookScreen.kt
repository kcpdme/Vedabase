package com.kcpd.vedabase.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.ui.viewmodel.Level2BookViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Level2BookScreen(
    bookId: Int,
    bookTitle: String,
    onTextClick: (TextIndex) -> Unit,
    viewModel: Level2BookViewModel = viewModel()
) {
    val verses by viewModel.verses.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val breadcrumb by viewModel.breadcrumb.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    
    // Load verses when screen opens
    LaunchedEffect(bookId) {
        // For Level 2 books, we need to create a Book object and navigate to it
        // This is a simplified approach - in a real app, you'd get the Book from repository
        val book = Book(
            id = bookId,
            sort = null,
            author = null,
            title = bookTitle,
            desc = null,
            type = null,
            levels = 2, // Level 2 book
            hasSanskrit = null,
            hasPurport = null,
            hasColorStructure = null,
            isSongBook = null,
            textSize = null,
            purportSize = null,
            textBeginRaw = null,
            textEndRaw = null,
            webAbbrev = null,
            compareCode = null,
            issue = null,
            isSimple = null
        )
        viewModel.navigateToBook(book)
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = bookTitle,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { 
                searchQuery = it
                if (it.isNotEmpty()) {
                    viewModel.search(it, bookId)
                }
            },
            label = { Text("Search texts...") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            singleLine = true
        )
        
        // Loading indicator
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        
        // Show search results or text cards
        val displayItems = verses
        
        // Text cards list
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(displayItems) { textIndex ->
                TextCard(
                    textIndex = textIndex,
                    searchQuery = searchQuery,
                    onClick = { onTextClick(textIndex) }
                )
            }
        }
        
        // No results message
        if (searchQuery.isNotBlank() && verses.isEmpty() && !isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No texts found for \"$searchQuery\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun TextCard(
    textIndex: TextIndex,
    searchQuery: String = "",
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Verse number
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = textIndex.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                if (textIndex.chNo != "0") {
                    Text(
                        text = "Chapter ${textIndex.chNo}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Preview text (transl2 from textindex)
            val displayText = if (searchQuery.isNotBlank()) {
                textIndex.getSearchSnippet(searchQuery)
            } else {
                textIndex.previewText
            }
            
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            // Show transliteration if available
            if (!textIndex.translit.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = textIndex.translit,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun TextDetailScreen(
    textIndex: TextIndex,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header with back button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            TextButton(onClick = onBackClick) {
                Text("← Back")
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Text(
                text = textIndex.displayTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        
        // Full text content (comment column from textindex)
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Sanskrit transliteration
                if (!textIndex.translit.isNullOrBlank()) {
                    Text(
                        text = textIndex.translit,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                
                // Translation
                if (!textIndex.transl2.isNullOrBlank()) {
                    Text(
                        text = textIndex.transl2,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                // Full commentary (comment column)
                if (!textIndex.comment.isNullOrBlank()) {
                    Text(
                        text = "Commentary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = textIndex.comment,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.4,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
