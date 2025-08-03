package com.kcpd.vedabase.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

class BookRepository(
    private val context: Context,
    private val databaseManager: VedabaseDatabaseManager = VedabaseDatabaseManager.getInstance(),
    private val databaseChangeTrigger: MutableStateFlow<Int>
) {
    
    private fun getCurrentBookDao() = databaseManager.getCurrentDatabase(context).bookDao()
    
    fun getAllBooks(): Flow<List<Book>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getAllBooksFromExternal(externalDatabase)) }
        } else {
            getCurrentBookDao().getAllBooks()
        }
    }
    
    suspend fun getBookById(bookId: Int): Book? {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getBookByIdFromExternal(externalDatabase, bookId)
        } else {
            getCurrentBookDao().getBookById(bookId)
        }
    }
    
    suspend fun getAllBooksCount(): Int {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getLevel2BooksFromExternal(externalDatabase).size
        } else {
            getCurrentBookDao().getAllBooksCount()
        }
    }
    
    // External database operations
    private suspend fun getLevel2BooksFromExternal(database: SQLiteDatabase): List<Book> = withContext(Dispatchers.IO) {
        val books = mutableListOf<Book>()
        try {
            val cursor = database.rawQuery(
                "SELECT * FROM books WHERE levels = 2 ORDER BY sort ASC",
                null
            )
            
            cursor.use {
                while (it.moveToNext()) {
                    books.add(createBookFromCursor(it))
                }
            }
        } catch (e: Exception) {
            // Log error but return empty list
        }
        books
    }
    
    private suspend fun getAllBooksFromExternal(database: SQLiteDatabase): List<Book> = withContext(Dispatchers.IO) {
        val books = mutableListOf<Book>()
        try {
            val cursor = database.rawQuery(
                "SELECT * FROM books ORDER BY sort ASC",
                null
            )
            
            cursor.use {
                while (it.moveToNext()) {
                    books.add(createBookFromCursor(it))
                }
            }
        } catch (e: Exception) {
            // Log error but return empty list
        }
        books
    }
    
    private suspend fun getBookByIdFromExternal(database: SQLiteDatabase, bookId: Int): Book? = withContext(Dispatchers.IO) {
        try {
            val cursor = database.rawQuery(
                "SELECT * FROM books WHERE _id = ?",
                arrayOf(bookId.toString())
            )
            
            cursor.use {
                if (it.moveToFirst()) {
                    return@withContext createBookFromCursor(it)
                }
            }
        } catch (e: Exception) {
            // Log error
        }
        null
    }
    
    private fun createBookFromCursor(cursor: android.database.Cursor): Book {
        return Book(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
            sort = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("sort")),
            author = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("author")),
            title = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("title")),
            desc = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("desc")),
            type = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("type")),
            levels = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("levels")),
            hasSanskrit = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("hasSanskrit")),
            hasPurport = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("hasPurport")),
            hasColorStructure = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("hasColorStructure")),
            isSongBook = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("isSongBook")),
            textSize = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("text_size")),
            purportSize = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("purport_size")),
            textBeginRaw = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("text_begin_raw")),
            textEndRaw = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("text_end_raw")),
            webAbbrev = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("web_abbrev")),
            compareCode = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("compare_code")),
            issue = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("issue")),
            isSimple = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("isSimple"))
        )
    }
    
    private fun android.database.Cursor.getIntOrNull(columnIndex: Int): Int? {
        return if (isNull(columnIndex)) null else getInt(columnIndex)
    }
    
    private fun android.database.Cursor.getStringOrNull(columnIndex: Int): String? {
        return if (isNull(columnIndex)) null else getString(columnIndex)
    }
}
