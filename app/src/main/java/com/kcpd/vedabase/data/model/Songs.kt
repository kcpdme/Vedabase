package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class Songs(
    @PrimaryKey @ColumnInfo(name = "_id") val id: Int,
    @ColumnInfo(name = "book_id") val bookId: Int?,
    @ColumnInfo(name = "song") val song: String?,
    @ColumnInfo(name = "sort") val sort: Int?,
    @ColumnInfo(name = "songname") val songname: String?,
    @ColumnInfo(name = "colorBackgnd") val colorBackground: String?,
    @ColumnInfo(name = "colorForegnd") val colorForeground: String?,
    @ColumnInfo(name = "text_size") val textSize: Int?,
    @ColumnInfo(name = "purport_size") val purportSize: Int?,
    @ColumnInfo(name = "subtitle") val subtitle: String?
)
