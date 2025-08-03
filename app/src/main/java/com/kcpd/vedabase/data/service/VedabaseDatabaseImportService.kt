package com.kcpd.vedabase.data.service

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

sealed class ImportResult {
    data class Success(
        val books: List<Book>,
        val chapters: List<Chapter>,
        val texts: List<Text>,
        val textNums: List<TextNums>
    ) : ImportResult()
    
    data class Error(
        val message: String,
        val exception: Throwable? = null
    ) : ImportResult()
}

class VedabaseDatabaseImportService {
    
    suspend fun importLevel2BooksFromExternal(uri: Uri, context: Context): ImportResult = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext ImportResult.Error("Cannot open selected database file")
            
            // Copy the selected database to internal storage temporarily
            val tempFile = File(context.cacheDir, "temp_import_vedabase.db")
            FileOutputStream(tempFile).use { output ->
                inputStream.use { input ->
                    input.copyTo(output)
                }
            }
            
            // Verify it's a valid SQLite database and open it
            val database = SQLiteDatabase.openDatabase(
                tempFile.absolutePath, 
                null, 
                SQLiteDatabase.OPEN_READONLY
            )
            
            val result = importLevel2BooksFromDatabase(database)
            
            database.close()
            tempFile.delete()
            
            result
            
        } catch (e: Exception) {
            Log.e("VedabaseDatabaseImportService", "Error importing level 2 books", e)
            ImportResult.Error("Error importing database: ${e.message}", e)
        }
    }
    
    private fun importLevel2BooksFromDatabase(database: SQLiteDatabase): ImportResult {
        return try {
            // First, let's check what tables and columns exist
            Log.d("VedabaseDatabaseImportService", "Checking database schema...")
            
            // List all tables in the database
            val tablesCursor = database.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null)
            tablesCursor.use { cursor ->
                while (cursor.moveToNext()) {
                    val tableName = cursor.getString(0)
                    Log.d("VedabaseDatabaseImportService", "Found table: $tableName")
                }
            }
            
            // Get table info for texts table to see actual column names
            val tableInfoCursor = database.rawQuery("PRAGMA table_info(texts)", null)
            val textColumns = mutableListOf<String>()
            tableInfoCursor.use { cursor ->
                while (cursor.moveToNext()) {
                    val columnName = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                    textColumns.add(columnName)
                    Log.d("VedabaseDatabaseImportService", "texts table column: $columnName")
                }
            }
            
            // Also check chapters table
            val chapterTableInfoCursor = database.rawQuery("PRAGMA table_info(chapters)", null)
            val chapterColumns = mutableListOf<String>()
            chapterTableInfoCursor.use { cursor ->
                while (cursor.moveToNext()) {
                    val columnName = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                    chapterColumns.add(columnName)
                    Log.d("VedabaseDatabaseImportService", "chapters table column: $columnName")
                }
            }
            
            // Import Level 2 Books
            val booksCursor = database.rawQuery(
                "SELECT * FROM books WHERE levels = 2 ORDER BY sort ASC", 
                null
            )
            
            val books = mutableListOf<Book>()
            val bookIds = mutableListOf<Int>()
            
            booksCursor.use { cursor ->
                while (cursor.moveToNext()) {
                    val book = Book(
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
                    books.add(book)
                    bookIds.add(book.id)
                }
            }
            
            // Import chapters for these books
            val chapters = mutableListOf<Chapter>()
            if (bookIds.isNotEmpty()) {
                Log.d("VedabaseDatabaseImportService", "Looking for chapters for book IDs: $bookIds")
                val chaptersCursor = database.rawQuery(
                    "SELECT * FROM chapters WHERE book_id IN (${bookIds.joinToString(",")}) ORDER BY book_id, number ASC", 
                    null
                )
                
                chaptersCursor.use { cursor ->
                    while (cursor.moveToNext()) {
                        val chapter = Chapter(
                            id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
                            bookId = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("book_id")),
                            book = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("book")),
                            song = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("song")),
                            number = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("number")),
                            title = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("title")),
                            desc = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("desc")),
                            colorBackground = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("colorBackgnd")),
                            colorForeground = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("colorForegnd")),
                            textSize = cursor.getInt(cursor.getColumnIndexOrThrow("text_size")),
                            purportSize = cursor.getInt(cursor.getColumnIndexOrThrow("purport_size")),
                            prevSizeT = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("prev_size_t")),
                            prevSizeP = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("prev_size_p"))
                        )
                        chapters.add(chapter)
                    }
                }
                Log.d("VedabaseDatabaseImportService", "Found ${chapters.size} chapters")
            }
            
            // Import texts for these books - use textnums table as bridge since texts table has no book_id
            val texts = mutableListOf<Text>()
            if (bookIds.isNotEmpty()) {
                Log.d("VedabaseDatabaseImportService", "Looking for texts via textnums table...")
                
                // First get text IDs from textnums table for our books
                val textNumsCursor = database.rawQuery(
                    "SELECT DISTINCT text_id FROM textnums WHERE book_id IN (${bookIds.joinToString(",")}) AND text_id IS NOT NULL LIMIT 1000", 
                    null
                )
                
                val textIds = mutableListOf<String>()
                textNumsCursor.use { cursor ->
                    while (cursor.moveToNext()) {
                        val textId = cursor.getString(cursor.getColumnIndexOrThrow("text_id"))
                        if (!textId.isNullOrBlank()) {
                            textIds.add("'$textId'") // Quote string IDs for SQL
                        }
                    }
                }
                
                Log.d("VedabaseDatabaseImportService", "Found ${textIds.size} text IDs from textnums")
                
                // Now get the actual texts using the text IDs
                if (textIds.isNotEmpty()) {
                    val textsCursor = database.rawQuery(
                        "SELECT * FROM texts WHERE _id IN (${textIds.joinToString(",")}) LIMIT 1000", 
                        null
                    )
                    
                    textsCursor.use { cursor ->
                        while (cursor.moveToNext()) {
                            val text = Text(
                                id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
                                sanskrit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("sanskrit")),
                                translit = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit")),
                                translitSearch = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("translit_srch")),
                                translation1 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("transl1")),
                                translation2 = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("transl2")),
                                comment = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("comment"))
                            )
                            texts.add(text)
                        }
                    }
                }
            } else {
                Log.w("VedabaseDatabaseImportService", "Skipping texts import - no books selected")
            }
            
            // Import TextNums for these books to establish relationships
            val textNums = mutableListOf<TextNums>()
            if (bookIds.isNotEmpty()) {
                Log.d("VedabaseDatabaseImportService", "Looking for textnums...")
                
                val textNumsCursor = database.rawQuery(
                    "SELECT * FROM textnums WHERE book_id IN (${bookIds.joinToString(",")}) ORDER BY book_id, ch_no, text_seq_no LIMIT 2000", 
                    null
                )
                
                textNumsCursor.use { cursor ->
                    while (cursor.moveToNext()) {
                        val textNum = TextNums(
                            id = cursor.getInt(cursor.getColumnIndexOrThrow("_id")),
                            bookId = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("book_id")),
                            song = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("song")),
                            chapterNo = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("ch_no")),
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
                        textNums.add(textNum)
                    }
                }
                Log.d("VedabaseDatabaseImportService", "Found ${textNums.size} textnums")
            } else {
                Log.w("VedabaseDatabaseImportService", "Skipping textnums import - no books selected")
            }
            
            ImportResult.Success(books, chapters, texts, textNums)
            
        } catch (e: Exception) {
            Log.e("VedabaseDatabaseImportService", "Error processing database", e)
            ImportResult.Error("Error processing database: ${e.message}", e)
        }
    }
    
    private fun android.database.Cursor.getIntOrNull(columnIndex: Int): Int? {
        return if (isNull(columnIndex)) null else getInt(columnIndex)
    }
    
    private fun android.database.Cursor.getStringOrNull(columnIndex: Int): String? {
        return if (isNull(columnIndex)) null else getString(columnIndex)
    }
}