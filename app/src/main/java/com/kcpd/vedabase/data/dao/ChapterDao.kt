package com.kcpd.vedabase.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kcpd.vedabase.data.model.Chapter
import kotlinx.coroutines.flow.Flow

@Dao
interface ChapterDao {
    
    @Query("SELECT * FROM chapters WHERE book_id = :bookId ORDER BY number ASC")
    fun getChaptersByBookId(bookId: Int): Flow<List<Chapter>>
    
    @Query("SELECT * FROM chapters WHERE _id = :chapterId")
    suspend fun getChapterById(chapterId: Int): Chapter?
    
    @Query("SELECT * FROM chapters WHERE book_id = :bookId AND number = :chapterNo")
    suspend fun getChapterByBookAndNumber(bookId: Int, chapterNo: Int): Chapter?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: Chapter)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<Chapter>)
    
    @Query("DELETE FROM chapters")
    suspend fun deleteAllChapters()
}
