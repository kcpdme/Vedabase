package com.kcpd.vedabase.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kcpd.vedabase.data.model.Text
import kotlinx.coroutines.flow.Flow

@Dao
interface TextDao {
    
    @Query("""
        SELECT t.* FROM texts t 
        INNER JOIN textnums tn ON t._id = tn.text_id 
        WHERE tn.book_id = :bookId AND tn.ch_no = :chapterNo 
        ORDER BY tn.text_seq_no ASC
    """)
    fun getTextsByBookAndChapter(bookId: Int, chapterNo: Int): Flow<List<Text>>
    
    @Query("SELECT * FROM texts WHERE _id = :textId")
    suspend fun getTextById(textId: Int): Text?
    
    @Query("""
        SELECT t.* FROM texts t 
        WHERE t.translit LIKE '%' || :query || '%' 
        OR t.transl2 LIKE '%' || :query || '%' 
        OR t.comment LIKE '%' || :query || '%'
        LIMIT 100
    """)
    fun searchTexts(query: String): Flow<List<Text>>    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertText(text: Text)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTexts(texts: List<Text>)
    
    @Query("DELETE FROM texts")
    suspend fun deleteAllTexts()
}
