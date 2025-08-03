package com.kcpd.vedabase.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.kcpd.vedabase.data.model.Chapter
import com.kcpd.vedabase.data.model.TextNums
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

class ChapterRepository(
    private val context: Context,
    private val databaseManager: VedabaseDatabaseManager = VedabaseDatabaseManager.getInstance(),
    private val databaseChangeTrigger: MutableStateFlow<Int>
) {
    
    private fun getCurrentChapterDao() = databaseManager.getCurrentDatabase(context).chapterDao()
    private fun getCurrentTextNumsDao() = databaseManager.getCurrentDatabase(context).textNumsDao()
    
    fun getChaptersByBookId(bookId: Int): Flow<List<Chapter>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getChaptersFromExternal(externalDatabase, bookId)) }
        } else {
            getCurrentChapterDao().getChaptersByBookId(bookId)
        }
    }
    
    // Get chapters via TextNums table (fallback when chapters table is empty)
    fun getChapterInfoFromTextNums(bookId: Int): Flow<List<TextNums>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getChaptersFromTextNumsExternal(externalDatabase, bookId)) }
        } else {
            getCurrentTextNumsDao().getDistinctChaptersByBookId(bookId)
        }
    }
    
    suspend fun getChapterByBookAndNumber(bookId: Int, chapterNo: Int): Chapter? = 
        getCurrentChapterDao().getChapterByBookAndNumber(bookId, chapterNo)
    
    // External database operations
    private suspend fun getChaptersFromExternal(database: SQLiteDatabase, bookId: Int): List<Chapter> = withContext(Dispatchers.IO) {
        val chapters = mutableListOf<Chapter>()
        try {
            val cursor = database.rawQuery(
                "SELECT * FROM chapters WHERE book_id = ? ORDER BY ch_no ASC",
                arrayOf(bookId.toString())
            )
            
            cursor.use {
                while (it.moveToNext()) {
                    chapters.add(createChapterFromCursor(it))
                }
            }
        } catch (e: Exception) {
            // Log error
        }
        chapters
    }
    
    private suspend fun getChaptersFromTextNumsExternal(database: SQLiteDatabase, bookId: Int): List<TextNums> = withContext(Dispatchers.IO) {
        val chapters = mutableListOf<TextNums>()
        try {
            val cursor = database.rawQuery(
                """SELECT DISTINCT book_id, ch_no, preview 
                   FROM textnums 
                   WHERE book_id = ? AND ch_no IS NOT NULL AND ch_no != 0
                   ORDER BY ch_no ASC""",
                arrayOf(bookId.toString())
            )
            
            cursor.use {
                while (it.moveToNext()) {
                    chapters.add(createTextNumsFromCursor(it))
                }
            }
        } catch (e: Exception) {
            // Log error
        }
        chapters
    }
    
    // Helper methods
    private fun createChapterFromCursor(cursor: android.database.Cursor): Chapter {
        return Chapter(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
            bookId = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("book_id")),
            book = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("book")),
            song = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("song")),
            number = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("ch_no")),
            title = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("title_en")),
            desc = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("summary")),
            colorBackground = null, // Not available in external DB
            colorForeground = null, // Not available in external DB
            textSize = 0,
            purportSize = 0,
            prevSizeT = null, // Not available in external DB
            prevSizeP = null  // Not available in external DB
        )
    }
    
    private fun createTextNumsFromCursor(cursor: android.database.Cursor): TextNums {
        return TextNums(
            id = 0, // Not used for chapter display
            bookId = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("book_id")),
            song = null,
            chapterNo = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("ch_no")),
            textNo = null,
            preview = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("preview")),
            hasPurport = 1,
            service1 = null,
            service2 = null,
            textSeqNo = 0,
            textOffset = null,
            textSize = null,
            textId = null,
            images = null
        )
    }
    
    private fun android.database.Cursor.getIntOrNull(columnIndex: Int): Int? {
        return if (isNull(columnIndex)) null else getInt(columnIndex)
    }
    
    private fun android.database.Cursor.getStringOrNull(columnIndex: Int): String? {
        return if (isNull(columnIndex)) null else getString(columnIndex)
    }
}
