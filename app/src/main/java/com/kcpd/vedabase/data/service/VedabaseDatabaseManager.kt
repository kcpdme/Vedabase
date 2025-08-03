package com.kcpd.vedabase.data.service

import android.content.Context
import android.net.Uri
import android.util.Log
import com.kcpd.vedabase.data.database.VedabaseDatabase
import com.kcpd.vedabase.data.database.ExternalDatabaseHelper

class VedabaseDatabaseManager private constructor() {
    
    private var externalDatabaseHelper: ExternalDatabaseHelper? = null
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
    
    suspend fun switchToExternalDatabase(context: Context, uri: Uri): Result<String> {
        return try {
            // Close current external database if any
            externalDatabaseHelper?.closeDatabase()
            
            // Create new helper and open database
            externalDatabaseHelper = ExternalDatabaseHelper(context)
            val success = externalDatabaseHelper!!.openDatabase(uri)
            
            if (success) {
                isUsingExternalDatabase = true
                Log.d("VedabaseDatabaseManager", "Successfully switched to external database")
                Result.success("Successfully loaded external database")
            } else {
                externalDatabaseHelper = null
                Result.failure(Exception("Failed to open external database"))
            }
        } catch (e: Exception) {
            Log.e("VedabaseDatabaseManager", "Error switching to external database", e)
            externalDatabaseHelper = null
            Result.failure(e)
        }
    }
    
    fun switchToInternalDatabase() {
        externalDatabaseHelper?.closeDatabase()
        externalDatabaseHelper = null
        isUsingExternalDatabase = false
        Log.d("VedabaseDatabaseManager", "Switched back to internal database")
    }
    
    fun getCurrentDatabase(context: Context): VedabaseDatabase {
        return VedabaseDatabase.getDatabase(context)
    }
    
    fun getExternalDatabaseHelper(): ExternalDatabaseHelper? {
        return if (isUsingExternalDatabase) externalDatabaseHelper else null
    }
    
    fun isUsingExternal(): Boolean = isUsingExternalDatabase
}