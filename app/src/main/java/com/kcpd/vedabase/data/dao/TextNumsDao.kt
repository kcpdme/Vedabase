package com.kcpd.vedabase.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kcpd.vedabase.data.model.TextNums
import kotlinx.coroutines.flow.Flow

@Dao
interface TextNumsDao {
    
    @Query("SELECT * FROM textnums WHERE book_id = :bookId AND ch_no = :chapterNo ORDER BY text_seq_no ASC")
    fun getTextNumsByBookAndChapter(bookId: Int, chapterNo: Int): Flow<List<TextNums>>
    
    @Query("SELECT * FROM textnums WHERE _id = :textNumId")
    suspend fun getTextNumById(textNumId: Int): TextNums?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextNum(textNum: TextNums)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextNums(textNums: List<TextNums>)
    
    @Query("DELETE FROM textnums")
    suspend fun deleteAllTextNums()
}
