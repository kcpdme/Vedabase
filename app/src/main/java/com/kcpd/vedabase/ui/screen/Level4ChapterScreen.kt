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
import com.kcpd.vedabase.ui.viewmodel.Level4ChapterViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Level4ChapterScreen(
    bookId: Int,
    cantoNo: String,
    chapterNo: String,
    bookTitle: String,
    onTextClick: (TextIndex) -> Unit,
    onBackClick: () -> Unit = {},
    viewModel: Level4ChapterViewModel = viewModel()
) {
    val texts by viewModel.texts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    
    // Add logging to see what's happening
    LaunchedEffect(texts) {
        Log.d("Level4ChapterScreen", "Texts updated: ${texts.size} items")
        texts.forEach { text ->
            Log.d("Level4ChapterScreen", "Text: txt_no=${text.txtNo}, transl2=${text.transl2?.take(50)}")
        }
    }
    
    LaunchedEffect(isLoading) {
        Log.d("Level4ChapterScreen", "Loading state: $isLoading")
    }
    
    LaunchedEffect(error) {
        error?.let { Log.e("Level4ChapterScreen", "Error: $it") }
    }
    
    // Load texts when screen opens
    LaunchedEffect(bookId, cantoNo, chapterNo) {
        Log.d("Level4ChapterScreen", "Loading chapter texts - Book ID: $bookId, Canto: $cantoNo, Chapter: $chapterNo")
        viewModel.loadChapterTexts(bookId, cantoNo, chapterNo)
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
            
            Column {
                Text(
                    text = bookTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Canto $cantoNo, Chapter $chapterNo",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        // Debug info
        Text(
            text = "Book ID: $bookId | Canto: $cantoNo | Chapter: $chapterNo | Texts: ${texts.size} | Loading: $isLoading",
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
        
        // Texts list
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(texts) { textIndex ->
                Level4TextCard(
                    textIndex = textIndex,
                    onClick = { onTextClick(textIndex) }
                )
            }
        }
    }
}

@Composable
fun Level4TextCard(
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
            // Text number
            Text(
                text = "Text ${textIndex.txtNo}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Preview text (transl2 from textindex)
            val displayText = textIndex.transl2 ?: "Text ${textIndex.txtNo}"
            
            Log.d("Level4TextCard", "Displaying card for txt_no=${textIndex.txtNo}: displayText=${displayText.take(100)}")
            
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
