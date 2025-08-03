package com.kcpd.vedabase.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kcpd.vedabase.data.model.TextNums
import com.kcpd.vedabase.ui.viewmodel.VersesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VersesScreen(
    bookId: Int,
    onBackClick: () -> Unit,
    onVerseClick: (String) -> Unit,
    versesViewModel: VersesViewModel = viewModel()
) {
    val uiState by versesViewModel.uiState.collectAsState()
    val verses by versesViewModel.verses.collectAsState()
    val selectedBook by versesViewModel.selectedBook.collectAsState()

    LaunchedEffect(bookId) {
        versesViewModel.loadBookAndVerses(bookId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = selectedBook?.title ?: "Verses",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.error != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.error ?: "Unknown error",
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { versesViewModel.clearError() }
                        ) {
                            Text("Retry")
                        }
                    }
                }
                verses.isEmpty() -> {
                    Text(
                        text = "No verses found",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    VersesList(
                        verses = verses,
                        onVerseClick = onVerseClick
                    )
                }
            }
        }
    }
}

@Composable
private fun VersesList(
    verses: List<TextNums>,
    onVerseClick: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(verses) { verse ->
            VerseItem(
                verse = verse,
                onClick = { onVerseClick(verse.textNo ?: "") }
            )
        }
    }
}

@Composable
private fun VerseItem(
    verse: TextNums,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // For level 2 books, treat verses as chapters - show only the preview/description in bigger font
            verse.preview?.let { preview ->
                Text(
                    text = preview,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } ?: run {
                // Fallback if no preview
                Text(
                    text = "Chapter ${verse.textNo}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
