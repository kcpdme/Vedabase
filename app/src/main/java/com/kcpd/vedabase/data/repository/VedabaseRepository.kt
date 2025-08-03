package com.kcpd.vedabase.data.repository

import android.content.Context
import android.net.Uri
import com.kcpd.vedabase.data.model.Book
import com.kcpd.vedabase.data.model.Chapter
import com.kcpd.vedabase.data.model.Text
import com.kcpd.vedabase.data.model.TextNums
import com.kcpd.vedabase.data.model.TextIndex
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import com.kcpd.vedabase.navigation.BookLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class VedabaseRepository(
    private val context: Context,
    private val databaseManager: VedabaseDatabaseManager = VedabaseDatabaseManager.getInstance()
) {
    
    // Shared trigger for all repository modules
    private val databaseChangeTrigger = MutableStateFlow(0)
    
    // Repository modules
    private val bookRepository = BookRepository(context, databaseManager, databaseChangeTrigger)
    private val chapterRepository = ChapterRepository(context, databaseManager, databaseChangeTrigger)
    private val textRepository = TextRepository(context, databaseManager, databaseChangeTrigger)
    private val textIndexRepository = TextIndexRepository(context, databaseManager, databaseChangeTrigger)
    private val databaseSwitchRepository = DatabaseSwitchRepository(context, databaseManager, databaseChangeTrigger)
    
    // Book operations
    fun getAllBooks(): Flow<List<Book>> = bookRepository.getAllBooks()
    suspend fun getBookById(bookId: Int): Book? = bookRepository.getBookById(bookId)
    suspend fun getAllBooksCount(): Int = bookRepository.getAllBooksCount()
    
    // Chapter operations
    fun getChaptersByBookId(bookId: Int): Flow<List<Chapter>> = chapterRepository.getChaptersByBookId(bookId)
    fun getChapterInfoFromTextNums(bookId: Int): Flow<List<TextNums>> = chapterRepository.getChapterInfoFromTextNums(bookId)
    suspend fun getChapterByBookAndNumber(bookId: Int, chapterNo: Int): Chapter? = 
        chapterRepository.getChapterByBookAndNumber(bookId, chapterNo)
    
    // TextIndex operations (unified navigation using textindex table)
    
    // ==== MULTI-LEVEL NAVIGATION SYSTEM ====
    
    // Primary navigation entry point - routes to appropriate level-specific navigation
    suspend fun getBookNavigationDirect(bookId: Int, bookLevel: BookLevel): List<TextIndex> = 
        textIndexRepository.getBookNavigationDirect(bookId, bookLevel)
    
    // LEVEL 2 BOOKS: Direct access to verses/texts (Books → Texts)
    suspend fun getLevel2BookTexts(bookId: Int): List<TextIndex> = 
        textIndexRepository.getBookNavigationDirect(bookId, BookLevel.LEVEL_2)
    
    // LEVEL 3 BOOKS: Chapter-based navigation (Books → Chapters → Texts)
    suspend fun getLevel3BookChapters(bookId: Int): List<TextIndex> = 
        textIndexRepository.getBookNavigationDirect(bookId, BookLevel.LEVEL_3)
    
    suspend fun getLevel3ChapterTexts(bookId: Int, chapterNo: String): List<TextIndex> = 
        textIndexRepository.getChapterTextsDirect(bookId, chapterNo)
    
    // LEVEL 4 BOOKS: Canto-based navigation (Books → Cantos → Chapters → Texts)
    suspend fun getLevel4BookCantos(bookId: Int): List<TextIndex> = 
        textIndexRepository.getBookNavigationDirect(bookId, BookLevel.LEVEL_4)
    
    suspend fun getLevel4CantosWithNames(bookId: Int): List<com.kcpd.vedabase.data.model.CantoInfo> = 
        textIndexRepository.getLevel4CantosWithNames(bookId)
    
    suspend fun getLevel4CantoChaptersWithNames(bookId: Int, cantoNo: String): List<com.kcpd.vedabase.data.model.ChapterInfo> = 
        textIndexRepository.getLevel4CantoChaptersWithNames(bookId, cantoNo)
    
    suspend fun getLevel4CantoChapters(bookId: Int, cantoNo: String): List<TextIndex> = 
        textIndexRepository.getLevel4CantoChapters(bookId, cantoNo)
    
    suspend fun getLevel4ChapterTexts(bookId: Int, cantoNo: String, chapterNo: String): List<TextIndex> = 
        textIndexRepository.getLevel4ChapterTexts(bookId, cantoNo, chapterNo)
    
    // New navigation methods for enterprise navigation system
    fun getBookNavigation(bookId: Int, bookLevel: BookLevel): Flow<List<TextIndex>> = 
        textIndexRepository.getBookNavigation(bookId, bookLevel)
        
    fun getVolumeChapters(bookId: Int, volumeId: Int): Flow<List<TextIndex>> = 
        textIndexRepository.getBookChapters(bookId) // For now, delegate to book chapters
        
    fun getVolumeTexts(bookId: Int, volumeId: Int): Flow<List<TextIndex>> = 
        textIndexRepository.getBookChapters(bookId) // For now, delegate to book chapters
        
    fun getAllBooksAsTextIndex(): Flow<List<TextIndex>> = 
        bookRepository.getAllBooks().map { books ->
            books.map { book ->
                TextIndex(
                    id = book.id.toString(),
                    bookId = book.id.toString(), 
                    song = null,
                    chNo = null,
                    txtNo = null,
                    translit = null,
                    transl2 = book.title ?: "",
                    comment = book.desc ?: ""
                )
            }
        }
    
    fun searchTexts(query: String, bookId: Int?): Flow<List<TextIndex>> = 
        if (bookId != null) {
            textIndexRepository.searchTexts(query) // TODO: Add book filtering
        } else {
            textIndexRepository.searchTexts(query)
        }
    
    // Text content operations (from texts table)
    suspend fun getFullTextContent(textIndexId: String): Text? = 
        textIndexRepository.getFullTextContent(textIndexId)
    
    // Database switching operations
    suspend fun switchToExternalDatabase(uri: Uri): Result<String> = 
        databaseSwitchRepository.switchToExternalDatabase(uri)
    fun switchToInternalDatabase() = databaseSwitchRepository.switchToInternalDatabase()
    fun isUsingExternalDatabase(): Boolean = databaseSwitchRepository.isUsingExternalDatabase()
}
