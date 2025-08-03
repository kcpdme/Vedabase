package com.kcpd.vedabase.data.model

data class ChapterInfo(
    val chapterNumber: String,
    val chapterName: String?,
    val cantoNumber: String? = null, // For Level 4 navigation context
    val textIndex: TextIndex? = null // Keep original TextIndex for compatibility
)
