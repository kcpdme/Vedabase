package com.kcpd.vedabase.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import com.kcpd.vedabase.navigation.BookLevel
import com.kcpd.vedabase.utils.HtmlParser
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
    
    // Get raw HTML content (unparsed) for advanced formatting
    suspend fun getFullTextContentRaw(textIndexId: String): Text? {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getFullTextContentRawFromExternal(externalDatabase, textIndexId)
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
            WHERE book_id = ? 
            ORDER BY CAST(txt_no AS INTEGER)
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
            SELECT DISTINCT _id, book_id, song, ch_no, MIN(txt_no) as txt_no, translit,
                   CASE WHEN COUNT(*) > 1 
                        THEN 'Chapter ' || ch_no || ' (' || COUNT(*) || ' texts)'
                        ELSE transl2 
                   END as transl2,
                   comment
            FROM textindex 
            WHERE book_id = ? 
            GROUP BY ch_no 
            ORDER BY CAST(ch_no AS INTEGER)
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
        // For Level 4, return cantos (songs) first
        val query = """
            SELECT DISTINCT book_id, song, MIN(ch_no) as ch_no, MIN(txt_no) as txt_no,
                   'Canto ' || song as transl2,
                   'Canto navigation' as translit,
                   MIN(_id) as _id, comment
            FROM textindex 
            WHERE book_id = ? 
            GROUP BY song 
            ORDER BY CAST(song AS INTEGER)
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
    
    // Get chapters for a specific canto (Level 4 -> Level 4 Canto)
    suspend fun getLevel4CantoChapters(bookId: Int, cantoNo: String): List<TextIndex> {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getLevel4CantoChaptersFromExternal(externalDatabase, bookId, cantoNo)
        } else {
            emptyList()
        }
    }
    
    private suspend fun getLevel4CantoChaptersFromExternal(database: SQLiteDatabase, bookId: Int, cantoNo: String): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT DISTINCT _id, book_id, song, ch_no, MIN(txt_no) as txt_no, translit,
                   CASE WHEN COUNT(*) > 1 
                        THEN 'Chapter ' || ch_no || ' (' || COUNT(*) || ' texts)'
                        ELSE transl2 
                   END as transl2,
                   comment
            FROM textindex 
            WHERE book_id = ? AND song = ?
            GROUP BY ch_no 
            ORDER BY CAST(ch_no AS INTEGER)
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString(), cantoNo))
        val result = mutableListOf<TextIndex>()
        
        cursor.use {
            while (it.moveToNext()) {
                result.add(createTextIndexFromCursor(it))
            }
        }
        
        result
    }
    
    // Get texts for a specific canto chapter (Level 4 -> Level 4 Chapter)
    suspend fun getLevel4ChapterTexts(bookId: Int, cantoNo: String, chapterNo: String): List<TextIndex> {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getLevel4ChapterTextsFromExternal(externalDatabase, bookId, cantoNo, chapterNo)
        } else {
            emptyList()
        }
    }
    
    // Get song name from song table
    suspend fun getSongName(bookId: Int, songNo: String): String? {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getSongNameFromExternal(externalDatabase, bookId, songNo)
        } else {
            null
        }
    }
    
    // Get cantos with proper names for Level 4 books
    suspend fun getLevel4CantosWithNames(bookId: Int): List<com.kcpd.vedabase.data.model.CantoInfo> {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getLevel4CantosWithNamesFromExternal(externalDatabase, bookId)
        } else {
            emptyList()
        }
    }
    
    // Get chapter name from chapters table
    suspend fun getChapterName(bookId: Int, cantoNo: String, chapterNo: String): String? {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getChapterNameFromExternal(externalDatabase, bookId, cantoNo, chapterNo)
        } else {
            null
        }
    }
    
    // Get chapters with proper names for Level 4 cantos
    suspend fun getLevel4CantoChaptersWithNames(bookId: Int, cantoNo: String): List<com.kcpd.vedabase.data.model.ChapterInfo> {
        val externalDatabase = databaseManager.getExternalDatabase()
        return if (externalDatabase != null) {
            getLevel4CantoChaptersWithNamesFromExternal(externalDatabase, bookId, cantoNo)
        } else {
            emptyList()
        }
    }
    
    private suspend fun getLevel4ChapterTextsFromExternal(database: SQLiteDatabase, bookId: Int, cantoNo: String, chapterNo: String): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM textindex 
            WHERE book_id = ? AND song = ? AND ch_no = ?
            ORDER BY CAST(txt_no AS INTEGER)
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString(), cantoNo, chapterNo))
        val result = mutableListOf<TextIndex>()
        
        cursor.use {
            while (it.moveToNext()) {
                result.add(createTextIndexFromCursor(it))
            }
        }
        
        result
    }
    
    private suspend fun getSongNameFromExternal(database: SQLiteDatabase, bookId: Int, songNo: String): String? = withContext(Dispatchers.IO) {
        val query = """
            SELECT songname FROM songs 
            WHERE book_id = ? AND song = ?
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString(), songNo))
        
        cursor.use {
            if (it.moveToFirst()) {
                val rawSongName = it.getStringOrNull(it.getColumnIndexOrThrow("songname"))
                HtmlParser.parseToPlainText(rawSongName) // Parse HTML in song names too
            } else {
                null
            }
        }
    }
    
    private suspend fun getChapterNameFromExternal(database: SQLiteDatabase, bookId: Int, cantoNo: String, chapterNo: String): String? = withContext(Dispatchers.IO) {
        val query = """
            SELECT title FROM chapters 
            WHERE book_id = ? AND song = ? AND number = ?
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(bookId.toString(), cantoNo, chapterNo))
        
        cursor.use {
            if (it.moveToFirst()) {
                val rawTitle = it.getStringOrNull(it.getColumnIndexOrThrow("title"))
                HtmlParser.parseToPlainText(rawTitle) // Parse HTML in chapter titles too
            } else {
                null
            }
        }
    }
    
    private suspend fun getLevel4CantosWithNamesFromExternal(database: SQLiteDatabase, bookId: Int): List<com.kcpd.vedabase.data.model.CantoInfo> = withContext(Dispatchers.IO) {
        // First get distinct cantos from textindex
        val cantosQuery = """
            SELECT DISTINCT song
            FROM textindex 
            WHERE book_id = ? 
            ORDER BY CAST(song AS INTEGER)
        """.trimIndent()
        
        val cantosCursor = database.rawQuery(cantosQuery, arrayOf(bookId.toString()))
        val cantos = mutableListOf<String>()
        
        cantosCursor.use {
            while (it.moveToNext()) {
                val cantoNo = it.getString(0)
                if (cantoNo != null) {
                    cantos.add(cantoNo)
                }
            }
        }
        
        // Now get song names for each canto
        val result = mutableListOf<com.kcpd.vedabase.data.model.CantoInfo>()
        for (cantoNo in cantos) {
            val songName = getSongNameFromExternal(database, bookId, cantoNo)
            result.add(com.kcpd.vedabase.data.model.CantoInfo(
                cantoNumber = cantoNo,
                cantoName = songName
            ))
        }
        
        result
    }
    
    private suspend fun getLevel4CantoChaptersWithNamesFromExternal(database: SQLiteDatabase, bookId: Int, cantoNo: String): List<com.kcpd.vedabase.data.model.ChapterInfo> = withContext(Dispatchers.IO) {
        // First get distinct chapters from textindex for this canto
        val chaptersQuery = """
            SELECT DISTINCT ch_no
            FROM textindex 
            WHERE book_id = ? AND song = ?
            ORDER BY CAST(ch_no AS INTEGER)
        """.trimIndent()
        
        val chaptersCursor = database.rawQuery(chaptersQuery, arrayOf(bookId.toString(), cantoNo))
        val chapters = mutableListOf<String>()
        
        chaptersCursor.use {
            while (it.moveToNext()) {
                val chapterNo = it.getString(0)
                if (chapterNo != null) {
                    chapters.add(chapterNo)
                }
            }
        }
        
        // Now get chapter names for each chapter
        val result = mutableListOf<com.kcpd.vedabase.data.model.ChapterInfo>()
        for (chapterNo in chapters) {
            val chapterName = getChapterNameFromExternal(database, bookId, cantoNo, chapterNo)
            result.add(com.kcpd.vedabase.data.model.ChapterInfo(
                chapterNumber = chapterNo,
                chapterName = chapterName,
                cantoNumber = cantoNo
            ))
        }
        
        result
    }
    
    private suspend fun getBookChaptersFromExternal(database: SQLiteDatabase, bookId: Int): List<TextIndex> = withContext(Dispatchers.IO) {
        getLevel3NavigationFromExternal(database, bookId)
    }
    
    private suspend fun getChapterTextsFromExternal(database: SQLiteDatabase, bookId: Int, chapterNo: String): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM textindex 
            WHERE book_id = ? AND ch_no = ? 
            ORDER BY CAST(txt_no AS INTEGER)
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
            WHERE book_id = ? AND ch_no = ? AND txt_no LIKE ?
            ORDER BY CAST(txt_no AS INTEGER)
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
            WHERE book_id = ? AND txt_no = ?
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
            WHERE _id = ?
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
    
    private suspend fun getFullTextContentRawFromExternal(database: SQLiteDatabase, textIndexId: String): Text? = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM texts 
            WHERE _id = ?
        """.trimIndent()
        
        val cursor = database.rawQuery(query, arrayOf(textIndexId))
        
        cursor.use {
            if (it.moveToFirst()) {
                createTextFromCursorRaw(it)
            } else {
                null
            }
        }
    }
    
    private suspend fun searchTextIndexFromExternal(database: SQLiteDatabase, searchQuery: String): List<TextIndex> = withContext(Dispatchers.IO) {
        val query = """
            SELECT * FROM textindex 
            WHERE textindex MATCH ? 
            ORDER BY book_id, CAST(ch_no AS INTEGER), CAST(txt_no AS INTEGER)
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
        // Apply HTML parsing to all text fields from textindex table
        val rawTranslit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit"))
        val rawTransl2 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("transl2"))
        val rawComment = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("comment"))
        
        return TextIndex(
            id = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("_id")) ?: "",
            bookId = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("book_id")) ?: "",
            song = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("song")),
            chNo = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("ch_no")),
            txtNo = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("txt_no")),
            translit = HtmlParser.parseToPlainText(rawTranslit),
            transl2 = HtmlParser.parseToPlainText(rawTransl2),
            comment = HtmlParser.parseToPlainText(rawComment)
        )
    }
    
    private fun createTextFromCursor(cursor: android.database.Cursor): Text {
        // Apply HTML parsing to all text fields from texts table except translit_search
        val rawSanskrit = cursor.getStringOrNullSafe("sanskrit") // Sanskrit text from sanskrit column
        val rawTranslit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit")) // Transliteration
        val rawTransl1 = cursor.getStringOrNullSafe("transl1") // Translation 1
        val rawTransl2 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("transl2")) // Translation 2
        val rawComment = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("comment")) // Commentary/purport
        
        return Text(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
            sanskrit = HtmlParser.parseToPlainText(rawSanskrit), // Sanskrit - parsed
            translit = HtmlParser.parseToPlainText(rawTranslit), // Transliteration - parsed  
            translitSearch = cursor.getStringOrNullSafe("translit_srch"), // Search field - NOT parsed
            translation1 = HtmlParser.parseToPlainText(rawTransl1), // Translation 1 - parsed
            translation2 = HtmlParser.parseToPlainText(rawTransl2), // Translation 2 - parsed
            comment = HtmlParser.parseToPlainText(rawComment) // Commentary - parsed
        )
    }
    
    private fun createTextFromCursorRaw(cursor: android.database.Cursor): Text {
        return Text(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
            sanskrit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit")), // Sanskrit verse is in translit column
            translit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit")), // Keep original for compatibility
            translitSearch = cursor.getStringOrNullSafe("translit_srch"), // May not exist in texts table
            translation1 = cursor.getStringOrNullSafe("transl1"), // May not exist in texts table
            translation2 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("transl2")), // English translation
            comment = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("comment")) // Raw HTML purport
        )
    }
    
    private fun android.database.Cursor.getStringOrNull(columnIndex: Int): String? {
        return if (isNull(columnIndex)) null else getString(columnIndex)
    }
    
    // Safe method to get column index that may not exist
    private fun android.database.Cursor.getColumnIndex(columnName: String): Int {
        return try {
            getColumnIndexOrThrow(columnName)
        } catch (e: IllegalArgumentException) {
            -1 // Column doesn't exist
        }
    }
    
    // Safe method to get string from column that may not exist
    private fun android.database.Cursor.getStringOrNullSafe(columnName: String): String? {
        val columnIndex = getColumnIndex(columnName)
        return if (columnIndex >= 0 && !isNull(columnIndex)) {
            getString(columnIndex)
        } else {
            null
        }
    }
}
