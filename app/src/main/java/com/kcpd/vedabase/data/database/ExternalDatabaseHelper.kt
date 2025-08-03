package com.kcpd.vedabase.data.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Log
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.Chapter
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.model.TextNums
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ExternalDatabaseHelper(private val context: Context) {
    
    private var database: SQLiteDatabase? = null
    
    suspend fun openDatabase(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            closeDatabase()
            
            // Copy the external database to internal storage
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext false
            
            val internalFile = File(context.filesDir, "external_vedabase.db")
            FileOutputStream(internalFile).use { output ->
                inputStream.use { input ->
                    input.copyTo(output)
                }
            }
            
            // Open the database directly with SQLite
            database = SQLiteDatabase.openDatabase(
                internalFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            
            Log.d("ExternalDatabaseHelper", "Successfully opened external database")
            true
        } catch (e: Exception) {
            Log.e("ExternalDatabaseHelper", "Error opening external database", e)
            false
        }
    }
    
    fun closeDatabase() {
        database?.close()
        database = null
    }
    
    suspend fun getLevel2Books(): List<Book> = withContext(Dispatchers.IO) {
        val books = mutableListOf<Book>()
        database?.let { db ->
            try {
                val cursor = db.rawQuery(
                    "SELECT * FROM books WHERE levels = 2 ORDER BY sort ASC",
                    null
                )
                
                cursor.use {
                    while (it.moveToNext()) {
                        val book = Book(
                            id = it.getInt(it.getColumnIndexOrThrow("_id")),
                            sort = it.getIntOrNull(it.getColumnIndexOrThrow("sort")),
                            author = it.getStringOrNull(it.getColumnIndexOrThrow("author")),
                            title = it.getStringOrNull(it.getColumnIndexOrThrow("title")),
                            desc = it.getStringOrNull(it.getColumnIndexOrThrow("desc")),
                            type = it.getStringOrNull(it.getColumnIndexOrThrow("type")),
                            levels = it.getIntOrNull(it.getColumnIndexOrThrow("levels")),
                            hasSanskrit = it.getIntOrNull(it.getColumnIndexOrThrow("hasSanskrit")),
                            hasPurport = it.getIntOrNull(it.getColumnIndexOrThrow("hasPurport")),
                            hasColorStructure = it.getIntOrNull(it.getColumnIndexOrThrow("hasColorStructure")),
                            isSongBook = it.getIntOrNull(it.getColumnIndexOrThrow("isSongBook")),
                            textSize = it.getIntOrNull(it.getColumnIndexOrThrow("text_size")),
                            purportSize = it.getIntOrNull(it.getColumnIndexOrThrow("purport_size")),
                            textBeginRaw = it.getIntOrNull(it.getColumnIndexOrThrow("text_begin_raw")),
                            textEndRaw = it.getIntOrNull(it.getColumnIndexOrThrow("text_end_raw")),
                            webAbbrev = it.getStringOrNull(it.getColumnIndexOrThrow("web_abbrev")),
                            compareCode = it.getStringOrNull(it.getColumnIndexOrThrow("compare_code")),
                            issue = it.getStringOrNull(it.getColumnIndexOrThrow("issue")),
                            isSimple = it.getIntOrNull(it.getColumnIndexOrThrow("isSimple"))
                        )
                        books.add(book)
                    }
                }
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting level 2 books", e)
            }
        }
        books
    }
    
    suspend fun getChaptersByBookId(bookId: Int): List<Chapter> = withContext(Dispatchers.IO) {
        val chapters = mutableListOf<Chapter>()
        database?.let { db ->
            try {
                Log.d("ExternalDatabaseHelper", "Querying chapters for book $bookId")
                
                // First check if chapters table exists and has data
                val cursor = db.rawQuery(
                    "SELECT * FROM chapters WHERE book_id = ? ORDER BY number ASC",
                    arrayOf(bookId.toString())
                )
                
                Log.d("ExternalDatabaseHelper", "Chapters query returned ${cursor.count} rows")
                cursor.use {
                    while (it.moveToNext()) {
                        val chapterNumber = it.getIntOrNull(it.getColumnIndexOrThrow("number"))
                        Log.d("ExternalDatabaseHelper", "Found chapter $chapterNumber for book $bookId")
                        val chapter = Chapter(
                            id = it.getInt(it.getColumnIndexOrThrow("_id")),
                            bookId = it.getIntOrNull(it.getColumnIndexOrThrow("book_id")),
                            book = it.getStringOrNull(it.getColumnIndexOrThrow("book")),
                            song = it.getStringOrNull(it.getColumnIndexOrThrow("song")),
                            number = chapterNumber,
                            title = it.getStringOrNull(it.getColumnIndexOrThrow("title")),
                            desc = it.getStringOrNull(it.getColumnIndexOrThrow("desc")),
                            colorBackground = it.getStringOrNull(it.getColumnIndexOrThrow("colorBackgnd")),
                            colorForeground = it.getStringOrNull(it.getColumnIndexOrThrow("colorForegnd")),
                            textSize = it.getIntOrNull(it.getColumnIndexOrThrow("text_size")) ?: 0,
                            purportSize = it.getIntOrNull(it.getColumnIndexOrThrow("purport_size")) ?: 0,
                            prevSizeT = it.getIntOrNull(it.getColumnIndexOrThrow("prev_size_t")),
                            prevSizeP = it.getIntOrNull(it.getColumnIndexOrThrow("prev_size_p"))
                        )
                        chapters.add(chapter)
                    }
                }
                
                Log.d("ExternalDatabaseHelper", "Returning ${chapters.size} chapters for book $bookId")
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting chapters for book $bookId", e)
                // If chapters table fails, let's check what tables exist
                try {
                    val tablesCursor = db.rawQuery(
                        "SELECT name FROM sqlite_master WHERE type='table'", 
                        null
                    )
                    tablesCursor.use {
                        val tables = mutableListOf<String>()
                        while (it.moveToNext()) {
                            tables.add(it.getString(0))
                        }
                        Log.d("ExternalDatabaseHelper", "Available tables: $tables")
                    }
                    
                    // Let's also check the schema of the chapters table if it exists
                    try {
                        val schemaCursor = db.rawQuery("PRAGMA table_info(chapters)", null)
                        schemaCursor.use {
                            Log.d("ExternalDatabaseHelper", "Chapters table schema:")
                            while (it.moveToNext()) {
                                val columnName = it.getString(1)
                                val columnType = it.getString(2)
                                Log.d("ExternalDatabaseHelper", "  $columnName: $columnType")
                            }
                        }
                    } catch (schemaEx: Exception) {
                        Log.e("ExternalDatabaseHelper", "Error getting chapters table schema", schemaEx)
                    }
                } catch (ex: Exception) {
                    Log.e("ExternalDatabaseHelper", "Error listing tables", ex)
                }
            }
        }
        chapters
    }
    
    // For level 2 books (isSimple=1), get verses/texts directly without chapters
    suspend fun getVersesForLevel2Book(bookId: Int): List<TextNums> = withContext(Dispatchers.IO) {
        val verses = mutableListOf<TextNums>()
        database?.let { db ->
            try {
                Log.d("ExternalDatabaseHelper", "Getting verses for level 2 book $bookId")
                val cursor = db.rawQuery(
                    """SELECT * FROM textnums 
                    WHERE book_id = ? AND txt_no IS NOT NULL
                    ORDER BY CAST(txt_no AS INTEGER) ASC""",
                    arrayOf(bookId.toString())
                )
                
                Log.d("ExternalDatabaseHelper", "Found ${cursor.count} verses for level 2 book $bookId")
                cursor.use {
                    while (it.moveToNext()) {
                        val txtNo = it.getStringOrNull(it.getColumnIndexOrThrow("txt_no"))
                        val preview = it.getStringOrNull(it.getColumnIndexOrThrow("preview"))
                        
                        Log.d("ExternalDatabaseHelper", "Verse $txtNo: $preview")
                        
                        val textNum = TextNums(
                            id = it.getInt(it.getColumnIndexOrThrow("_id")),
                            bookId = it.getIntOrNull(it.getColumnIndexOrThrow("book_id")),
                            song = it.getIntOrNull(it.getColumnIndexOrThrow("song")),
                            chapterNo = null, // No chapters for level 2 books
                            textNo = txtNo,
                            preview = preview,
                            hasPurport = it.getIntOrNull(it.getColumnIndexOrThrow("haspurport")) ?: 1,
                            service1 = it.getStringOrNull(it.getColumnIndexOrThrow("service1")),
                            service2 = it.getStringOrNull(it.getColumnIndexOrThrow("service2")),
                            textSeqNo = it.getIntOrNull(it.getColumnIndexOrThrow("text_seq_no")) ?: 0,
                            textOffset = it.getIntOrNull(it.getColumnIndexOrThrow("text_offset")),
                            textSize = it.getIntOrNull(it.getColumnIndexOrThrow("text_size")),
                            textId = it.getStringOrNull(it.getColumnIndexOrThrow("text_id")),
                            images = it.getIntOrNull(it.getColumnIndexOrThrow("images"))
                        )
                        verses.add(textNum)
                    }
                }
                Log.d("ExternalDatabaseHelper", "Returning ${verses.size} verses for level 2 book $bookId")
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting verses for level 2 book $bookId", e)
            }
        }
        verses
    }
    
    suspend fun getChaptersFromTextNums(bookId: Int): List<TextNums> = withContext(Dispatchers.IO) {
        val textNums = mutableListOf<TextNums>()
        database?.let { db ->
            try {
                Log.d("ExternalDatabaseHelper", "Querying TextNums for chapters of book $bookId")
                
                // The structure is: ch_no=0 for all, but txt_no contains the actual chapter numbers
                // We need to get distinct txt_no values where txt_no represents chapters
                val cursor = db.rawQuery(
                    """SELECT * FROM textnums 
                    WHERE book_id = ? AND ch_no IS NOT NULL AND txt_no IS NOT NULL
                    AND (txt_no LIKE '%.%' OR CAST(txt_no AS INTEGER) > 0)
                    ORDER BY CAST(CASE 
                        WHEN txt_no LIKE '%.%' THEN SUBSTR(txt_no, 1, INSTR(txt_no, '.') - 1)
                        ELSE txt_no 
                    END AS INTEGER) ASC""",
                    arrayOf(bookId.toString())
                )
                
                Log.d("ExternalDatabaseHelper", "TextNums query returned ${cursor.count} rows for book $bookId")
                
                // Group by the chapter number (extracted from txt_no)
                val chapterMap = mutableMapOf<Int, TextNums>()
                cursor.use {
                    while (it.moveToNext()) {
                        val txtNo = it.getStringOrNull(it.getColumnIndexOrThrow("txt_no"))
                        val preview = it.getStringOrNull(it.getColumnIndexOrThrow("preview"))
                        
                        // Extract chapter number from txt_no
                        val chapterNumber = when {
                            txtNo?.contains(".") == true -> {
                                // For entries like "1.1", "10.1" etc, take the part before the dot
                                txtNo.substringBefore(".").toIntOrNull()
                            }
                            txtNo?.toIntOrNull() != null -> {
                                // For entries like "1", "10" etc
                                txtNo.toIntOrNull()
                            }
                            else -> null
                        }
                        
                        // Only process entries that look like chapters (have "Chapter" in preview)
                        if (chapterNumber != null && chapterNumber > 0 && preview?.contains("Chapter", ignoreCase = true) == true) {
                            // Only keep the first entry for each chapter number
                            if (!chapterMap.containsKey(chapterNumber)) {
                                val textNum = TextNums(
                                    id = it.getInt(it.getColumnIndexOrThrow("_id")),
                                    bookId = it.getIntOrNull(it.getColumnIndexOrThrow("book_id")),
                                    song = it.getIntOrNull(it.getColumnIndexOrThrow("song")),
                                    chapterNo = chapterNumber, // Use the extracted chapter number
                                    textNo = txtNo,
                                    preview = preview,
                                    hasPurport = it.getIntOrNull(it.getColumnIndexOrThrow("haspurport")) ?: 1,
                                    service1 = it.getStringOrNull(it.getColumnIndexOrThrow("service1")),
                                    service2 = it.getStringOrNull(it.getColumnIndexOrThrow("service2")),
                                    textSeqNo = it.getIntOrNull(it.getColumnIndexOrThrow("text_seq_no")) ?: 0,
                                    textOffset = it.getIntOrNull(it.getColumnIndexOrThrow("text_offset")),
                                    textSize = it.getIntOrNull(it.getColumnIndexOrThrow("text_size")),
                                    textId = it.getStringOrNull(it.getColumnIndexOrThrow("text_id")),
                                    images = it.getIntOrNull(it.getColumnIndexOrThrow("images"))
                                )
                                chapterMap[chapterNumber] = textNum
                                Log.d("ExternalDatabaseHelper", "Added chapter $chapterNumber: $preview")
                            }
                        }
                    }
                }
                
                // Sort by chapter number and add to result
                textNums.addAll(chapterMap.toSortedMap().values)
                
                Log.d("ExternalDatabaseHelper", "Returning ${textNums.size} chapters for book $bookId")
                textNums.forEach { chapter ->
                    Log.d("ExternalDatabaseHelper", "Final chapter ${chapter.chapterNo}: ${chapter.preview}")
                }
                
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting chapter textnums for book $bookId", e)
            }
        }
        textNums
    }
    
    // Get text directly by text_id (simpler approach for level 2 books)
    suspend fun getTextByTextId(textId: String): Text? = withContext(Dispatchers.IO) {
        database?.let { db ->
            try {
                Log.d("ExternalDatabaseHelper", "Getting text for text_id: $textId")
                val cursor = db.rawQuery(
                    "SELECT * FROM texts WHERE _id = ?",
                    arrayOf(textId)
                )
                
                cursor.use {
                    if (it.moveToFirst()) {
                        val text = Text(
                            id = it.getInt(it.getColumnIndexOrThrow("_id")),
                            sanskrit = it.getStringOrNull(it.getColumnIndexOrThrow("sanskrit")),
                            translit = it.getStringOrNull(it.getColumnIndexOrThrow("translit")),
                            translitSearch = it.getStringOrNull(it.getColumnIndexOrThrow("translit_srch")),
                            translation1 = it.getStringOrNull(it.getColumnIndexOrThrow("transl1")),
                            translation2 = it.getStringOrNull(it.getColumnIndexOrThrow("transl2")),
                            comment = it.getStringOrNull(it.getColumnIndexOrThrow("comment"))
                        )
                        Log.d("ExternalDatabaseHelper", "Found text for text_id $textId")
                        return@withContext text
                    }
                }
                Log.d("ExternalDatabaseHelper", "No text found for text_id $textId")
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting text for text_id $textId", e)
            }
        }
        null
    }
    
    // Get all texts for a level 2 book (no chapters, just verses)
    suspend fun getTextsForLevel2Book(bookId: Int): List<Text> = withContext(Dispatchers.IO) {
        val texts = mutableListOf<Text>()
        database?.let { db ->
            try {
                Log.d("ExternalDatabaseHelper", "Getting texts for level 2 book $bookId")
                val cursor = db.rawQuery(
                    """SELECT t.* FROM texts t 
                       INNER JOIN textnums tn ON CAST(t._id AS TEXT) = tn.text_id 
                       WHERE tn.book_id = ? 
                       ORDER BY CAST(CASE 
                           WHEN tn.txt_no LIKE '%.%' THEN SUBSTR(tn.txt_no, 1, INSTR(tn.txt_no, '.') - 1)
                           ELSE tn.txt_no 
                       END AS INTEGER) ASC""",
                    arrayOf(bookId.toString())
                )
                
                Log.d("ExternalDatabaseHelper", "Found ${cursor.count} texts for level 2 book $bookId")
                cursor.use {
                    while (it.moveToNext()) {
                        val text = Text(
                            id = it.getInt(it.getColumnIndexOrThrow("_id")),
                            sanskrit = it.getStringOrNull(it.getColumnIndexOrThrow("sanskrit")),
                            translit = it.getStringOrNull(it.getColumnIndexOrThrow("translit")),
                            translitSearch = it.getStringOrNull(it.getColumnIndexOrThrow("translit_srch")),
                            translation1 = it.getStringOrNull(it.getColumnIndexOrThrow("transl1")),
                            translation2 = it.getStringOrNull(it.getColumnIndexOrThrow("transl2")),
                            comment = it.getStringOrNull(it.getColumnIndexOrThrow("comment"))
                        )
                        texts.add(text)
                    }
                }
                Log.d("ExternalDatabaseHelper", "Returning ${texts.size} texts for level 2 book $bookId")
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting texts for level 2 book $bookId", e)
            }
        }
        texts
    }
    
    suspend fun getTextsByBookAndChapter(bookId: Int, chapterNo: Int): List<Text> = withContext(Dispatchers.IO) {
        val texts = mutableListOf<Text>()
        database?.let { db ->
            try {
                val cursor = db.rawQuery(
                    """SELECT t.* FROM texts t 
                       INNER JOIN textnums tn ON CAST(t._id AS TEXT) = tn.text_id 
                       WHERE tn.book_id = ? AND tn.ch_no = ? 
                       ORDER BY tn.text_seq_no ASC""",
                    arrayOf(bookId.toString(), chapterNo.toString())
                )
                
                cursor.use {
                    while (it.moveToNext()) {
                        val text = Text(
                            id = it.getInt(it.getColumnIndexOrThrow("_id")),
                            sanskrit = it.getStringOrNull(it.getColumnIndexOrThrow("sanskrit")),
                            translit = it.getStringOrNull(it.getColumnIndexOrThrow("translit")),
                            translitSearch = it.getStringOrNull(it.getColumnIndexOrThrow("translit_srch")),
                            translation1 = it.getStringOrNull(it.getColumnIndexOrThrow("transl1")),
                            translation2 = it.getStringOrNull(it.getColumnIndexOrThrow("transl2")),
                            comment = it.getStringOrNull(it.getColumnIndexOrThrow("comment"))
                        )
                        texts.add(text)
                    }
                }
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting texts for book $bookId chapter $chapterNo", e)
            }
        }
        texts
    }
    
    suspend fun getBookById(bookId: Int): Book? = withContext(Dispatchers.IO) {
        database?.let { db ->
            try {
                val cursor = db.rawQuery(
                    "SELECT * FROM books WHERE _id = ?",
                    arrayOf(bookId.toString())
                )
                
                cursor.use {
                    if (it.moveToFirst()) {
                        return@withContext Book(
                            id = it.getInt(it.getColumnIndexOrThrow("_id")),
                            sort = it.getIntOrNull(it.getColumnIndexOrThrow("sort")),
                            author = it.getStringOrNull(it.getColumnIndexOrThrow("author")),
                            title = it.getStringOrNull(it.getColumnIndexOrThrow("title")),
                            desc = it.getStringOrNull(it.getColumnIndexOrThrow("desc")),
                            type = it.getStringOrNull(it.getColumnIndexOrThrow("type")),
                            levels = it.getIntOrNull(it.getColumnIndexOrThrow("levels")),
                            hasSanskrit = it.getIntOrNull(it.getColumnIndexOrThrow("hasSanskrit")),
                            hasPurport = it.getIntOrNull(it.getColumnIndexOrThrow("hasPurport")),
                            hasColorStructure = it.getIntOrNull(it.getColumnIndexOrThrow("hasColorStructure")),
                            isSongBook = it.getIntOrNull(it.getColumnIndexOrThrow("isSongBook")),
                            textSize = it.getIntOrNull(it.getColumnIndexOrThrow("text_size")),
                            purportSize = it.getIntOrNull(it.getColumnIndexOrThrow("purport_size")),
                            textBeginRaw = it.getIntOrNull(it.getColumnIndexOrThrow("text_begin_raw")),
                            textEndRaw = it.getIntOrNull(it.getColumnIndexOrThrow("text_end_raw")),
                            webAbbrev = it.getStringOrNull(it.getColumnIndexOrThrow("web_abbrev")),
                            compareCode = it.getStringOrNull(it.getColumnIndexOrThrow("compare_code")),
                            issue = it.getStringOrNull(it.getColumnIndexOrThrow("issue")),
                            isSimple = it.getIntOrNull(it.getColumnIndexOrThrow("isSimple"))
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting book $bookId", e)
            }
        }
        null
    }
    
    // Following proper flow: db -> books -> chapters -> textnums -> texts
    suspend fun getTextNumsByBookAndChapter(bookId: Int, chapterNo: Int): List<TextNums> = withContext(Dispatchers.IO) {
        val textNums = mutableListOf<TextNums>()
        database?.let { db ->
            try {
                Log.d("ExternalDatabaseHelper", "Getting TextNums for book $bookId, chapter $chapterNo")
                val cursor = db.rawQuery(
                    """SELECT * FROM textnums 
                       WHERE book_id = ? AND ch_no = ? 
                       ORDER BY text_seq_no ASC""",
                    arrayOf(bookId.toString(), chapterNo.toString())
                )
                
                Log.d("ExternalDatabaseHelper", "TextNums query returned ${cursor.count} rows")
                cursor.use {
                    while (it.moveToNext()) {
                        val textNum = TextNums(
                            id = it.getInt(it.getColumnIndexOrThrow("_id")),
                            bookId = it.getIntOrNull(it.getColumnIndexOrThrow("book_id")),
                            song = it.getIntOrNull(it.getColumnIndexOrThrow("song")),
                            chapterNo = it.getIntOrNull(it.getColumnIndexOrThrow("ch_no")),
                            textNo = it.getStringOrNull(it.getColumnIndexOrThrow("txt_no")),
                            preview = it.getStringOrNull(it.getColumnIndexOrThrow("preview")),
                            hasPurport = it.getIntOrNull(it.getColumnIndexOrThrow("haspurport")) ?: 1,
                            service1 = it.getStringOrNull(it.getColumnIndexOrThrow("service1")),
                            service2 = it.getStringOrNull(it.getColumnIndexOrThrow("service2")),
                            textSeqNo = it.getIntOrNull(it.getColumnIndexOrThrow("text_seq_no")) ?: 0,
                            textOffset = it.getIntOrNull(it.getColumnIndexOrThrow("text_offset")),
                            textSize = it.getIntOrNull(it.getColumnIndexOrThrow("text_size")),
                            textId = it.getStringOrNull(it.getColumnIndexOrThrow("text_id")),
                            images = it.getIntOrNull(it.getColumnIndexOrThrow("images"))
                        )
                        textNums.add(textNum)
                    }
                }
                Log.d("ExternalDatabaseHelper", "Returning ${textNums.size} TextNums for book $bookId, chapter $chapterNo")
            } catch (e: Exception) {
                Log.e("ExternalDatabaseHelper", "Error getting TextNums for book $bookId, chapter $chapterNo", e)
            }
        }
        textNums
    }
    
    private fun android.database.Cursor.getIntOrNull(columnIndex: Int): Int? {
        return if (isNull(columnIndex)) null else getInt(columnIndex)
    }
    
    private fun android.database.Cursor.getStringOrNull(columnIndex: Int): String? {
        return if (isNull(columnIndex)) null else getString(columnIndex)
    }
}
