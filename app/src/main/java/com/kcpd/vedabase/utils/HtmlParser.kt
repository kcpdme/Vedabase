package com.kcpd.vedabase.utils

import android.text.Html
import android.text.Spanned
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.text.HtmlCompat

/**
 * Utility class for parsing HTML content from Vedabase texts
 * Handles common HTML tags found in purports and comments
 */
object HtmlParser {
    
    /**
     * Parse HTML content to plain text (removes all HTML tags)
     */
    fun parseToPlainText(htmlContent: String?): String {
        if (htmlContent.isNullOrBlank()) return ""
        
        return try {
            Html.fromHtml(htmlContent, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
        } catch (e: Exception) {
            // Fallback: simple HTML tag removal
            htmlContent.replace(Regex("<[^>]*>"), "").trim()
        }
    }
    
    /**
     * Parse HTML content to styled text for Android Views (Spanned)
     */
    fun parseToSpanned(htmlContent: String?): Spanned {
        if (htmlContent.isNullOrBlank()) return Html.fromHtml("", HtmlCompat.FROM_HTML_MODE_LEGACY)
        
        return try {
            Html.fromHtml(htmlContent, HtmlCompat.FROM_HTML_MODE_LEGACY)
        } catch (e: Exception) {
            Html.fromHtml(parseToPlainText(htmlContent), HtmlCompat.FROM_HTML_MODE_LEGACY)
        }
    }
    
    /**
     * Parse HTML content to AnnotatedString for Jetpack Compose
     * Handles basic formatting like bold, italic, links, etc.
     */
    fun parseToAnnotatedString(htmlContent: String?): AnnotatedString {
        if (htmlContent.isNullOrBlank()) return AnnotatedString("")
        
        return try {
            parseHtmlToAnnotatedString(htmlContent)
        } catch (e: Exception) {
            // Fallback to plain text
            AnnotatedString(parseToPlainText(htmlContent))
        }
    }
    
    /**
     * Internal method to convert HTML to AnnotatedString with basic styling
     */
    private fun parseHtmlToAnnotatedString(html: String): AnnotatedString {
        return buildAnnotatedString {
            var workingText = html
            
            // Handle paragraphs - add line breaks
            workingText = workingText.replace("<p>", "")
            workingText = workingText.replace("</p>", "\n\n")
            
            // Handle line breaks
            workingText = workingText.replace("<br />", "\n")
            workingText = workingText.replace("<br/>", "\n")
            workingText = workingText.replace("<br>", "\n")
            
            // Handle blockquotes - add indentation
            workingText = workingText.replace("<blockquote>", "\n\n    ")
            workingText = workingText.replace("</blockquote>", "\n\n")
            
            // Handle emphasis tags
            workingText = workingText.replace("&emsp;", "    ") // em space
            workingText = workingText.replace("&nbsp;", " ") // non-breaking space
            
            // Simple approach: extract text and apply basic formatting
            val plainText = parseToPlainText(workingText)
            append(plainText)
            
            // Apply basic styling for common patterns
            val text = toString()
            
            // Make quoted verses italic (text between quotes or in verse format)
            val versePattern = Regex("([a-zA-Z]+ā[a-zA-Z]*\\s+[a-zA-Z]+.*?\\n.*?harih)")
            versePattern.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(fontStyle = FontStyle.Italic),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
        }
    }
    
    /**
     * Extract links from HTML content
     */
    fun extractLinks(htmlContent: String?): List<HtmlLink> {
        if (htmlContent.isNullOrBlank()) return emptyList()
        
        val links = mutableListOf<HtmlLink>()
        val linkPattern = Regex("<a\\s+href=[\"']([^\"']*)[\"'][^>]*>([^<]*)</a>")
        
        linkPattern.findAll(htmlContent).forEach { match ->
            val url = match.groupValues[1]
            val text = match.groupValues[2]
            links.add(HtmlLink(url, text))
        }
        
        return links
    }
    
    /**
     * Check if content contains HTML tags
     */
    fun containsHtml(content: String?): Boolean {
        if (content.isNullOrBlank()) return false
        return content.contains(Regex("<[^>]*>"))
    }
    
    /**
     * Clean up common HTML entities and formatting
     */
    fun cleanHtmlEntities(content: String?): String {
        if (content.isNullOrBlank()) return ""
        
        return content
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&emsp;", "    ")
            .replace("&nbsp;", " ")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
    }
}

/**
 * Data class representing an HTML link
 */
data class HtmlLink(
    val url: String,
    val text: String
)
