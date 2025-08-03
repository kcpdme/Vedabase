package com.kcpd.vedabase.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.model.TextNums
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

class TextRepository(
    private val context: Context,
    private val databaseManager: VedabaseDatabaseManager = VedabaseDatabaseManager.getInstance(),
    private val databaseChangeTrigger: MutableStateFlow<Int>
) {
    
    private fun getCurrentTextDao() = databaseManager.getCurrentDatabase(context).textDao()
    private fun getCurrentTextNumsDao() = databaseManager.getCurrentDatabase(context).textNumsDao()
    
    // For level 2 books (isSimple=1), get verses directly without chapters
    fun getVersesForLevel2Book(bookId: Int): Flow<List<TextNums>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getVersesFromExternal(externalDatabase, bookId)) }
        } else {
            // For internal database, fall back to regular TextNums query
            getCurrentTextNumsDao().getTextNumsByBookAndChapter(bookId, 0)
        }
    }
    
    // Get text directly by text_id (for level 2 books)
    suspend fun getTextByTextId(textId: String): Text? {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getTextByIdFromExternal(externalDatabase, textId)
        } else {
            // For internal database, convert text_id to int and query
            textId.toIntOrNull()?.let { id ->
                getCurrentTextDao().getTextById(id)
            }
        }
    }
    
    // For level 2 books, get all texts (verses) directly
    fun getTextsForLevel2Book(bookId: Int): Flow<List<Text>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getTextsForLevel2FromExternal(externalDatabase, bookId)) }
        } else {
            // For internal database, fall back to regular text query
            getCurrentTextDao().getTextsByBookAndChapter(bookId, 0)
        }
    }
    
    fun getTextsByBookAndChapter(bookId: Int, chapterNo: Int): Flow<List<Text>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getTextsByChapterFromExternal(externalDatabase, bookId, chapterNo)) }
        } else {
            getCurrentTextDao().getTextsByBookAndChapter(bookId, chapterNo)
        }
    }
    
    // External database operations
    private suspend fun getVersesFromExternal(database: SQLiteDatabase, bookId: Int): List<TextNums> = withContext(Dispatchers.IO) {
        val verses = mutableListOf<TextNums>()
        try {
            val cursor = database.rawQuery(
                """SELECT * FROM textnums 
                WHERE book_id = ? AND txt_no IS NOT NULL
                ORDER BY CAST(txt_no AS INTEGER) ASC""",
                arrayOf(bookId.toString())
            )
            
            cursor.use {
                while (it.moveToNext()) {
                    verses.add(createTextNumsFromCursor(it, null))
                }
            }
        } catch (e: Exception) {
            // Log error
        }
        verses
    }
    
    private suspend fun getTextByIdFromExternal(database: SQLiteDatabase, textId: String): Text? = withContext(Dispatchers.IO) {
        try {
            val cursor = database.rawQuery(
                "SELECT * FROM texts WHERE _id = ?",
                arrayOf(textId)
            )
            
            cursor.use {
                if (it.moveToFirst()) {
                    return@withContext createTextFromCursor(it)
                }
            }
        } catch (e: Exception) {
            // Log error
        }
        null
    }
    
    private suspend fun getTextsForLevel2FromExternal(database: SQLiteDatabase, bookId: Int): List<Text> = withContext(Dispatchers.IO) {
        val texts = mutableListOf<Text>()
        try {
            val cursor = database.rawQuery(
                """SELECT t.* FROM texts t 
                   INNER JOIN textnums tn ON CAST(t._id AS TEXT) = tn.text_id 
                   WHERE tn.book_id = ? 
                   ORDER BY CAST(CASE 
                       WHEN tn.txt_no LIKE '%.%' THEN SUBSTR(tn.txt_no, 1, INSTR(tn.txt_no, '.') - 1)
                       ELSE tn.txt_no 
                   END AS INTEGER) ASC""",
                arrayOf(bookId.toString())
            )
            
            cursor.use {
                while (it.moveToNext()) {
                    texts.add(createTextFromCursor(it))
                }
            }
        } catch (e: Exception) {
            // Log error
        }
        texts
    }
    
    private suspend fun getTextsByChapterFromExternal(database: SQLiteDatabase, bookId: Int, chapterNo: Int): List<Text> = withContext(Dispatchers.IO) {
        val texts = mutableListOf<Text>()
        try {
            val cursor = database.rawQuery(
                """SELECT t.* FROM texts t 
                   INNER JOIN textnums tn ON CAST(t._id AS TEXT) = tn.text_id 
                   WHERE tn.book_id = ? AND tn.ch_no = ? 
                   ORDER BY tn.text_seq_no ASC""",
                arrayOf(bookId.toString(), chapterNo.toString())
            )
            
            cursor.use {
                while (it.moveToNext()) {
                    texts.add(createTextFromCursor(it))
                }
            }
        } catch (e: Exception) {
            // Log error
        }
        texts
    }
    
    // Helper methods
    private fun createTextFromCursor(cursor: android.database.Cursor): Text {
        return Text(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
            sanskrit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("sanskrit")),
            translit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit")),
            translitSearch = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit_srch")),
            translation1 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("transl1")),
            translation2 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("transl2")),
            comment = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("comment"))
        )
    }
    
    private fun createTextNumsFromCursor(cursor: android.database.Cursor, overrideChapterNo: Int?): TextNums {
        return TextNums(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
            bookId = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("book_id")),
            song = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("song")),
            chapterNo = overrideChapterNo ?: cursor.getIntOrNull(cursor.getColumnIndexOrThrow("ch_no")),
            textNo = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("txt_no")),
            preview = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("preview")),
            hasPurport = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("haspurport")) ?: 1,
            service1 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("service1")),
            service2 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("service2")),
            textSeqNo = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("text_seq_no")) ?: 0,
            textOffset = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("text_offset")),
            textSize = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("text_size")),
            textId = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("text_id")),
            images = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("images"))
        )
    }
    
    private fun android.database.Cursor.getIntOrNull(columnIndex: Int): Int? {
        return if (isNull(columnIndex)) null else getInt(columnIndex)
    }
    
    private fun android.database.Cursor.getStringOrNull(columnIndex: Int): String? {
        return if (isNull(columnIndex)) null else getString(columnIndex)
    }
}
