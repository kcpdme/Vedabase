package com.kcpd.vedabase.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import com.kcpd.vedabase.navigation.BookLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

class TextIndexRepository(
    private val context: Context,
    private val databaseManager: VedabaseDatabaseManager = VedabaseDatabaseManager.getInstance(),
    private val databaseChangeTrigger: MutableStateFlow<Int>
) {
    
    // ===== NAVIGATION METHODS USING TEXTINDEX =====
    
    // Get navigation items based on book level
    fun getBookNavigation(bookId: Int, bookLevel: BookLevel): Flow<List<TextIndex>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            when (bookLevel) {
                BookLevel.LEVEL_2 -> flow { emit(getLevel2NavigationFromExternal(externalDatabase, bookId)) }
                BookLevel.LEVEL_3 -> flow { emit(getLevel3NavigationFromExternal(externalDatabase, bookId)) }
                BookLevel.LEVEL_4 -> flow { emit(getLevel4NavigationFromExternal(externalDatabase, bookId)) }
            }
        } else {
            flow { emit(emptyList<TextIndex>()) }
        }
    }
    
    // Legacy method with boolean parameter for backward compatibility
    fun getBookNavigation(bookId: Int, isLevel2Book: Boolean): Flow<List<TextIndex>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            if (isLevel2Book) {
                flow { emit(getLevel2NavigationFromExternal(externalDatabase, bookId)) }
            } else {
                flow { emit(getLevel3NavigationFromExternal(externalDatabase, bookId)) }
            }
        } else {
            flow { emit(emptyList<TextIndex>()) }
        }
    }
    
    // Direct access versions for navigation manager
    suspend fun getBookNavigationDirect(bookId: Int, bookLevel: BookLevel): List<TextIndex> {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            when (bookLevel) {
                BookLevel.LEVEL_2 -> getLevel2NavigationFromExternal(externalDatabase, bookId)
                BookLevel.LEVEL_3 -> getLevel3NavigationFromExternal(externalDatabase, bookId)
                BookLevel.LEVEL_4 -> getLevel4NavigationFromExternal(externalDatabase, bookId)
            }
        } else {
            emptyList()
        }
    }
    
    // Get chapters for level 3 and 4 books
    fun getBookChapters(bookId: Int): Flow<List<TextIndex>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getBookChaptersFromExternal(externalDatabase, bookId)) }
        } else {
            flow { emit(emptyList<TextIndex>()) }
        }
    }
    
    // Get verses/texts for a specific chapter (level 3 and 4 books)
    fun getChapterTexts(bookId: Int, chapterNo: String): Flow<List<TextIndex>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getChapterTextsFromExternal(externalDatabase, bookId, chapterNo)) }
        } else {
            flow { emit(emptyList<TextIndex>()) }
        }
    }
    
    suspend fun getChapterTextsDirect(bookId: Int, chapterNo: String): List<TextIndex> {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getChapterTextsFromExternal(externalDatabase, bookId, chapterNo)
        } else {
            emptyList()
        }
    }
    
    // Get texts for level 4 books (after selecting chapter and verse group)
    fun getVerseTexts(bookId: Int, chapterNo: String, verseGroup: String): Flow<List<TextIndex>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(getVerseTextsFromExternal(externalDatabase, bookId, chapterNo, verseGroup)) }
        } else {
            flow { emit(emptyList<TextIndex>()) }
        }
    }
    
    suspend fun getVerseTextsDirect(bookId: Int, chapterNo: String, verseGroup: String): List<TextIndex> {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getVerseTextsFromExternal(externalDatabase, bookId, chapterNo, verseGroup)
        } else {
            emptyList()
        }
    }
    
    // Get specific text navigation item
    suspend fun getTextNavigation(bookId: Int, txtNo: String): TextIndex? {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getTextNavigationFromExternal(externalDatabase, bookId, txtNo)
        } else {
            null
        }
    }
    
    // ===== TEXT CONTENT METHODS USING TEXTS TABLE =====
    
    suspend fun getFullTextContent(textIndexId: String): Text? {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getFullTextContentFromExternal(externalDatabase, textIndexId)
        } else {
            null
        }
    }
    
    // Search functionality using FTS
    fun searchTexts(searchQuery: String): Flow<List<TextIndex>> = databaseChangeTrigger.flatMapLatest {
        val externalDatabase = databaseManager.getExternalDatabase()
        if (externalDatabase != null) {
            flow { emit(searchTextIndexFromExternal(externalDatabase, searchQuery)) }
        } else {
            flow { emit(emptyList<TextIndex>()) }
        }
    }
    
    // ===== PRIVATE IMPLEMENTATION METHODS =====
    
    private suspend fun getLevel2NavigationFromExternal(database: SQLiteDatabase, bookId: Int): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM textindex 
            WHERE bookid = ? 
            ORDER BY CAST(textno AS INTEGER)
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString()))
        val result = mutableListOf<TextIndex>()
        
        cursor.use {
            while (it.moveToNext()) {
                result.add(createTextIndexFromCursor(it))
            }
        }
        
        result
    }
    
    private suspend fun getLevel3NavigationFromExternal(database: SQLiteDatabase, bookId: Int): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT DISTINCT chaptno, MIN(textno) as textno, 
                   CASE WHEN COUNT(*) > 1 
                        THEN 'Chapter ' || chaptno || ' (' || COUNT(*) || ' texts)'
                        ELSE transl2 
                   END as transl2,
                   transl3, bookid, volume, levels
            FROM textindex 
            WHERE bookid = ? 
            GROUP BY chaptno 
            ORDER BY CAST(chaptno AS INTEGER)
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString()))
        val result = mutableListOf<TextIndex>()
        
        cursor.use {
            while (it.moveToNext()) {
                result.add(createTextIndexFromCursor(it))
            }
        }
        
        result
    }
    
    private suspend fun getLevel4NavigationFromExternal(database: SQLiteDatabase, bookId: Int): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT DISTINCT chaptno, MIN(textno) as textno,
                   'Chapter ' || chaptno as transl2,
                   'Volume navigation' as transl3,
                   bookid, volume, levels
            FROM textindex 
            WHERE bookid = ? 
            GROUP BY chaptno, volume 
            ORDER BY CAST(volume AS INTEGER), CAST(chaptno AS INTEGER)
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString()))
        val result = mutableListOf<TextIndex>()
        
        cursor.use {
            while (it.moveToNext()) {
                result.add(createTextIndexFromCursor(it))
            }
        }
        
        result
    }
    
    private suspend fun getBookChaptersFromExternal(database: SQLiteDatabase, bookId: Int): List<TextIndex> = withContext(Dispatchers.IO) {
        getLevel3NavigationFromExternal(database, bookId)
    }
    
    private suspend fun getChapterTextsFromExternal(database: SQLiteDatabase, bookId: Int, chapterNo: String): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM textindex 
            WHERE bookid = ? AND chaptno = ? 
            ORDER BY CAST(textno AS INTEGER)
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString(), chapterNo))
        val result = mutableListOf<TextIndex>()
        
        cursor.use {
            while (it.moveToNext()) {
                result.add(createTextIndexFromCursor(it))
            }
        }
        
        result
    }
    
    private suspend fun getVerseTextsFromExternal(database: SQLiteDatabase, bookId: Int, chapterNo: String, verseGroup: String): List<TextIndex> = withContext(Dispatchers.IO) {
        // For level 4 books, filter by verse group
        val query = """
            SELECT * FROM textindex 
            WHERE bookid = ? AND chaptno = ? AND textno LIKE ?
            ORDER BY CAST(textno AS INTEGER)
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString(), chapterNo, "$verseGroup%"))
        val result = mutableListOf<TextIndex>()
        
        cursor.use {
            while (it.moveToNext()) {
                result.add(createTextIndexFromCursor(it))
            }
        }
        
        result
    }
    
    private suspend fun getTextNavigationFromExternal(database: SQLiteDatabase, bookId: Int, txtNo: String): TextIndex? = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM textindex 
            WHERE bookid = ? AND textno = ?
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString(), txtNo))
        
        cursor.use {
            if (it.moveToFirst()) {
                createTextIndexFromCursor(it)
            } else {
                null
            }
        }
    }
    
    private suspend fun getFullTextContentFromExternal(database: SQLiteDatabase, textIndexId: String): Text? = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM texts 
            WHERE textid = ?
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(textIndexId))
        
        cursor.use {
            if (it.moveToFirst()) {
                createTextFromCursor(it)
            } else {
                null
            }
        }
    }
    
    private suspend fun searchTextIndexFromExternal(database: SQLiteDatabase, searchQuery: String): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM textindex 
            WHERE textindex MATCH ? 
            ORDER BY bookid, CAST(chaptno AS INTEGER), CAST(textno AS INTEGER)
            LIMIT 100
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(searchQuery))
        val result = mutableListOf<TextIndex>()
        
        cursor.use {
            while (it.moveToNext()) {
                result.add(createTextIndexFromCursor(it))
            }
        }
        
        result
    }
    
    private fun createTextIndexFromCursor(cursor: android.database.Cursor): TextIndex {
        return TextIndex(
            id = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("_id")) ?: "",
            bookId = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("bookid")) ?: "",
            song = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("volume")),
            chNo = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("chaptno")),
            txtNo = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("textno")),
            translit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit")),
            transl2 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("transl2")),
            comment = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("comment"))
        )
    }
    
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
    
    private fun android.database.Cursor.getStringOrNull(columnIndex: Int): String? {
        return if (isNull(columnIndex)) null else getString(columnIndex)
    }
}
