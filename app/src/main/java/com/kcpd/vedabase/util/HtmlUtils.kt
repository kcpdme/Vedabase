package com.kcpd.vedabase.util

import android.text.Html
import android.text.Spanned
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle

object HtmlUtils {
    
    /**
     * Converts HTML text to AnnotatedString for Compose
     */
    fun htmlToAnnotatedString(html: String?): AnnotatedString {
        if (html.isNullOrBlank()) return AnnotatedString("")
        
        return buildAnnotatedString {
            val cleanHtml = html
                .replace("<br>", "\n")
                .replace("<br/>", "\n")
                .replace("<br />", "\n")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
            
            // Simple HTML parsing for basic tags
            var text = cleanHtml
            val boldRegex = Regex("<b>(.*?)</b>", RegexOption.DOT_MATCHES_ALL)
            val italicRegex = Regex("<i>(.*?)</i>", RegexOption.DOT_MATCHES_ALL)
            val strongRegex = Regex("<strong>(.*?)</strong>", RegexOption.DOT_MATCHES_ALL)
            val emRegex = Regex("<em>(.*?)</em>", RegexOption.DOT_MATCHES_ALL)
            
            // Remove all HTML tags for simple display
            text = text.replace(Regex("<[^>]*>"), "")
            
            append(text)
        }
    }
    
    /**
     * Strips HTML tags and returns plain text
     */
    fun stripHtml(html: String?): String {
        if (html.isNullOrBlank()) return ""
        
        return html
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("\n+".toRegex(), "\n")
            .trim()
    }
    
    /**
     * Converts HTML to Spanned for TextView (if needed)
     */
    fun htmlToSpanned(html: String?): Spanned {
        if (html.isNullOrBlank()) return Html.fromHtml("", Html.FROM_HTML_MODE_COMPACT)
        
        return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT)
    }
    
    /**
     * Formats Sanskrit text with proper styling
     */
    fun formatSanskrit(sanskrit: String?): AnnotatedString {
        if (sanskrit.isNullOrBlank()) return AnnotatedString("")
        
        return buildAnnotatedString {
            withStyle(style = SpanStyle(fontStyle = FontStyle.Italic)) {
                append(stripHtml(sanskrit))
            }
        }
    }
    
    /**
     * Formats verse number
     */
    fun formatVerseNumber(verseNo: String?): String {
        return verseNo?.trim() ?: ""
    }
    
    /**
     * Formats word meanings with proper structure
     */
    fun formatWordMeanings(wordMeaning: String?): AnnotatedString {
        if (wordMeaning.isNullOrBlank()) return AnnotatedString("")
        
        return buildAnnotatedString {
            val cleaned = stripHtml(wordMeaning)
            
            // Split by common word meaning separators
            val parts = cleaned.split(";", ",", "—", "-")
            
            parts.forEachIndexed { index, part ->
                val trimmed = part.trim()
                if (trimmed.isNotEmpty()) {
                    if (index > 0) append("; ")
                    
                    // Check if this looks like a Sanskrit word followed by meaning
                    val wordParts = trimmed.split(":", "=", "—")
                    if (wordParts.size >= 2) {
                        withStyle(style = SpanStyle(fontWeight = FontWeight.Medium)) {
                            append(wordParts[0].trim())
                        }
                        append(": ")
                        append(wordParts.drop(1).joinToString(":").trim())
                    } else {
                        append(trimmed)
                    }
                }
            }
        }
    }
}
