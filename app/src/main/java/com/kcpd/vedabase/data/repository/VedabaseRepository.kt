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
    
    // LEVEL 4 BOOKS: Complex navigation (Books → Chapters → Verse Groups → Individual Texts)
    suspend fun getLevel4BookChapters(bookId: Int): List<TextIndex> = 
        textIndexRepository.getBookNavigationDirect(bookId, BookLevel.LEVEL_4)
    
    suspend fun getLevel4ChapterVerseGroups(bookId: Int, chapterNo: String): List<TextIndex> = 
        textIndexRepository.getChapterTextsDirect(bookId, chapterNo)
    
    suspend fun getLevel4VerseGroupTexts(bookId: Int, chapterNo: String, verseGroup: String): List<TextIndex> = 
        textIndexRepository.getVerseTextsDirect(bookId, chapterNo, verseGroup)
    
    // ==== LEGACY COMPATIBILITY METHODS ====
    
    // Legacy Flow-based methods for backward compatibility
    fun getBookNavigation(bookId: Int, isLevel2Book: Boolean): Flow<List<TextIndex>> = 
        textIndexRepository.getBookNavigation(bookId, isLevel2Book)
    
    fun getChapterTexts(bookId: Int, chapterNo: String): Flow<List<TextIndex>> = 
        textIndexRepository.getChapterTexts(bookId, chapterNo)
        
    suspend fun getTextNavigation(bookId: Int, txtNo: String): TextIndex? = 
        textIndexRepository.getTextNavigation(bookId, txtNo)
        
    suspend fun getFullTextContent(textIndexId: String): Text? = 
        textIndexRepository.getFullTextContent(textIndexId)
        
    fun searchTexts(searchQuery: String): Flow<List<TextIndex>> = 
        textIndexRepository.searchTexts(searchQuery)
    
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
    
    // Legacy text operations (keeping for backward compatibility)
    fun getVersesForLevel2Book(bookId: Int): Flow<List<TextNums>> = textRepository.getVersesForLevel2Book(bookId)
    suspend fun getTextByTextId(textId: String): Text? = textRepository.getTextByTextId(textId)
    fun getTextsForLevel2Book(bookId: Int): Flow<List<Text>> = textRepository.getTextsForLevel2Book(bookId)
    fun getTextsByBookAndChapter(bookId: Int, chapterNo: Int): Flow<List<Text>> = 
        textRepository.getTextsByBookAndChapter(bookId, chapterNo)
    
    // Database switching operations
    suspend fun switchToExternalDatabase(uri: Uri): Result<String> = 
        databaseSwitchRepository.switchToExternalDatabase(uri)
    fun switchToInternalDatabase() = databaseSwitchRepository.switchToInternalDatabase()
    fun isUsingExternalDatabase(): Boolean = databaseSwitchRepository.isUsingExternalDatabase()
}
