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
    
    @Query("""
        SELECT DISTINCT 
            MIN(_id) as _id,
            book_id,
            song,
            ch_no,
            MIN(txt_no) as txt_no,
            MIN(preview) as preview,
            MAX(haspurport) as haspurport,
            MIN(service1) as service1,
            MIN(service2) as service2,
            MIN(text_seq_no) as text_seq_no,
            MIN(text_offset) as text_offset,
            MIN(text_size) as text_size,
            MIN(text_id) as text_id,
            MIN(images) as images
        FROM textnums 
        WHERE book_id = :bookId AND ch_no IS NOT NULL 
        GROUP BY ch_no, book_id 
        ORDER BY ch_no ASC
    """)
    fun getDistinctChaptersByBookId(bookId: Int): Flow<List<TextNums>>
    
    @Query("SELECT * FROM textnums WHERE _id = :textNumId")
    suspend fun getTextNumById(textNumId: Int): TextNums?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextNum(textNum: TextNums)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextNums(textNums: List<TextNums>)
    
    @Query("DELETE FROM textnums")
    suspend fun deleteAllTextNums()
}
