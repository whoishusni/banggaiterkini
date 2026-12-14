package com.example.banggaiterkini.data.html

import com.example.banggaiterkini.data.model.ArticleBlock
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

object ArticleHtmlParser {

    private val indonesianLocale = Locale.forLanguageTag("id-ID")
    private val displayDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", indonesianLocale)
    private val jakartaZone = ZoneId.of("Asia/Makassar")

    fun decodePlainText(html: String): String {
        if (html.isBlank()) return ""
        return Jsoup.parse(html).text().replace('\u00A0', ' ').trim()
    }

    fun parseArticleBlocks(html: String): List<ArticleBlock> {
        if (html.isBlank()) return emptyList()
        val doc = Jsoup.parseBodyFragment(html)
        doc.select("script, style, noscript, .sharethis-inline-reaction-buttons").remove()

        val blocks = mutableListOf<ArticleBlock>()
        collectBlocks(doc.body(), blocks)
        return blocks
    }

    private fun collectBlocks(parent: Element, out: MutableList<ArticleBlock>) {
        for (child in parent.childNodes()) {
            when (child) {
                is TextNode -> {
                    val text = child.text().trim()
                    if (text.isNotEmpty()) {
                        out += ArticleBlock.Paragraph(text)
                    }
                }
                is Element -> handleElement(child, out)
            }
        }
    }

    private fun handleElement(element: Element, out: MutableList<ArticleBlock>) {
        when (element.tagName().lowercase()) {
            "h1", "h2", "h3", "h4" -> {
                val text = element.text().trim()
                val level = element.tagName().drop(1).toIntOrNull() ?: 2
                if (text.isNotEmpty()) out += ArticleBlock.Heading(text, level)
            }
            "blockquote" -> {
                val text = element.text().trim()
                if (text.isNotEmpty()) out += ArticleBlock.Quote(text)
            }
            "ul", "ol" -> {
                val items = element.select("> li").mapNotNull { li ->
                    li.text().trim().takeIf { it.isNotEmpty() }
                }
                if (items.isNotEmpty()) {
                    out += ArticleBlock.ListBlock(items, ordered = element.tagName().equals("ol", ignoreCase = true))
                }
            }
            "figure" -> {
                val img = element.selectFirst("img")
                val imgUrl = img?.let { extractImageUrl(it) }
                val caption = element.selectFirst("figcaption")?.text()?.trim()?.takeIf { it.isNotEmpty() }
                if (!imgUrl.isNullOrBlank()) {
                    out += ArticleBlock.ImageBlock(imgUrl, caption)
                } else {
                    collectBlocks(element, out)
                }
            }
            "img" -> {
                val imgUrl = extractImageUrl(element)
                if (!imgUrl.isNullOrBlank()) {
                    out += ArticleBlock.ImageBlock(imgUrl, element.attr("alt").trim().takeIf { it.isNotEmpty() })
                }
            }
            "p" -> {
                val nestedImages = element.select("img")
                val text = element.text().replace('\u00A0', ' ').trim()
                if (text.isNotEmpty()) {
                    out += ArticleBlock.Paragraph(text)
                }
                for (img in nestedImages) {
                    val imgUrl = extractImageUrl(img)
                    if (!imgUrl.isNullOrBlank()) {
                        out += ArticleBlock.ImageBlock(imgUrl, img.attr("alt").trim().takeIf { it.isNotEmpty() })
                    }
                }
            }
            "div", "section", "article" -> {
                val hasBlockChildren = element.children().any {
                    it.tagName().lowercase() in setOf("p", "h1", "h2", "h3", "h4", "blockquote", "ul", "ol", "figure", "div", "img")
                }
                if (hasBlockChildren) {
                    collectBlocks(element, out)
                } else {
                    val text = element.text().replace('\u00A0', ' ').trim()
                    if (text.isNotEmpty()) out += ArticleBlock.Paragraph(text)
                }
            }
            else -> {
                val text = element.text().replace('\u00A0', ' ').trim()
                if (text.isNotEmpty()) out += ArticleBlock.Paragraph(text)
            }
        }
    }

    private fun extractImageUrl(img: Element): String? {
        return img.attr("src").takeIf { it.startsWith("http") }
            ?: img.attr("data-src").takeIf { it.startsWith("http") }
    }

    fun estimateReadingMinutes(html: String): Int {
        val wordCount = decodePlainText(html).split(Regex("\\s+")).count { it.isNotBlank() }
        return maxOf(1, ceil(wordCount / 200.0).toInt())
    }

    fun formatPublishedDate(isoLocalDateTime: String): String {
        val parsed = parseLocalDateTime(isoLocalDateTime) ?: return isoLocalDateTime.take(10)
        return "${parsed.format(displayDateFormatter)} WITA"
    }

    fun formatRelativeTime(isoLocalDateTime: String, now: LocalDateTime = LocalDateTime.now(jakartaZone)): String {
        val parsed = parseLocalDateTime(isoLocalDateTime) ?: return ""
        val duration = Duration.between(parsed, now)
        val minutes = duration.toMinutes()
        return when {
            minutes < 1 -> "Baru saja"
            minutes < 60 -> "$minutes menit lalu"
            minutes < 60 * 24 -> "${duration.toHours()} jam lalu"
            minutes < 60 * 24 * 7 -> "${duration.toDays()} hari lalu"
            else -> parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", indonesianLocale))
        }
    }

    private fun parseLocalDateTime(raw: String): LocalDateTime? {
        return runCatching { LocalDateTime.parse(raw.take(19)) }.getOrNull()
    }
}
