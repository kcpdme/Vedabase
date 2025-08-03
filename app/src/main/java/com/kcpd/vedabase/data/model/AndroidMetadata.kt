package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "android_metadata",
    primaryKeys = ["locale"]
)
data class AndroidMetadata(
    @ColumnInfo(name = "locale") val locale: String = "en_US"
)
