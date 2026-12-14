package com.markettwits.sportsouce.news.news_event.components

import com.markettwits.sportsouce.news.common.model.NewsItem

// Only remove a complete opening headline. A leading link, image or inline sentence must survive.
private val firstBreak = Regex("""</p>|<br\s*/?>|\r?\n""", RegexOption.IGNORE_CASE)
private val titleMarkup = Regex("""</?(?:strong|b|span)(?:\s[^>]*)?>""", RegexOption.IGNORE_CASE)
private val paragraphStart = Regex("""^<p(?:\s[^>]*)?>""", RegexOption.IGNORE_CASE)
private val extraBreaks = Regex("""^(?:<br\s*/?>\s*)+""", RegexOption.IGNORE_CASE)
private val whitespace = Regex("""[\s\u00a0]+""")
private fun String.normalized() = replace("&nbsp;", " ").replace("&amp;", "&").replace(whitespace, " ").trim()

internal fun NewsItem.articleBody(): String {
    val html = fullDescription.ifBlank { shortDescription }.trim()
    if (title.isBlank()) return html
    val boundary = firstBreak.find(html)
    val paragraph = paragraphStart.find(html)?.value.orEmpty()
    val first = html.substring(0, boundary?.range?.first ?: html.length).removePrefix(paragraph)
    if (first.replace(titleMarkup, "").normalized() != title.normalized()) return html
    if (boundary == null) return ""
    val body = html.substring(boundary.range.last + 1).trimStart().replaceFirst(extraBreaks, "")
    return if (boundary.value.equals("</p>", true)) body else paragraph + body
}

private val paragraphs = Regex("""</p>\s*<p(?=[\s>])""", RegexOption.IGNORE_CASE)
private val quote = Regex("""<blockquote(?:\s[^>]*)?>""", RegexOption.IGNORE_CASE)
private val endQuote = Regex("</blockquote>", RegexOption.IGNORE_CASE)

internal fun String.readingHtml() = replace(paragraphs, "</p><br><p")
    .replace(quote, "<br><em>«").replace(endQuote, "»</em><br>")
