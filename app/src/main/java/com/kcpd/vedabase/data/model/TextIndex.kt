package com.kcpd.vedabase.data.model

/**
 * Data model for the textindex FTS3 table
 * This is the main table for all text operations in the Vedabase database
 */
data class TextIndex(
    val id: String,           // _id from textindex
    val bookId: String,       // book_id - which book this text belongs to
    val song: String?,        // song - canto/volume (if applicable)
    val chNo: String?,        // ch_no - chapter number (0 for level 2 books)
    val txtNo: String?,       // txt_no - verse/text number
    val translit: String?,    // translit - transliterated Sanskrit
    val transl2: String?,     // transl2 - translation/preview text (shown on cards)
    val comment: String?      // comment - full text content (shown on detail screen)
) {
    // Helper properties for UI
    val isLevel2Book: Boolean
        get() = chNo == "0"
    
    val displayTitle: String
        get() = when {
            txtNo != null -> "Verse $txtNo"
            else -> "Text"
        }
    
    val previewText: String
        get() = transl2 ?: translit ?: comment ?: ""
    
    val fullText: String
        get() = comment ?: transl2 ?: translit ?: ""
    
    // For search results - get snippet of matching text
    fun getSearchSnippet(searchQuery: String, maxLength: Int = 150): String {
        val fullContent = "$translit $transl2 $comment"
        val queryIndex = fullContent.indexOf(searchQuery, ignoreCase = true)
        
        return if (queryIndex >= 0) {
            val start = maxOf(0, queryIndex - 50)
            val end = minOf(fullContent.length, queryIndex + maxLength)
            val snippet = fullContent.substring(start, end)
            
            if (start > 0) "...$snippet" else snippet
        } else {
            fullContent.take(maxLength)
        }
    }
}
