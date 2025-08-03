package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "android_metadata")
data class AndroidMetadata(
    @PrimaryKey @ColumnInfo(name = "locale") val locale: String = "en_US"
)
