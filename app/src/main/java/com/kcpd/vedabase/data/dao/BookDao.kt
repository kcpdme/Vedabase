package com.kcpd.vedabase.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kcpd.vedabase.data.model.Book
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    
    @Query("SELECT * FROM books ORDER BY sort ASC")
    fun getAllBooks(): Flow<List<Book>>
    
    @Query("SELECT * FROM books WHERE levels = 2 ORDER BY sort ASC")
    fun getLevel2Books(): Flow<List<Book>>
    
    @Query("SELECT * FROM books WHERE levels = 2 AND isSimple = :isSimple ORDER BY sort ASC")
    fun getLevel2BooksByType(isSimple: Int): Flow<List<Book>>
    
    @Query("SELECT * FROM books WHERE _id = :bookId")
    suspend fun getBookById(bookId: Int): Book?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<Book>)
    
    @Query("DELETE FROM books")
    suspend fun deleteAllBooks()
    
    @Query("SELECT COUNT(*) FROM books")
    suspend fun getAllBooksCount(): Int
    
    @Query("SELECT COUNT(*) FROM books WHERE levels = 2")
    suspend fun getLevel2BooksCount(): Int
}
