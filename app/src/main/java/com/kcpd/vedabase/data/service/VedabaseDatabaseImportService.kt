package com.kcpd.vedabase.data.service

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Log
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.Chapter
import com.kcpd.vedabase.data.model.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed class ImportResult {
    data class Success(
        val books: List<Book>,
        val chapters: List<Chapter>,
        val texts: List<Text>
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
                        hasSanskrit = cursor.getInt(cursor.getColumnIndexOrThrow("hasSanskrit")),
                        hasPurport = cursor.getInt(cursor.getColumnIndexOrThrow("hasPurport")),
                        hasColorStructure = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("hasColorStructure")),
                        isSongBook = cursor.getInt(cursor.getColumnIndexOrThrow("isSongBook")),
                        textSize = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("text_size")),
                        purportSize = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("purport_size")),
                        textBeginRaw = cursor.getInt(cursor.getColumnIndexOrThrow("text_begin_raw")),
                        textEndRaw = cursor.getInt(cursor.getColumnIndexOrThrow("text_end_raw")),
                        webAbbrev = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("web_abbrev")),
                        compareCode = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("compare_code")),
                        issue = cursor.getStringOrNull(cursor.getColumnIndexOrThrow("issue")),
                        isSimple = cursor.getInt(cursor.getColumnIndexOrThrow("isSimple"))
                    )
                    books.add(book)
                    bookIds.add(book.id)
                }
            }
            
            // Import chapters for these books
            val chapters = mutableListOf<Chapter>()
            if (bookIds.isNotEmpty()) {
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
            }
            
            // Import texts for these books - but skip if book_id column doesn't exist
            val texts = mutableListOf<Text>()
            if (bookIds.isNotEmpty() && textColumns.contains("book_id")) {
                val textsCursor = database.rawQuery(
                    "SELECT * FROM texts WHERE book_id IN (${bookIds.joinToString(",")}) ORDER BY book_id, chapter_no, verse_no LIMIT 1000", 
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
            } else {
                Log.w("VedabaseDatabaseImportService", "Skipping texts import - book_id column not found in texts table")
            }
            
            ImportResult.Success(books, chapters, texts)
            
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