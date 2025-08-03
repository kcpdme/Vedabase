package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "texts")
data class Text(
    @PrimaryKey @ColumnInfo(name = "_id") val id: Int,
    @ColumnInfo(name = "sanskrit") val sanskrit: String?,
    @ColumnInfo(name = "translit") val translit: String?,
    @ColumnInfo(name = "translit_srch") val translitSearch: String?,
    @ColumnInfo(name = "transl1") val translation1: String?,
    @ColumnInfo(name = "transl2") val translation2: String?,
    @ColumnInfo(name = "comment") val comment: String?
)
