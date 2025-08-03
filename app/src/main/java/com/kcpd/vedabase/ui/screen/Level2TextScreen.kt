package com.kcpd.vedabase.ui.screen

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kcpd.vedabase.ui.viewmodel.Level2TextViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Level2TextScreen(
    textId: String,
    onBackClick: () -> Unit,
    viewModel: Level2TextViewModel = viewModel()
) {
    val textData by viewModel.textData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    
    // Add logging to see what's happening
    LaunchedEffect(textData) {
        Log.d("Level2TextScreen", "Text data updated: ${textData?.id}")
    }
    
    LaunchedEffect(isLoading) {
        Log.d("Level2TextScreen", "Loading state: $isLoading")
    }
    
    LaunchedEffect(error) {
        error?.let { Log.e("Level2TextScreen", "Error: $it") }
    }
    
    // Load text when screen opens
    LaunchedEffect(textId) {
        Log.d("Level2TextScreen", "Loading text with ID: $textId")
        viewModel.loadText(textId)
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
                text = "Text Details",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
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
        
        // Error message
        error?.let { errorMessage ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = errorMessage,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
        
        // Text content
        textData?.let { text ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Text ID and reference info
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Text ${text.id}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                
                // Sanskrit text (if available)
                text.sanskrit?.let { sanskrit ->
                    if (sanskrit.isNotBlank()) {
                        TextSection(
                            title = "Sanskrit",
                            content = sanskrit,
                            textStyle = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                // Transliteration (if available)
                text.translit?.let { translit ->
                    if (translit.isNotBlank()) {
                        TextSection(
                            title = "Transliteration",
                            content = translit,
                            textStyle = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                
                // Translation 1 (if available)
                text.translation1?.let { translation1 ->
                    if (translation1.isNotBlank()) {
                        TextSection(
                            title = "Translation",
                            content = translation1,
                            textStyle = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                
                // Translation 2 (if available)
                text.translation2?.let { translation2 ->
                    if (translation2.isNotBlank()) {
                        TextSection(
                            title = "Translation 2",
                            content = translation2,
                            textStyle = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                
                // Comment/Purport (if available)
                text.comment?.let { comment ->
                    if (comment.isNotBlank()) {
                        TextSection(
                            title = "Purport",
                            content = comment,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                
                // Add some bottom spacing
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun TextSection(
    title: String,
    content: String,
    textStyle: androidx.compose.ui.text.TextStyle,
    fontWeight: FontWeight
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Text(
                text = content,
                style = textStyle,
                fontWeight = fontWeight,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (title == "Sanskrit") TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
