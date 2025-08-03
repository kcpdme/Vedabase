package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "textnums")
data class TextNums(
    @PrimaryKey @ColumnInfo(name = "_id") val id: Int,
    @ColumnInfo(name = "book_id") val bookId: Int?,
    @ColumnInfo(name = "song") val song: Int?,
    @ColumnInfo(name = "ch_no") val chapterNo: Int?,
    @ColumnInfo(name = "txt_no") val textNo: String?,
    @ColumnInfo(name = "preview") val preview: String?,
    @ColumnInfo(name = "haspurport") val hasPurport: Int = 1,
    @ColumnInfo(name = "service1") val service1: String?,
    @ColumnInfo(name = "service2") val service2: String?,
    @ColumnInfo(name = "text_seq_no") val textSeqNo: Int = 0,
    @ColumnInfo(name = "text_offset") val textOffset: Int?,
    @ColumnInfo(name = "text_size") val textSize: Int?,
    @ColumnInfo(name = "text_id") val textId: String?,
    @ColumnInfo(name = "images") val images: Int?
)
