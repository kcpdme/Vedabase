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
import com.kcpd.vedabase.data.model.CantoInfo
import com.kcpd.vedabase.ui.viewmodel.Level4BookViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Level4BookScreen(
    bookId: Int,
    bookTitle: String,
    onCantoClick: (String) -> Unit, // Pass canto/song number
    onBackClick: () -> Unit = {},
    viewModel: Level4BookViewModel = viewModel()
) {
    val cantos by viewModel.cantos.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    
    // Add logging to see what's happening
    LaunchedEffect(cantos) {
        Log.d("Level4BookScreen", "Cantos updated: ${cantos.size} items")
        cantos.forEach { canto ->
            Log.d("Level4BookScreen", "Canto: number=${canto.cantoNumber}, name=${canto.cantoName?.take(50)}")
        }
    }
    
    LaunchedEffect(isLoading) {
        Log.d("Level4BookScreen", "Loading state: $isLoading")
    }
    
    LaunchedEffect(error) {
        error?.let { Log.e("Level4BookScreen", "Error: $it") }
    }
    
    // Load cantos when screen opens
    LaunchedEffect(bookId) {
        Log.d("Level4BookScreen", "Loading book cantos with ID: $bookId")
        viewModel.loadLevel4Book(bookId)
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
            text = "Book ID: $bookId | Cantos: ${cantos.size} | Loading: $isLoading",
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
        
        // Cantos list
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cantos) { canto ->
                CantoCard(
                    canto = canto,
                    onClick = { 
                        onCantoClick(canto.cantoNumber)
                    }
                )
            }
        }
    }
}

@Composable
fun CantoCard(
    canto: CantoInfo,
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
            // Canto number
            Text(
                text = "Canto ${canto.cantoNumber}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Canto name from song table
            val displayText = canto.cantoName ?: "Canto ${canto.cantoNumber}"
            
            Log.d("CantoCard", "Displaying card for canto=${canto.cantoNumber}: name=${displayText.take(100)}")
            
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
