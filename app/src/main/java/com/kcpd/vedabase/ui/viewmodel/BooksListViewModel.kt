package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.repository.VedabaseRepository
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Books List Screen ViewModel
 * Handles database import and book listing functionality
 */
class BooksListViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    private val databaseManager = VedabaseDatabaseManager.getInstance()
    
    // UI State
    private val _books = MutableStateFlow<List<Book>>(emptyList())
    val books: StateFlow<List<Book>> = _books.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _isDatabaseImported = MutableStateFlow(false)
    val isDatabaseImported: StateFlow<Boolean> = _isDatabaseImported.asStateFlow()
    
    init {
        checkDatabaseStatus()
        loadBooks()
    }
    
    /**
     * Check if database is already imported
     */
    private fun checkDatabaseStatus() {
        viewModelScope.launch {
            try {
                val bookCount = repository.getAllBooksCount()
                _isDatabaseImported.value = bookCount > 0
            } catch (e: Exception) {
                _isDatabaseImported.value = false
            }
        }
    }
    
    /**
     * Load books from repository
     */
    private fun loadBooks() {
        _isLoading.value = true
        _error.value = null
        
        repository.getAllBooks()
            .onEach { bookList ->
                _books.value = bookList
                _isLoading.value = false
                _isDatabaseImported.value = bookList.isNotEmpty()
            }
            .catch { exception ->
                _error.value = exception.message ?: "Failed to load books"
                _isLoading.value = false
                _isDatabaseImported.value = false
            }
            .launchIn(viewModelScope)
    }
    
    /**
     * Import database from URI
     */
    fun importDatabase(uri: Uri) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                
                // Use the database manager to switch to external database
                val result = databaseManager.switchToExternalDatabase(getApplication(), uri)
                
                if (result.isSuccess) {
                    // Reload books from the new database
                    loadBooks()
                } else {
                    _error.value = result.exceptionOrNull()?.message 
                        ?: "Failed to import database. Please check if the file is a valid Vedabase database."
                    _isLoading.value = false
                }
                
            } catch (e: Exception) {
                _error.value = "Failed to import database: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Retry loading after error
     */
    fun retryLoading() {
        loadBooks()
    }
    
    /**
     * Get book by ID
     */
    suspend fun getBookById(bookId: Int): Book? {
        return try {
            repository.getBookById(bookId)
        } catch (e: Exception) {
            null
        }
    }
}
