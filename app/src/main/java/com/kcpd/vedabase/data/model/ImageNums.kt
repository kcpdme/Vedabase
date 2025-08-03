package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "image_nums", primaryKeys = ["bid", "sid", "cid"])
data class ImageNums(
    @ColumnInfo(name = "bid") val bid: Int,
    @ColumnInfo(name = "sid") val sid: Int,
    @ColumnInfo(name = "cid") val cid: Int,
    @ColumnInfo(name = "tnum") val tnum: String?,
    @ColumnInfo(name = "text_id") val textId: String?,
    @ColumnInfo(name = "image_id") val imageId: String?,
    @ColumnInfo(name = "type") val type: Int?,
    @ColumnInfo(name = "desc") val desc: String?,
    @ColumnInfo(name = "kind") val kind: Int?
)
