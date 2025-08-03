package com.kcpd.vedabase.data.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import android.content.Context
import com.kcpd.vedabase.data.dao.BookDao
import com.kcpd.vedabase.data.dao.ChapterDao
import com.kcpd.vedabase.data.dao.TextDao
import com.kcpd.vedabase.data.dao.SongsDao
import com.kcpd.vedabase.data.dao.TextNumsDao
import com.kcpd.vedabase.data.model.*

@Database(
    entities = [
        AndroidMetadata::class,
        Book::class,
        Chapter::class,
        Eind::class,
        ImageNums::class,
        Images::class,
        LettersByTopic::class,
        Links::class,
        Meanings::class,
        Songs::class,
        TextNums::class,
        TextRefs::class,
        Text::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VedabaseDatabase : RoomDatabase() {
    
    abstract fun bookDao(): BookDao
    abstract fun chapterDao(): ChapterDao
    abstract fun textDao(): TextDao
    abstract fun songsDao(): SongsDao
    abstract fun textNumsDao(): TextNumsDao
    
    companion object {
        @Volatile
        private var INSTANCE: VedabaseDatabase? = null
        
        fun getDatabase(context: Context): VedabaseDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VedabaseDatabase::class.java,
                    "vedabase_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
