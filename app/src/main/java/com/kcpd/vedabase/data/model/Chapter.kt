package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chapters")
data class Chapter(
    @PrimaryKey @ColumnInfo(name = "_id") val id: Int,
    @ColumnInfo(name = "book_id") val bookId: Int?,
    @ColumnInfo(name = "book") val book: String?,
    @ColumnInfo(name = "song") val song: String?,
    @ColumnInfo(name = "number") val number: Int?,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "desc") val desc: String?,
    @ColumnInfo(name = "colorBackgnd") val colorBackground: String?,
    @ColumnInfo(name = "colorForegnd") val colorForeground: String?,
    @ColumnInfo(name = "text_size") val textSize: Int = 0,
    @ColumnInfo(name = "purport_size") val purportSize: Int = 0,
    @ColumnInfo(name = "prev_size_t") val prevSizeT: Int?,
    @ColumnInfo(name = "prev_size_p") val prevSizeP: Int?
)
