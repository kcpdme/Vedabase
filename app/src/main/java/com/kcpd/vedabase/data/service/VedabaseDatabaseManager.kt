package com.kcpd.vedabase.data.service

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Log
import com.kcpd.vedabase.data.database.VedabaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class VedabaseDatabaseManager private constructor() {
    
    private var externalDatabase: SQLiteDatabase? = null
    private var isUsingExternalDatabase = false
    
    companion object {
        @Volatile
        private var INSTANCE: VedabaseDatabaseManager? = null
        
        fun getInstance(): VedabaseDatabaseManager {
            return INSTANCE ?: synchronized(this) {
                val instance = VedabaseDatabaseManager()
                INSTANCE = instance
                instance
            }
        }
    }
    
    suspend fun switchToExternalDatabase(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Close current external database if any
            closeExternalDatabase()
            
            // Copy the external database to internal storage
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("Cannot open selected database file"))
            
            val internalFile = File(context.filesDir, "external_vedabase.db")
            FileOutputStream(internalFile).use { output ->
                inputStream.use { input ->
                    input.copyTo(output)
                }
            }
            
            // Open the database directly with SQLite
            externalDatabase = SQLiteDatabase.openDatabase(
                internalFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            
            isUsingExternalDatabase = true
            Log.d("VedabaseDatabaseManager", "Successfully switched to external database")
            Result.success("Successfully loaded external database")
        } catch (e: Exception) {
            Log.e("VedabaseDatabaseManager", "Error switching to external database", e)
            closeExternalDatabase()
            Result.failure(e)
        }
    }
    
    fun switchToInternalDatabase() {
        closeExternalDatabase()
        isUsingExternalDatabase = false
        Log.d("VedabaseDatabaseManager", "Switched back to internal database")
    }
    
    private fun closeExternalDatabase() {
        externalDatabase?.close()
        externalDatabase = null
    }
    
    fun getCurrentDatabase(context: Context): VedabaseDatabase {
        return VedabaseDatabase.getDatabase(context)
    }
    
    fun getExternalDatabase(): SQLiteDatabase? {
        return if (isUsingExternalDatabase) externalDatabase else null
    }
    
    fun isUsingExternal(): Boolean = isUsingExternalDatabase
}