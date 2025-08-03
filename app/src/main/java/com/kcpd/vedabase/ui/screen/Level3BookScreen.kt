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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.ui.viewmodel.Level3BookViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Level3BookScreen(
    bookId: Int,
    bookTitle: String,
    onChapterClick: (String) -> Unit, // Pass chapter number
    onBackClick: () -> Unit = {},
    viewModel: Level3BookViewModel = viewModel()
) {
    val chapters by viewModel.chapters.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    
    // Add logging to see what's happening
    LaunchedEffect(chapters) {
        Log.d("Level3BookScreen", "Chapters updated: ${chapters.size} items")
        chapters.forEach { chapter ->
            Log.d("Level3BookScreen", "Chapter: ch_no=${chapter.chNo}, title=${chapter.transl2?.take(50)}")
        }
    }
    
    LaunchedEffect(isLoading) {
        Log.d("Level3BookScreen", "Loading state: $isLoading")
    }
    
    LaunchedEffect(error) {
        error?.let { Log.e("Level3BookScreen", "Error: $it") }
    }
    
    // Load chapters when screen opens
    LaunchedEffect(bookId) {
        Log.d("Level3BookScreen", "Loading book chapters with ID: $bookId")
        viewModel.loadLevel3Book(bookId)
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
            text = "Book ID: $bookId | Chapters: ${chapters.size} | Loading: $isLoading",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        // Error message
        error?.let { errorMessage ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = "Error: $errorMessage",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        
        // Loading indicator
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        
        // Chapters list
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(chapters) { chapter ->
                ChapterCard(
                    chapter = chapter,
                    onClick = { 
                        chapter.chNo?.let { chapterNo ->
                            onChapterClick(chapterNo)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ChapterCard(
    chapter: TextIndex,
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
            // Chapter number
            Text(
                text = "Chapter ${chapter.chNo}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Chapter title/description
            val displayText = chapter.transl2 ?: "Chapter ${chapter.chNo}"
            
            Log.d("ChapterCard", "Displaying card for ch_no=${chapter.chNo}: displayText=${displayText.take(100)}")
            
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
