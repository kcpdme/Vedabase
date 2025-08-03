package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "eind")
data class Eind(
    @PrimaryKey @ColumnInfo(name = "_id") val id: Int,
    @ColumnInfo(name = "txt_id") val txtId: Int?,
    @ColumnInfo(name = "name") val name: String?,
    @ColumnInfo(name = "word") val word: String?,
    @ColumnInfo(name = "link") val link: String?,
    @ColumnInfo(name = "txtname") val txtname: String?
)
