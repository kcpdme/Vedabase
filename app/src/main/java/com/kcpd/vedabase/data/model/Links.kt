package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "links")
data class Links(
    @PrimaryKey @ColumnInfo(name = "_id") val id: Int,
    @ColumnInfo(name = "link") val link: String?,
    @ColumnInfo(name = "word") val word: String?,
    @ColumnInfo(name = "text") val text: String?,
    @ColumnInfo(name = "num_items") val numItems: Int?
)
