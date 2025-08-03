package com.kcpd.vedabase.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.kcpd.vedabase.data.dao.BookDao
import com.kcpd.vedabase.data.dao.ChapterDao
import com.kcpd.vedabase.data.dao.TextDao
import com.kcpd.vedabase.data.dao.SongsDao
import com.kcpd.vedabase.data.dao.TextNumsDao
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.Chapter
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.model.TextNums
import com.kcpd.vedabase.data.model.Songs
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

class VedabaseRepository(
    private val context: Context,
    private val databaseManager: VedabaseDatabaseManager = VedabaseDatabaseManager.getInstance()
) {
    
    // Trigger to refresh flows when database changes
    private val databaseChangeTrigger = MutableStateFlow(0)
    
    // Helper methods to get current DAOs
    private fun getCurrentBookDao(): BookDao = databaseManager.getCurrentDatabase(context).bookDao()
    private fun getCurrentChapterDao(): ChapterDao = databaseManager.getCurrentDatabase(context).chapterDao()
    private fun getCurrentTextDao(): TextDao = databaseManager.getCurrentDatabase(context).textDao()
    private fun getCurrentSongsDao(): SongsDao = databaseManager.getCurrentDatabase(context).songsDao()
    private fun getCurrentTextNumsDao(): TextNumsDao = databaseManager.getCurrentDatabase(context).textNumsDao()
    
    fun getAllBooks(): Flow<List<Book>> = databaseChangeTrigger.flatMapLatest {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        if (externalHelper != null) {
            flow { emit(externalHelper.getLevel2Books()) }
        } else {
            getCurrentBookDao().getAllBooks()
        }
    }
    
    fun getLevel2Books(): Flow<List<Book>> = databaseChangeTrigger.flatMapLatest {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        if (externalHelper != null) {
            flow { emit(externalHelper.getLevel2Books()) }
        } else {
            getCurrentBookDao().getLevel2Books()
        }
    }
    
    fun getLevel2BooksByType(isSimple: Boolean): Flow<List<Book>> = 
        getCurrentBookDao().getLevel2BooksByType(if (isSimple) 1 else 0)
    
    suspend fun getBookById(bookId: Int): Book? {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        return if (externalHelper != null) {
            externalHelper.getBookById(bookId)
        } else {
            getCurrentBookDao().getBookById(bookId)
        }
    }
    
    fun getChaptersByBookId(bookId: Int): Flow<List<Chapter>> = databaseChangeTrigger.flatMapLatest {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        if (externalHelper != null) {
            flow { emit(externalHelper.getChaptersByBookId(bookId)) }
        } else {
            getCurrentChapterDao().getChaptersByBookId(bookId)
        }
    }
    
    // For level 2 books (isSimple=1), get verses directly without chapters
    fun getVersesForLevel2Book(bookId: Int): Flow<List<TextNums>> = databaseChangeTrigger.flatMapLatest {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        if (externalHelper != null) {
            flow { emit(externalHelper.getVersesForLevel2Book(bookId)) }
        } else {
            // For internal database, fall back to regular TextNums query
            getCurrentTextNumsDao().getTextNumsByBookAndChapter(bookId, 0)
        }
    }
    
    // Get chapters via TextNums table (fallback when chapters table is empty)
    fun getChapterInfoFromTextNums(bookId: Int): Flow<List<TextNums>> = databaseChangeTrigger.flatMapLatest {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        if (externalHelper != null) {
            flow { emit(externalHelper.getChaptersFromTextNums(bookId)) }
        } else {
            getCurrentTextNumsDao().getDistinctChaptersByBookId(bookId)
        }
    }
    
    suspend fun getChapterByBookAndNumber(bookId: Int, chapterNo: Int): Chapter? = 
        getCurrentChapterDao().getChapterByBookAndNumber(bookId, chapterNo)
    
    fun getSongsByBookId(bookId: Int): Flow<List<Songs>> = 
        getCurrentSongsDao().getSongsByBookId(bookId)
    
    // For level 2 books, get all texts (verses) directly
    fun getTextsForLevel2Book(bookId: Int): Flow<List<Text>> = databaseChangeTrigger.flatMapLatest {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        if (externalHelper != null) {
            flow { emit(externalHelper.getTextsForLevel2Book(bookId)) }
        } else {
            // For internal database, fall back to regular text query
            getCurrentTextDao().getTextsByBookAndChapter(bookId, 0)
        }
    }
    
    fun getTextsByBookAndChapter(bookId: Int, chapterNo: Int): Flow<List<Text>> = databaseChangeTrigger.flatMapLatest {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        if (externalHelper != null) {
            flow { emit(externalHelper.getTextsByBookAndChapter(bookId, chapterNo)) }
        } else {
            getCurrentTextDao().getTextsByBookAndChapter(bookId, chapterNo)
        }
    }
    
    // Get texts via TextNums table (proper way for this database structure)
    fun getTextNumsByBookAndChapter(bookId: Int, chapterNo: Int): Flow<List<TextNums>> = databaseChangeTrigger.flatMapLatest {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        if (externalHelper != null) {
            flow { emit(externalHelper.getTextNumsByBookAndChapter(bookId, chapterNo)) }
        } else {
            getCurrentTextNumsDao().getTextNumsByBookAndChapter(bookId, chapterNo)
        }
    }
    
    fun searchTexts(query: String): Flow<List<Text>> = getCurrentTextDao().searchTexts(query)
    
    suspend fun getAllBooksCount(): Int {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        return if (externalHelper != null) {
            externalHelper.getLevel2Books().size
        } else {
            getCurrentBookDao().getAllBooksCount()
        }
    }
    
    suspend fun getLevel2BooksCount(): Int {
        val externalHelper = databaseManager.getExternalDatabaseHelper()
        return if (externalHelper != null) {
            externalHelper.getLevel2Books().size
        } else {
            getCurrentBookDao().getLevel2BooksCount()
        }
    }
    
    suspend fun switchToExternalDatabase(uri: Uri): Result<String> {
        val result = databaseManager.switchToExternalDatabase(context, uri)
        if (result.isSuccess) {
            // Trigger all flows to re-emit with new database
            databaseChangeTrigger.value += 1
        }
        return result
    }
    
    fun switchToInternalDatabase() {
        databaseManager.switchToInternalDatabase()
        // Trigger all flows to re-emit with internal database
        databaseChangeTrigger.value += 1
    }
    
    fun isUsingExternalDatabase(): Boolean = databaseManager.isUsingExternal()
}
