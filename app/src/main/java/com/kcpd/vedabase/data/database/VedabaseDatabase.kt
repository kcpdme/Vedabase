package com.kcpd.vedabase.data.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import android.net.Uri
import android.util.Log
import com.kcpd.vedabase.data.dao.BookDao
import com.kcpd.vedabase.data.dao.ChapterDao
import com.kcpd.vedabase.data.dao.TextDao
import com.kcpd.vedabase.data.dao.SongsDao
import com.kcpd.vedabase.data.dao.TextNumsDao
import com.kcpd.vedabase.data.model.*
import java.io.File
import java.io.FileOutputStream

@Database(
    entities = [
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
        
        @Volatile
        private var EXTERNAL_INSTANCE: VedabaseDatabase? = null
        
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
        
        fun getExternalDatabase(context: Context, uri: Uri): VedabaseDatabase? {
            return try {
                // Copy the external database to internal storage
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: return null
                
                val internalFile = File(context.filesDir, "external_vedabase.db")
                FileOutputStream(internalFile).use { output ->
                    inputStream.use { input ->
                        input.copyTo(output)
                    }
                }
                
                // Close existing external instance if any
                EXTERNAL_INSTANCE?.close()
                
                // Create Room database from the copied file with relaxed validation
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VedabaseDatabase::class.java,
                    internalFile.absolutePath
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // Skip schema validation for external databases
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
                
                EXTERNAL_INSTANCE = instance
                instance
            } catch (e: Exception) {
                Log.e("VedabaseDatabase", "Error opening external database", e)
                null
            }
        }
        
        fun closeExternalDatabase() {
            EXTERNAL_INSTANCE?.close()
            EXTERNAL_INSTANCE = null
        }
    }
}
