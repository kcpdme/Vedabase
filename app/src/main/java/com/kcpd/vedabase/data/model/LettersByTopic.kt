package com.kcpd.vedabase.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lettersbytopic")
data class LettersByTopic(
    @PrimaryKey @ColumnInfo(name = "_id") val id: Int,
    @ColumnInfo(name = "rec_id") val recId: String?,
    @ColumnInfo(name = "code") val code: String?,
    @ColumnInfo(name = "song") val song: Int?,
    @ColumnInfo(name = "chapter") val chapter: Int?,
    @ColumnInfo(name = "dear") val dear: String?,
    @ColumnInfo(name = "head") val head: String?,
    @ColumnInfo(name = "topics") val topics: Int?
)
