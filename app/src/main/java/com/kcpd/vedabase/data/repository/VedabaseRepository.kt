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
import com.kcpd.vedabase.data.model.Songs
import com.kcpd.vedabase.data.service.VedabaseDatabaseImportService
import com.kcpd.vedabase.data.service.ImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class VedabaseRepository(
    private val bookDao: BookDao,
    private val chapterDao: ChapterDao,
    private val textDao: TextDao,
    private val songsDao: SongsDao,
    private val textNumsDao: TextNumsDao,
    private val context: Context,
    private val importService: VedabaseDatabaseImportService = VedabaseDatabaseImportService()
) {
    
    fun getAllBooks(): Flow<List<Book>> = bookDao.getAllBooks()
    
    fun getLevel2Books(): Flow<List<Book>> = bookDao.getLevel2Books()
    
    fun getLevel2BooksByType(isSimple: Boolean): Flow<List<Book>> = 
        bookDao.getLevel2BooksByType(if (isSimple) 1 else 0)
    
    fun getChaptersByBookId(bookId: Int): Flow<List<Chapter>> = 
        chapterDao.getChaptersByBookId(bookId)
    
    fun getSongsByBookId(bookId: Int): Flow<List<Songs>> = 
        songsDao.getSongsByBookId(bookId)
    
    fun getTextsByBookAndChapter(bookId: Int, chapterNo: Int): Flow<List<Text>> = 
        textDao.getTextsByBookAndChapter(bookId, chapterNo)
    
    fun searchTexts(query: String): Flow<List<Text>> = textDao.searchTexts(query)
    
    suspend fun getAllBooksCount(): Int = bookDao.getAllBooksCount()
    
    suspend fun getLevel2BooksCount(): Int = bookDao.getLevel2BooksCount()
    
    suspend fun importDatabase(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            when (val result = importService.importLevel2BooksFromExternal(uri, context)) {
                is ImportResult.Success -> {
                    // Insert the imported data into our local database
                    bookDao.insertBooks(result.books)
                    chapterDao.insertChapters(result.chapters)
                    textDao.insertTexts(result.texts)
                    
                    Result.success("Successfully imported ${result.books.size} level 2 books, ${result.chapters.size} chapters, and ${result.texts.size} texts")
                }
                is ImportResult.Error -> {
                    Log.e("VedabaseRepository", "Error importing database: ${result.message}", result.exception)
                    Result.failure(result.exception ?: Exception(result.message))
                }
            }
        } catch (e: Exception) {
            Log.e("VedabaseRepository", "Error importing database", e)
            Result.failure(e)
        }
    }
}
