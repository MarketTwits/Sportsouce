package com.markettwits.core_ui.items.text

private val paragraphs = Regex("""</p>\s*<p(?=[\s>])""", RegexOption.IGNORE_CASE)
private val quote = Regex("""<blockquote(?:\s[^>]*)?>""", RegexOption.IGNORE_CASE)
private val endQuote = Regex("</blockquote>", RegexOption.IGNORE_CASE)

fun String.readingHtml() = replace(paragraphs, "</p><br><p")
    .replace(quote, "<br><em>«").replace(endQuote, "»</em><br>")
