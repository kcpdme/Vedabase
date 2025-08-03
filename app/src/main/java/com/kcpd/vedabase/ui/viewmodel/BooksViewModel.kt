package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.database.VedabaseDatabase
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BooksViewModel(application: Application) : AndroidViewModel(application) {
    
    private val database = VedabaseDatabase.getDatabase(application)
    private val repository = VedabaseRepository(
        database.bookDao(),
        database.chapterDao(),
        database.textDao(),
        database.songsDao(),
        database.textNumsDao(),
        application
    )
    
    private val _uiState = MutableStateFlow(BooksUiState())
    val uiState: StateFlow<BooksUiState> = _uiState.asStateFlow()
    
    val allBooks = repository.getAllBooks()
    
    init {
        checkForExistingBooks()
    }
    
    private fun checkForExistingBooks() {
        viewModelScope.launch {
            val count = repository.getAllBooksCount()
            _uiState.value = _uiState.value.copy(hasBooks = count > 0)
        }
    }
    
    fun importDatabase(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isImporting = true, importError = null)
            
            val result = repository.importDatabase(uri)
            
            result.fold(
                onSuccess = { message ->
                    _uiState.value = _uiState.value.copy(
                        isImporting = false,
                        hasBooks = true,
                        importMessage = message
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isImporting = false,
                        importError = error.message ?: "Unknown error occurred"
                    )
                }
            )
        }
    }
    
    fun filterBooksByType(showSimple: Boolean?) {
        _uiState.value = _uiState.value.copy(filterSimple = showSimple)
    }
    
    fun clearImportMessage() {
        _uiState.value = _uiState.value.copy(importMessage = null)
    }
    
    fun clearImportError() {
        _uiState.value = _uiState.value.copy(importError = null)
    }
}

data class BooksUiState(
    val hasBooks: Boolean = false,
    val isImporting: Boolean = false,
    val importError: String? = null,
    val importMessage: String? = null,
    val filterSimple: Boolean? = null
)
