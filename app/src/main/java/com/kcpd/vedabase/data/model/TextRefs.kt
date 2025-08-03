package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "textrefs", primaryKeys = ["thisBook", "thisSong", "thisChapter", "thisTextNo"])
data class TextRefs(
    @ColumnInfo(name = "thisBook") val thisBook: String,
    @ColumnInfo(name = "thisBookWeb") val thisBookWeb: String?,
    @ColumnInfo(name = "thisSong") val thisSong: Int,
    @ColumnInfo(name = "thisChapter") val thisChapter: Int,
    @ColumnInfo(name = "thisTextNo") val thisTextNo: String,
    @ColumnInfo(name = "thisFullTextNo") val thisFullTextNo: String?,
    @ColumnInfo(name = "refbyBook") val refbyBook: String?,
    @ColumnInfo(name = "refbyBookWeb") val refbyBookWeb: String?,
    @ColumnInfo(name = "refbySong") val refbySong: Int?,
    @ColumnInfo(name = "refbyChapter") val refbyChapter: Int?,
    @ColumnInfo(name = "refbyTextNo") val refbyTextNo: String?,
    @ColumnInfo(name = "refbyText") val refbyText: String?,
    @ColumnInfo(name = "refbyLevels") val refbyLevels: Int?,
    @ColumnInfo(name = "refbyScroll") val refbyScroll: Int?,
    @ColumnInfo(name = "refbyChapterName") val refbyChapterName: String?
)
