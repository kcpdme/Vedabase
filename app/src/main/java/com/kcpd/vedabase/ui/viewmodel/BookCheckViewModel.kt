package com.kcpd.vedabase.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kcpd.vedabase.data.database.VedabaseDatabase
import com.kcpd.vedabase.data.repository.VedabaseRepository
import kotlinx.coroutines.launch

class BookCheckViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = VedabaseRepository(application)
    
    suspend fun isBookSimple(bookId: Int): Boolean {
        return try {
            val book = repository.getBookById(bookId)
            book?.isSimple == 1
        } catch (e: Exception) {
            false
        }
    }
}
