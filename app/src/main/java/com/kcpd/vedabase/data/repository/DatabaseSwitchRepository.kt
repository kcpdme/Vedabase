package com.kcpd.vedabase.data.repository

import android.content.Context
import android.net.Uri
import com.kcpd.vedabase.data.service.VedabaseDatabaseManager
import kotlinx.coroutines.flow.MutableStateFlow

class DatabaseSwitchRepository(
    private val context: Context,
    private val databaseManager: VedabaseDatabaseManager = VedabaseDatabaseManager.getInstance(),
    private val databaseChangeTrigger: MutableStateFlow<Int>
) {
    
    suspend fun switchToExternalDatabase(uri: Uri): Result<String> {
        val result = databaseManager.switchToExternalDatabase(context, uri)
        if (result.isSuccess) {
            // Trigger all flows to re-emit with new database
            databaseChangeTrigger.value += 1
        }
        return result
    }
    
    fun switchToInternalDatabase() {
        databaseManager.switchToInternalDatabase()
        // Trigger all flows to re-emit with internal database
        databaseChangeTrigger.value += 1
    }
    
    fun isUsingExternalDatabase(): Boolean = databaseManager.isUsingExternal()
}
