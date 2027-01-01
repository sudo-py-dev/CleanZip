package com.cleanfolder.app.write

private val markdownPiece =
    Regex(
        "(?m)^#{1,6} .*$|^\\s*[-*+] (\\[[ xX]] )?|^\\s*\\d{1,9}[.)] |^>.*$|^\\s*(```|~~~).*$|`[^`\\n]+`|]\\([^)\\n]*\\)|^[|: -]*-[|: -]*$",
    )

/** The signs of a Markdown text in color, so that the words between them can be read. */
internal fun tintMarkdown(text: String): List<Tinted> =
    markdownPiece
        .findAll(text)
        .filter { it.value.isNotEmpty() }
        .map {
            val first = it.value.trimStart()
            val ink =
                when {
                    first.startsWith("#") -> Ink.WORD
                    first.startsWith(">") -> Ink.REMARK
                    first.startsWith("](") -> Ink.NUMBER
                    else -> Ink.STRING
                }
            Tinted(it.range.first, it.range.last + 1, ink)
        }.toList()
