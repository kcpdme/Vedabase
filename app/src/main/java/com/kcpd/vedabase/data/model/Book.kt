package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey @ColumnInfo(name = "_id") val id: Int,
    @ColumnInfo(name = "sort") val sort: Int?,
    @ColumnInfo(name = "author") val author: String?,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "desc") val desc: String?,
    @ColumnInfo(name = "type") val type: String?,
    @ColumnInfo(name = "levels") val levels: Int?,
    @ColumnInfo(name = "hasSanskrit", defaultValue = "0") val hasSanskrit: Int?,
    @ColumnInfo(name = "hasPurport", defaultValue = "1") val hasPurport: Int?,
    @ColumnInfo(name = "hasColorStructure") val hasColorStructure: Int?,
    @ColumnInfo(name = "isSongBook", defaultValue = "0") val isSongBook: Int?,
    @ColumnInfo(name = "text_size") val textSize: Int?,
    @ColumnInfo(name = "purport_size") val purportSize: Int?,
    @ColumnInfo(name = "text_begin_raw", defaultValue = "0") val textBeginRaw: Int?,
    @ColumnInfo(name = "text_end_raw", defaultValue = "0") val textEndRaw: Int?,
    @ColumnInfo(name = "web_abbrev") val webAbbrev: String?,
    @ColumnInfo(name = "compare_code") val compareCode: String?,
    @ColumnInfo(name = "issue") val issue: String?,
    @ColumnInfo(name = "isSimple", defaultValue = "0") val isSimple: Int?
)
