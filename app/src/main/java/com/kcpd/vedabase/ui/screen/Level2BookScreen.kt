package com.kcpd.vedabase.ui.screen

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
    onBackClick: () -> Unit = {},
    viewModel: Level2BookViewModel = viewModel()
) {
    val verses by viewModel.verses.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val breadcrumb by viewModel.breadcrumb.collectAsState()
    
    // Add logging to see what's happening
    LaunchedEffect(verses) {
        Log.d("Level2BookScreen", "Verses updated: ${verses.size} items")
        verses.forEach { verse ->
            Log.d("Level2BookScreen", "Verse: id=${verse.id}, text=${verse.previewText?.take(50)}")
        }
    }
    
    LaunchedEffect(isLoading) {
        Log.d("Level2BookScreen", "Loading state: $isLoading")
    }
    
    LaunchedEffect(error) {
        error?.let { Log.e("Level2BookScreen", "Error: $it") }
    }
    
    // Load verses when screen opens
    LaunchedEffect(bookId) {
        Log.d("Level2BookScreen", "Loading book with ID: $bookId")
        // Directly call the Level 2 navigation logic
        viewModel.loadLevel2Book(bookId)
    }
    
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
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Text(
                text = bookTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
        
        // Debug info
        Text(
            text = "Book ID: $bookId | Verses: ${verses.size} | Loading: $isLoading",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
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
        
        // Text cards list
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(verses) { textIndex ->
                TextCard(
                    textIndex = textIndex,
                    onClick = { onTextClick(textIndex) }
                )
            }
        }
    }
}

@Composable
fun TextCard(
    textIndex: TextIndex,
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
            val displayText = textIndex.previewText
            
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            // Show transliteration if available
            if (!textIndex.translit.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = textIndex.translit,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
