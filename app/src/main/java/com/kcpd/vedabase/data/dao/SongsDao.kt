package com.kcpd.vedabase.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kcpd.vedabase.data.model.Songs
import kotlinx.coroutines.flow.Flow

@Dao
interface SongsDao {
    
    @Query("SELECT * FROM songs WHERE book_id = :bookId ORDER BY sort ASC")
    fun getSongsByBookId(bookId: Int): Flow<List<Songs>>
    
    @Query("SELECT * FROM songs WHERE _id = :songId")
    suspend fun getSongById(songId: Int): Songs?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: Songs)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<Songs>)
    
    @Query("DELETE FROM songs")
    suspend fun deleteAllSongs()
}
